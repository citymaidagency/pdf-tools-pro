package com.citymaidagency.pdftoolspro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.LayerUtility
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.*
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import java.io.Writer

class InputProblem(val messageId: Int) : Exception()

/** One job owns its scratch directory. Call on a worker thread only. */
class PdfEngine(
    private val context: Context,
    private val work: File,
    private val report: (Int, Int) -> Unit
) {
    private fun memory() = MemoryUsageSetting.setupMixed(12L shl 20, 512L shl 20).setTempDir(work)
    private fun document() = PDDocument(memory())
    private fun <T> read(file: File, password: String? = null, block: (PDDocument) -> T): T =
        PDDocument.load(file, password.orEmpty(), memory()).use { doc ->
            require(doc.numberOfPages in 1..MAX_PAGES)
            if (doc.isEncrypted && password == null) throw InputProblem(R.string.locked)
            block(doc)
        }

    fun process(tool: Tool, inputs: List<File>, o: Options, output: (String) -> File) {
        require(inputs.size <= 100 && (tool.noFile || inputs.isNotEmpty()))
        require(inputs.all { tool.accepts(it.extension) && it.length() in 1..MAX_INPUT })
        require(tool.multiple || inputs.size <= 1)
        val source = inputs.firstOrNull()
        when (tool) {
            Tool.CREATE, Tool.HTML -> textPdf(o.value, tool == Tool.HTML, output("pdf"), report)
            Tool.MERGE -> document().use { target ->
                require(inputs.size >= 2)
                val merger = PDFMergerUtility()
                inputs.forEachIndexed { i, file ->
                    report(i, inputs.size)
                    read(file) {
                        require(target.numberOfPages + it.numberOfPages <= MAX_PAGES)
                        merger.appendDocument(target, it)
                    }
                }
                target.save(output("pdf"))
            }
            Tool.IMAGE, Tool.SCAN, Tool.TO_JPG, Tool.TO_PNG, Tool.SCALE, Tool.SHRINK, Tool.OCR ->
                images(tool, inputs, o, output)
            Tool.JPG, Tool.PNG, Tool.COMPRESS, Tool.GRAY -> raster(tool, requireNotNull(source), o, output)
            Tool.PRINT, Tool.VIEW -> error("Use viewer")
            else -> read(requireNotNull(source), if (tool == Tool.UNLOCK) o.value else null) { doc ->
                val count = doc.numberOfPages
                val all = (0 until count).toList()
                val selection = when {
                    tool == Tool.ROTATE && o.pages.isBlank() -> all
                    tool.ranges || tool.needsPage -> parsePages(o.pages, count)
                    else -> all
                }
                when (tool) {
                    Tool.TEXT -> output("txt").bufferedWriter().use { writer ->
                        PDFTextStripper().writeText(doc, TextLimit(writer) { report(0, 0) })
                    }
                    Tool.INFO -> {
                        val info = doc.documentInformation
                        val fields = doc.documentCatalog.acroForm?.fieldTree
                            ?.filterIsInstance<PDTextField>()?.map { it.fullyQualifiedName }.orEmpty()
                        output("txt").writeText(listOf(
                            context.getString(R.string.pages) to count,
                            context.getString(R.string.title_name) to info.title,
                            context.getString(R.string.author) to info.author,
                            context.getString(R.string.form_field) to fields.joinToString()
                        ).joinToString("\n") { (k, v) -> "$k  ${v ?: "—"}" })
                    }
                    Tool.SPLIT -> {
                        require(count <= 200)
                        all.forEach { i ->
                            report(i, count)
                            subset(doc, listOf(i), output("pdf"))
                        }
                    }
                    Tool.EXTRACT, Tool.REMOVE, Tool.REORDER, Tool.DUPLICATE -> {
                        val chosen = when (tool) {
                            Tool.REMOVE -> remaining(selection, count)
                            Tool.DUPLICATE -> {
                                val copies = selection.toSet()
                                all.flatMap { if (it in copies) listOf(it, it) else listOf(it) }
                            }
                            Tool.REORDER -> selection.also { require(it.toSet().size == count) }
                            else -> selection
                        }
                        require(chosen.size <= MAX_PAGES)
                        subset(doc, chosen, output("pdf"))
                    }
                    Tool.RESIZE -> resize(doc, o, output("pdf"))
                    else -> {
                        when (tool) {
                            Tool.PROTECT -> {
                                require(o.value.length >= 6 && o.value.toByteArray().size <= 127)
                                doc.protect(StandardProtectionPolicy(o.value, o.value, AccessPermission()).apply {
                                    encryptionKeyLength = 256
                                })
                            }
                            Tool.UNLOCK -> {
                                if (!doc.isEncrypted || !doc.currentAccessPermission.isOwnerPermission)
                                    throw InputProblem(R.string.owner_required)
                                doc.isAllSecurityToBeRemoved = true
                            }
                            Tool.METADATA -> {
                                doc.documentInformation.title = o.value
                                doc.documentInformation.author = o.secondary
                            }
                            Tool.FORM -> {
                                val field = doc.documentCatalog.acroForm?.getField(o.secondary) as? PDTextField
                                    ?: throw InputProblem(R.string.no_field)
                                require(!field.isReadOnly)
                                field.setValue(o.value)
                            }
                            else -> {
                                if (tool.needsPage) require(selection.size == 1)
                                val overlay = when (tool) {
                                    Tool.LOGO -> {
                                        require(inputs.size == 2 && inputs[1].extension != "pdf")
                                        decode(inputs[1], 1200)
                                    }
                                    Tool.SIGN -> signature(o)
                                    Tool.WATERMARK, Tool.STAMP -> lettering(o.value)
                                    else -> null
                                }
                                val graphic = overlay?.let {
                                    try { LosslessFactory.createFromImage(doc, it) } finally { it.recycle() }
                                }
                                selection.distinct().forEachIndexed { index, i ->
                                    report(index, selection.size)
                                    val page = doc.getPage(i)
                                    val b = page.cropBox
                                    val x = b.lowerLeftX + b.width * o.x
                                    val y = b.lowerLeftY + b.height * (1 - o.y)
                                    when (tool) {
                                        Tool.ROTATE -> {
                                            require(o.angle in listOf(90, 180, 270))
                                            page.rotation = (page.rotation + o.angle) % 360
                                        }
                                        Tool.CROP -> {
                                            val m = o.value.toFloat()
                                            require(m > 0 && m * 2 < minOf(b.width, b.height))
                                            page.cropBox = PDRectangle(b.lowerLeftX + m, b.lowerLeftY + m,
                                                b.width - 2 * m, b.height - 2 * m)
                                        }
                                        Tool.NOTE -> page.annotations.add(PDAnnotationText().apply {
                                            contents = o.value
                                            rectangle = PDRectangle(x, y, 22f, 22f)
                                        })
                                        else -> PDPageContentStream(doc, page,
                                            PDPageContentStream.AppendMode.APPEND, true, true).use { s ->
                                            when (tool) {
                                                Tool.NUMBER -> {
                                                    s.beginText()
                                                    s.setFont(PDType1Font.HELVETICA, 11f)
                                                    s.newLineAtOffset(b.lowerLeftX + b.width / 2, b.lowerLeftY + 18)
                                                    s.showText((i + 1).toString())
                                                    s.endText()
                                                }
                                                Tool.HIGHLIGHT -> {
                                                    s.setGraphicsStateParameters(PDExtendedGraphicsState().apply {
                                                        nonStrokingAlphaConstant = .35f
                                                    })
                                                    s.setNonStrokingColor(1f, .85f, 0f)
                                                    s.addRect(x - b.width / 8, y - 7, b.width / 4, 14f)
                                                    s.fill()
                                                }
                                                else -> {
                                                    val image = requireNotNull(graphic)
                                                    val mark = tool == Tool.LOGO || tool == Tool.WATERMARK
                                                    if (mark) s.setGraphicsStateParameters(PDExtendedGraphicsState().apply {
                                                        nonStrokingAlphaConstant = .28f
                                                    })
                                                    val scale = minOf(b.width * (if (mark) .6f else .32f) / image.width,
                                                        b.height * .35f / image.height)
                                                    val w = image.width * scale
                                                    val h = image.height * scale
                                                    s.drawImage(image, (x - w / 2).coerceIn(b.lowerLeftX, b.upperRightX - w),
                                                        (y - h / 2).coerceIn(b.lowerLeftY, b.upperRightY - h), w, h)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        doc.save(output("pdf"))
                    }
                }
            }
        }
    }

    private fun subset(doc: PDDocument, indices: List<Int>, file: File) = document().use { dest ->
        indices.forEachIndexed { n, i ->
            if (indices.size > 1) report(n, indices.size)
            val page = doc.getPage(i)
            dest.importPage(page).apply {
                resources = page.resources
                rotation = page.rotation
                mediaBox = page.mediaBox
                cropBox = page.cropBox
            }
        }
        dest.save(file)
    }

    private fun resize(doc: PDDocument, o: Options, file: File) = document().use { dest ->
        val width = o.value.toFloat()
        val height = o.secondary.toFloat()
        require(width in 36f..14400f && height in 36f..14400f)
        val layers = LayerUtility(dest)
        doc.pages.forEachIndexed { i, src ->
            report(i, doc.numberOfPages)
            val page = PDPage(PDRectangle(width, height))
            dest.addPage(page)
            val form = layers.importPageAsForm(doc, src)
            val b = src.cropBox
            val scale = minOf(width / b.width, height / b.height)
            PDPageContentStream(dest, page).use {
                it.transform(Matrix(scale, 0f, 0f, scale,
                    (width - b.width * scale) / 2 - b.lowerLeftX * scale,
                    (height - b.height * scale) / 2 - b.lowerLeftY * scale))
                it.drawForm(form)
            }
        }
        dest.save(file)
    }

    private fun raster(tool: Tool, file: File, o: Options, output: (String) -> File) {
        read(file) { } // Require explicit unlock before using system rendering.
        val single = tool == Tool.JPG || tool == Tool.PNG
        renderer(file) { pdf ->
            val indices = if (single && o.pages.isNotBlank()) parsePages(o.pages, pdf.pageCount)
                else (0 until pdf.pageCount).toList()
            require(!single || indices.size <= 200)
            document().use { dest ->
                indices.forEachIndexed { k, i ->
                    report(k, indices.size)
                    pdf.openPage(i).use { page ->
                        val bitmap = render(page, o.quality.maxSide)
                        try {
                            if (single) saveImage(bitmap, tool == Tool.PNG, o.quality.jpeg, output)
                            else {
                                if (tool == Tool.GRAY) gray(bitmap)
                                dest.addImage(bitmap, o.quality.jpeg, page.width.toFloat(), page.height.toFloat())
                            }
                        } finally { bitmap.recycle() }
                    }
                }
                if (!single) {
                    val target = output("pdf")
                    dest.save(target)
                    if (tool == Tool.COMPRESS && target.length() >= file.length()) file.copyTo(target, overwrite = true)
                }
            }
        }
    }

    private fun images(tool: Tool, files: List<File>, o: Options, output: (String) -> File) {
        val ocr = tool == Tool.OCR || tool == Tool.SCAN && o.scanMode == 2
        val toPdf = tool == Tool.IMAGE || tool == Tool.SCAN && o.scanMode == 0
        val text = StringBuilder()
        document().use { doc ->
            fun handle(b: Bitmap) {
                try {
                    when {
                        ocr -> {
                            text.appendLine(recognize(context, b, o.language))
                            require(text.length <= 500000)
                        }
                        toPdf -> doc.addImage(b, o.quality.jpeg, 595f, 842f)
                        else -> saveImage(b, tool == Tool.TO_PNG, o.quality.jpeg, output)
                    }
                } finally { b.recycle() }
            }
            files.forEachIndexed { i, file ->
                report(i, files.size)
                if (file.extension == "pdf") {
                    read(file) { }
                    renderer(file) { pdf ->
                        for (j in 0 until pdf.pageCount) {
                            report(j, pdf.pageCount)
                            pdf.openPage(j).use { handle(render(it, 2000)) }
                        }
                    }
                } else {
                    val max = when (tool) {
                        Tool.SCALE -> o.value.toInt().also { require(it in 64..3000) }
                        Tool.IMAGE, Tool.SCAN, Tool.SHRINK -> o.quality.maxSide
                        else -> 2600
                    }
                    val bitmap = decode(file, max)
                    if (tool == Tool.SHRINK) {
                        val target = output("jpg")
                        try { saveImage(bitmap, false, o.quality.jpeg) { target } }
                        finally { bitmap.recycle() }
                        if (file.extension == "jpg" && target.length() >= file.length())
                            file.copyTo(target, overwrite = true)
                    } else handle(if (tool == Tool.SCAN) enhance(bitmap, o) else bitmap)
                }
            }
            if (toPdf) doc.save(output("pdf"))
            if (ocr) {
                if (text.isBlank()) throw InputProblem(R.string.no_text)
                output("txt").writeText(text.toString().trim())
            }
        }
    }

    private fun PDDocument.addImage(bitmap: Bitmap, quality: Int, w: Float, h: Float) {
        val page = PDPage(PDRectangle(w, h))
        addPage(page)
        val scale = minOf(w / bitmap.width, h / bitmap.height)
        val width = bitmap.width * scale
        val height = bitmap.height * scale
        PDPageContentStream(this, page).use {
            it.drawImage(JPEGFactory.createFromImage(this, bitmap, quality / 100f),
                (w - width) / 2, (h - height) / 2, width, height)
        }
    }
}

private class TextLimit(private val out: Writer, val tick: () -> Unit) : Writer() {
    var total = 0
    override fun write(cbuf: CharArray, off: Int, len: Int) {
        tick()
        total += len
        require(total <= 500000)
        out.write(cbuf, off, len)
    }
    override fun flush() = out.flush()
    override fun close() = out.close()
}

fun <T> renderer(file: File, block: (PdfRenderer) -> T): T =
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
        PdfRenderer(fd).use { require(it.pageCount in 1..MAX_PAGES); block(it) }
    }

fun render(page: PdfRenderer.Page, max: Int): Bitmap {
    require(page.width > 0 && page.height > 0)
    val scale = max.toFloat() / maxOf(page.width, page.height)
    val b = Bitmap.createBitmap(maxOf(1, (page.width * scale).toInt()),
        maxOf(1, (page.height * scale).toInt()), Bitmap.Config.ARGB_8888)
    b.eraseColor(Color.WHITE)
    page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
    return b
}
