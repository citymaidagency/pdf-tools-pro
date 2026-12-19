package com.citymaidagency.pdftoolspro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Canvas
import android.net.ConnectivityManager
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.*
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class EngineTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val work = File(context.cacheDir, "test-" + UUID.randomUUID())
    private val engine = PdfEngine(context, work) { _, _ -> }

    @Before fun setup() {
        PDFBoxResourceLoader.init(context)
        check(work.mkdir())
    }
    @After fun clean() { work.deleteRecursively() }

    private fun fresh(ext: String) = File(work, UUID.randomUUID().toString() + "." + ext)
    private fun pdf(count: Int): File = fresh("pdf").also { file ->
        PDDocument().use { doc ->
            repeat(count) { i -> doc.addPage(PDPage(PDRectangle(300f + i, 500f))) }
            doc.save(file)
        }
    }
    private fun execute(tool: Tool, file: File, options: Options = Options(), vararg extra: File): List<File> {
        val results = mutableListOf<File>()
        engine.process(tool, listOf(file) + extra, options) { ext -> fresh(ext).also { results.add(it) } }
        return results
    }
    private fun widths(file: File) = PDDocument.load(file).use { doc ->
        doc.pages.map { it.mediaBox.width.toInt() }
    }

    @Test fun mergeAndSplitPreservePageGeometryAndOrder() {
        val input = pdf(3)
        val merged = execute(Tool.MERGE, input, Options(), pdf(2)).single()
        assertEquals(listOf(300,301,302,300,301), widths(merged))
        val parts = execute(Tool.SPLIT, input)
        assertEquals(listOf(300,301,302), parts.map { widths(it).single() })
        assertEquals(3, widths(input).size)
    }

    @Test fun pageSelectionDeletionDuplicationAndRotation() {
        val input = pdf(4)
        assertEquals(listOf(303,300), widths(execute(Tool.EXTRACT,input,Options(pages="4,1")).single()))
        assertEquals(listOf(300,303), widths(execute(Tool.REMOVE,input,Options(pages="2-3")).single()))
        assertEquals(listOf(300,301,301,302,303), widths(execute(Tool.DUPLICATE,input,Options(pages="2")).single()))
        val rotated = execute(Tool.ROTATE,input,Options(pages="2", angle=270)).single()
        PDDocument.load(rotated).use { doc ->
            assertEquals(270, doc.getPage(1).rotation)
            assertEquals(0, doc.getPage(0).rotation)
        }
    }

    @Test fun passwordRoundTripAndWrongPasswordFails() {
        val input = pdf(2)
        val secret = UUID.randomUUID().toString()
        val protected = execute(Tool.PROTECT,input,Options(value=secret)).single()
        PDDocument.load(protected, secret).use { assertTrue(it.isEncrypted) }
        try {
            execute(Tool.UNLOCK, protected, Options(value=UUID.randomUUID().toString()))
            fail("Unexpected unlock")
        } catch (_: InvalidPasswordException) { }
        val copy = execute(Tool.UNLOCK,protected,Options(value=secret)).single()
        assertEquals(widths(input), widths(copy))
        PDDocument.load(copy).use { assertFalse(it.isEncrypted) }
    }

    @Test fun corruptedInputRejected() {
        val file = fresh("pdf").apply { writeText("%PDF-1.7\ntruncated") }
        assertTrue(runCatching { execute(Tool.TEXT,file) }.isFailure)
        assertEquals("%PDF-1.7\ntruncated", file.readText())
    }

    private fun sample(value: String = "Document 123"): File {
        val bitmap = Bitmap.createBitmap(900, 450, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        Canvas(bitmap).drawText(value, 60f, 180f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 72f; color = Color.BLACK })
        return fresh("png").also { file ->
            file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            bitmap.recycle()
        }
    }

    @Test fun imageConversionAndCompression() {
        val file = execute(Tool.IMAGE, sample()).single()
        val png = execute(Tool.PNG, file).single()
        val jpg = execute(Tool.JPG, file).single()
        assertEquals("png",validateHeader(png.inputStream().use { it.readBytes().take(8).toByteArray() }))
        assertTrue(decode(jpg, 200).height > 100)
        Quality.entries.forEach {
            val out = execute(Tool.COMPRESS, file, Options(quality=it)).single()
            assertTrue(out.length() in 1..file.length())
            assertEquals(1, widths(out).size)
        }
    }

    @Test fun largePageCountAndCancellation() {
        val file = pdf(500)
        val out = execute(Tool.EXTRACT, file, Options(pages="1,499-500")).single()
        assertEquals(listOf(300,798,799), widths(out))
        val cancel = PdfEngine(context,work) { i,_ -> if (i >= 5) throw java.util.concurrent.CancellationException() }
        val stopped = runCatching { cancel.process(Tool.NUMBER,listOf(file),Options()) { fresh(it) } }
        assertTrue(stopped.exceptionOrNull() is java.util.concurrent.CancellationException)
        assertEquals(500, widths(file).size)
    }

    @Test fun roomRecordsOnlyMetadataAndClearsHistory() {
        val db = Room.inMemoryDatabaseBuilder(context, Library::class.java).build()
        try {
            val dao = db.dao()
            val item = Document("sample.pdf", "sample.pdf", 1000)
            dao.add(listOf(item))
            dao.update(item.copy(favorite=true))
            dao.record(Operation(Tool.MERGE.name))
            runBlocking {
                assertEquals("MERGE", dao.history().first().single().tool)
                dao.clear()
                assertTrue(dao.history().first().isEmpty())
                assertTrue(dao.documents().first().single().favorite)
            }
        } finally { db.close() }
    }

    @Test fun offlineTextPdfAndRecognition() {
        if (InstrumentationRegistry.getArguments().getString("offline") == "true") {
            assertNull(context.getSystemService(ConnectivityManager::class.java).activeNetwork)
        }
        val doc = fresh("pdf")
        textPdf("English বাংলা हिन्दी", false, doc) { _,_ -> }
        assertEquals(1, widths(doc).size)
        val source = sample()
        val text = execute(Tool.OCR, source).single().readText()
        assertTrue(text.contains("123"))
    }

    @Test fun bundledBengaliModelRecognizesPrintedScript() {
        val text = execute(Tool.OCR, sample("বাংলা ভাষা"), Options(language = "bn")).single().readText()
        assertTrue(text.count { it.code in 0x0980..0x09FF } >= 3)
    }

    @Test fun bundledHindiModelRecognizesPrintedScript() {
        val text = execute(Tool.OCR, sample("हिन्दी भाषा"), Options(language = "hi")).single().readText()
        assertTrue(text.count { it.code in 0x0900..0x097F } >= 3)
    }

    @Test fun scannedImageEditingAndAnnotation() {
        val image = sample()
        val doc = execute(Tool.SCAN, image, Options(crop=.05f, contrast=1.1f,
            filter=2, perspective=.08f), image).single()
        val numbered = execute(Tool.NUMBER, doc).single()
        val note = execute(Tool.NOTE, numbered, Options(value="Review", pages="1")).single()
        PDDocument.load(note).use {
            assertEquals(2, it.numberOfPages)
            assertEquals("Review", it.getPage(0).annotations.single().contents)
        }
        val mark = execute(Tool.LOGO, note, Options(), image).single()
        val signed = execute(Tool.SIGN, mark, Options(pages="1",
            strokes=listOf(Stroke(.1f,.1f,.8f,.8f)))).single()
        val resized = execute(Tool.RESIZE, signed, Options(value="400", secondary="600")).single()
        assertEquals(listOf(400,400), widths(resized))
    }

    @Test fun localTextAndBasicHtmlCreateReadableDocuments() {
        val html = fresh("pdf")
        textPdf("<h1>Receipt</h1><p>Total <b>400</b></p>", true, html) { _,_ -> }
        assertEquals(1, widths(html).size)
        val longText = fresh("pdf")
        textPdf("Line of text\n".repeat(120), false, longText) { _,_ -> }
        assertTrue(widths(longText).size >= 2)
        val edited = execute(Tool.METADATA, html, Options(value="Title", secondary="Writer")).single()
        PDDocument.load(edited).use {
            assertEquals("Title", it.documentInformation.title)
            assertEquals("Writer", it.documentInformation.author)
        }
        val cropped = execute(Tool.CROP, edited, Options(value="20")).single()
        PDDocument.load(cropped).use {
            assertEquals(555f, it.getPage(0).cropBox.width, .01f)
        }
    }

    @Test fun privateImportAndRollbackKeepOriginalBytes() {
        val repo = Repository(context)
        val dir = File(context.cacheDir, "scans").apply { mkdirs() }
        val original = pdf(3)
        val copy = original.copyTo(File(dir, original.name))
        val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".files", copy)
        val imported = repo.import(listOf(uri)) { _, _ -> }.single()
        try {
            val before = repo.dao.keys().toSet()
            val invalid = runCatching {
                repo.run(Tool.REMOVE, listOf(imported), Options(pages="1-3"), "Check") { _, _ -> }
            }
            assertTrue(invalid.isFailure)
            assertEquals(before, repo.dao.keys().toSet())
            assertArrayEquals(original.readBytes(), imported.file(context).readBytes())
            assertArrayEquals(original.readBytes(), copy.readBytes())
        } finally {
            imported.file(context).delete()
            repo.dao.remove(imported)
            copy.delete()
        }
    }
}
