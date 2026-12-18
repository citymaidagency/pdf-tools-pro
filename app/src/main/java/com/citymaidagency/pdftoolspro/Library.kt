package com.citymaidagency.pdftoolspro

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

val Context.preferences by preferencesDataStore("settings")

@Entity
data class Document(
    @PrimaryKey val key: String,
    val name: String,
    val size: Long,
    val date: Long = System.currentTimeMillis(),
    val favorite: Boolean = false
) {
    val ext get() = key.substringAfterLast('.')
    val mime get() = when (ext) {
        "pdf" -> "application/pdf"
        "jpg" -> "image/jpeg"
        "png" -> "image/png"
        else -> "text/plain"
    }
    fun file(context: Context) = File(context.filesDir, "documents/$key")
    fun uri(context: Context): Uri = FileProvider.getUriForFile(context, context.packageName + ".files", file(context), name)
}

@Entity
data class Operation(val tool: String, val date: Long = System.currentTimeMillis(),
                     @PrimaryKey(autoGenerate = true) val id: Long = 0)

@Dao
interface LibraryDao {
    @Query("SELECT * FROM Document ORDER BY date DESC, name ASC")
    fun documents(): Flow<List<Document>>
    @Query("SELECT * FROM Operation ORDER BY id DESC LIMIT 100")
    fun history(): Flow<List<Operation>>
    @Insert fun add(files: List<Document>)
    @Insert fun record(entry: Operation)
    @Update fun update(file: Document)
    @Delete fun remove(file: Document)
    @Query("DELETE FROM Operation") fun clear()
    @Query("DELETE FROM Operation WHERE id NOT IN (SELECT id FROM Operation ORDER BY id DESC LIMIT 100)")
    fun prune()
    @Query("SELECT key FROM Document") fun keys(): List<String>
}

@Database(entities = [Document::class, Operation::class], version = 1)
abstract class Library : RoomDatabase() {
    abstract fun dao(): LibraryDao

    companion object {
        @Volatile private var instance: Library? = null
        fun open(context: Context) = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, Library::class.java, "library.db")
                .build().also { instance = it }
        }
    }
}

class Repository(private val context: Context) {
    val db = Library.open(context)
    val dao = db.dao()
    private val documents = File(context.filesDir, "documents").apply { mkdirs() }
    private val scratch = File(context.cacheDir, "jobs").apply { mkdirs() }

    fun cleanup() {
        scratch.listFiles()?.forEach { it.deleteRecursively() }
        val keys = dao.keys().toSet()
        documents.listFiles()?.filter { it.name !in keys && it.name.matches(
            Regex("[a-f0-9-]{36}\\.(pdf|jpg|png|txt)")) }?.forEach { it.delete() }
        File(context.cacheDir, "scans").listFiles()?.filter {
            it.lastModified() < System.currentTimeMillis() - 86400000
        }?.forEach { it.delete() }
    }

    private fun checkDisk() {
        if (documents.usableSpace < 32L * 1024 * 1024) throw InputProblem(R.string.storage)
    }

    fun import(uris: List<Uri>, tick: (Int, Int) -> Unit): List<Document> {
        require(uris.size in 1..100)
        return stage(null) { folder, pending ->
            var remaining = MAX_INPUT
            uris.forEachIndexed { i, uri ->
                require(uri.scheme == "content")
                checkDisk()
                val input = File(folder, "input-$i")
                val resolver = context.contentResolver
                val display = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst() && !it.isNull(0)) it.getString(0) else null
                } ?: "Import"
                val size = requireNotNull(resolver.openInputStream(uri)).use { src ->
                    input.outputStream().use { dst ->
                        copyBounded(src, dst, remaining) { tick(i, uris.size) }
                    }
                }
                remaining -= size
                val ext = input.inputStream().use { s ->
                    val header = ByteArray(8)
                    java.io.DataInputStream(s).readFully(header)
                    validateHeader(header)
                }
                val name = runCatching { safeBase(display.take(200).substringBeforeLast('.')) }.getOrDefault("Import")
                val renamed = File(folder, "$i.$ext")
                check(input.renameTo(renamed))
                pending.add(renamed to "$name.$ext")
            }
        }
    }

    fun run(tool: Tool, inputs: List<Document>, o: Options, prefix: String, tick: (Int, Int) -> Unit): List<Document> =
        stage(tool) { folder, pending ->
            val engine = PdfEngine(context, folder, tick)
            engine.process(tool, inputs.map { it.file(context) }, o) { ext ->
                checkDisk()
                tick(0, 0)
                val n = (pending.size + 1).toString().padStart(3, '0')
                val file = File(folder, "$n.$ext")
                pending.add(file to "${safeBase(prefix)}-${tool.name.lowercase()}-$n.$ext")
                file
            }
            tick(1, 1)
        }

    fun text(text: String, prefix: String) = stage(Tool.OCR) { dir, files ->
        val file = File(dir, "text.txt")
        file.writeText(text)
        files.add(file to "${safeBase(prefix)}.txt")
    }

    private fun stage(tool: Tool?, produce: (File, MutableList<Pair<File,String>>) -> Unit): List<Document> {
        checkDisk()
        val folder = File(scratch, UUID.randomUUID().toString())
        check(folder.mkdir())
        val committed = mutableListOf<Document>()
        val pending = mutableListOf<Pair<File,String>>()
        try {
            produce(folder, pending)
            require(pending.isNotEmpty())
            for ((file, name) in pending) {
                if (file.length() == 0L) throw InputProblem(R.string.no_text)
                val item = Document(UUID.randomUUID().toString() + "." + file.extension, name, file.length())
                check(file.renameTo(item.file(context)))
                committed.add(item)
            }
            db.runInTransaction(Runnable {
                dao.add(committed)
                if (tool != null) {
                    dao.record(Operation(tool.name))
                    dao.prune()
                }
            })
            return committed
        } catch (e: Throwable) {
            committed.forEach { it.file(context).delete() }
            throw e
        } finally { folder.deleteRecursively() }
    }
}
