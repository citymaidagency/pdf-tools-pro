package com.citymaidagency.pdftoolspro

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.datastore.preferences.core.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

private val languageKey = stringPreferencesKey("language")
private val themeKey = intPreferencesKey("theme")
private val qualityKey = intPreferencesKey("quality")
private val compressionKey = intPreferencesKey("compression")
private val nameKey = stringPreferencesKey("name")
private val favoritesKey = stringSetPreferencesKey("favorites")

data class Config(val language: String = "", val theme: Int = 0, val quality: Int = 0,
                  val compression: Int = 1, val prefix: String = "PDF", val favorites: Set<String> = emptySet())

class Workspace(private val app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)
    val docs = repo.dao.documents()
    val history = repo.dao.history()
    val preferences = app.preferences.data.catch {
        if (it is IOException) emit(emptyPreferences()) else throw it
    }.map {
        Config(it[languageKey].orEmpty(), it[themeKey] ?: 0, it[qualityKey] ?: 0,
            it[compressionKey] ?: 1, it[nameKey] ?: "PDF", it[favoritesKey].orEmpty())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Config())

    fun configure(config: Config) {
        viewModelScope.launch {
            try {
                app.preferences.edit {
                    it[languageKey] = config.language
                    it[themeKey] = config.theme
                    it[qualityKey] = config.quality
                    it[compressionKey] = config.compression
                    it[nameKey] = config.prefix
                    it[favoritesKey] = config.favorites
                }
            } catch (_: IOException) { message = R.string.failed }
        }
    }

    var tab by mutableIntStateOf(0)
    var tool by mutableStateOf<Tool?>(null)
    var inputs by mutableStateOf(listOf<Document>())
    var results by mutableStateOf(listOf<Document>())
    var options by mutableStateOf(Options())
    var editor by mutableStateOf<String?>(null)
    var export by mutableStateOf<Document?>(null)
    var capture by mutableStateOf<File?>(null)
    var message by mutableIntStateOf(0)
    var busy by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(-1f)
    var completed by mutableIntStateOf(0)
    private val stopped = AtomicBoolean(false)
    private val initialized = viewModelScope.async(Dispatchers.IO) { runCatching { repo.cleanup() } }

    fun open(t: Tool?, files: List<Document> = emptyList()) {
        if (busy) return
        val c = preferences.value
        options = Options(quality = Quality.entries[if (t == Tool.COMPRESS || t == Tool.SHRINK)
            c.compression else c.quality], pages = if (t?.needsPage == true) "1" else "",
            language = c.language.ifEmpty { "en" })
        inputs = files
        results = emptyList()
        editor = null
        tool = t
        if (t == Tool.VIEW && files.isNotEmpty()) viewed(files.first())
    }

    fun cancel() { stopped.set(true) }

    private fun tick(n: Int, total: Int) {
        if (stopped.get()) throw CancellationException()
        if (total > 0) progress = (n.toFloat() / total).coerceIn(0f, 1f)
    }

    private fun <T> task(block: () -> T, success: (T) -> Unit = {}) {
        if (busy) return
        stopped.set(false)
        busy = true
        progress = -1f
        viewModelScope.launch {
            try {
                initialized.await()
                val outcome = withContext(Dispatchers.IO) { block() }
                busy = false
                success(outcome)
            } catch (_: CancellationException) {
                currentCoroutineContext().ensureActive()
            } catch (e: InputProblem) {
                message = e.messageId
            } catch (_: InvalidPasswordException) {
                message = R.string.locked
            } catch (_: SecurityException) {
                message = R.string.locked
            } catch (_: OutOfMemoryError) {
                message = R.string.low_memory
            } catch (_: LinkageError) {
                message = R.string.failed
            } catch (_: Exception) {
                message = R.string.failed
            } finally { busy = false }
        }
    }

    fun import(uris: List<Uri>, incoming: Boolean = false, camera: File? = null) {
        if (uris.isEmpty()) return
        val current = tool
        task({
            try { repo.import(uris, ::tick) } finally { camera?.delete() }
        }) { files ->
            when {
                incoming -> {
                    val t = when {
                        files.all { it.ext == "pdf" } -> if (files.size == 1) Tool.VIEW else Tool.MERGE
                        files.none { it.ext == "pdf" } -> Tool.IMAGE
                        else -> Tool.OCR
                    }
                    open(t, files)
                }
                current == null -> message = R.string.success
                files.any { !current.accepts(it.ext) } -> message = R.string.failed
                else -> {
                    inputs = if (current.multiple) inputs + files else files.take(1)
                    results = emptyList()
                    editor = null
                    if (current == Tool.VIEW) viewed(inputs.first())
                }
            }
        }
    }

    private fun viewed(item: Document) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.dao.update(item.copy(date = System.currentTimeMillis()))
                repo.dao.record(Operation(Tool.VIEW.name))
                repo.dao.prune()
            }
        }
    }

    fun process() {
        val current = tool ?: return
        val settings = options
        if (current == Tool.PROTECT || current == Tool.UNLOCK) options = options.copy(value = "")
        val files = inputs
        results = emptyList()
        editor = null
        task({
            val out = repo.run(current, files, settings, preferences.value.prefix, ::tick)
            out to out.first().takeIf { it.ext == "txt" }?.file(app)?.readText()
        }) { (out, text) ->
            results = out
            editor = text
            completed++
            message = R.string.success
        }
    }

    fun saveText(text: String) = task({ repo.text(text, preferences.value.prefix) }) {
        results = it
        message = R.string.success
    }
    fun saveTo(uri: Uri) {
        val source = export ?: return
        export = null
        if (uri.scheme != "content" || uri.authority == app.packageName + ".files") return
        task({
            requireNotNull(app.contentResolver.openOutputStream(uri, "w")).use { dst ->
                source.file(app).inputStream().use { src ->
                    check(copyBounded(src, dst, source.size) { tick(0, 0) } == source.size)
                }
            }
        }) { message = R.string.done }
    }
    fun favorite(item: Document) = task({ repo.dao.update(item.copy(favorite = !item.favorite)) })
    fun rename(item: Document, base: String) = task({
        repo.dao.update(item.copy(name = "${safeBase(base)}.${item.ext}"))
    })
    fun delete(items: List<Document>) = task({
        items.forEach { check(it.file(app).delete() || !it.file(app).exists()); repo.dao.remove(it) }
    })
    fun clean(history: Boolean) = task({
        if (history) repo.dao.clear() else repo.cleanup()
    }) { message = R.string.done }
    override fun onCleared() {
        stopped.set(true)
        capture?.delete()
    }
}
