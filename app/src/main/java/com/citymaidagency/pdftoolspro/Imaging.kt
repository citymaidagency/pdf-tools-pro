package com.citymaidagency.pdftoolspro

import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.text.Html
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.exifinterface.media.ExifInterface
import java.io.File

fun decode(file: File, max: Int): Bitmap {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, opts)
    require(opts.outWidth > 0 && opts.outHeight > 0 && opts.outWidth.toLong() * opts.outHeight <= 120000000)
    var sample = 1
    while (maxOf(opts.outWidth, opts.outHeight) / sample > max * 1.4) sample *= 2
    val bitmap = requireNotNull(BitmapFactory.decodeFile(file.path,
        BitmapFactory.Options().apply { inSampleSize = sample }))
    val exif = ExifInterface(file)
    val scale = minOf(1f, max.toFloat() / maxOf(bitmap.width, bitmap.height))
    val matrix = Matrix().apply {
        setScale(if (exif.isFlipped) -scale else scale, scale)
        postRotate(exif.rotationDegrees.toFloat())
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        .also { if (it !== bitmap) bitmap.recycle() }
}

fun saveImage(bitmap: Bitmap, png: Boolean, quality: Int, output: (String) -> File) {
    val format = if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
    output(if (png) "png" else "jpg").outputStream().use {
        check(bitmap.compress(format, quality, it))
    }
}

fun gray(bitmap: Bitmap) {
    val paint = Paint().apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
    }
    val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
    try { Canvas(bitmap).drawBitmap(copy, 0f, 0f, paint) } finally { copy.recycle() }
}

/** A symmetric trapezoid mapped to a rectangle. Smart scan supports arbitrary corners. */
fun enhance(bitmap: Bitmap, o: Options): Bitmap {
    val w = bitmap.width.toFloat()
    val h = bitmap.height.toFloat()
    val x = w * o.crop
    val y = h * o.crop
    val top = x + maxOf(0f, o.perspective) * w
    val bottom = x - minOf(0f, o.perspective) * w
    val width = (w - 2 * x).toInt().coerceAtLeast(1)
    val height = (h - 2 * y).toInt().coerceAtLeast(1)
    val a = width.toFloat()
    val b = height.toFloat()
    val transform = Matrix()
    check(transform.setPolyToPoly(floatArrayOf(top,y,w-top,y,w-bottom,h-y,bottom,h-y), 0,
        floatArrayOf(0f,0f,a,0f,a,b,0f,b), 0, 4))
    val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val contrast = o.contrast
    val bias = o.brightness + 128f * (1 - contrast)
    val colors = ColorMatrix().apply {
        if (o.filter > 0) setSaturation(0f)
        postConcat(ColorMatrix(floatArrayOf(
            contrast,0f,0f,0f,bias, 0f,contrast,0f,0f,bias,
            0f,0f,contrast,0f,bias, 0f,0f,0f,1f,0f
        )))
    }
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(colors) }
    Canvas(result).drawBitmap(bitmap, transform, paint)
    bitmap.recycle()
    if (o.filter == 2) {
        val row = IntArray(width)
        for (i in 0 until height) {
            result.getPixels(row, 0, width, 0, i, width, 1)
            for (j in row.indices) row[j] = if (Color.red(row[j]) >= 145) Color.WHITE else Color.BLACK
            result.setPixels(row, 0, width, 0, i, width, 1)
        }
    }
    return result
}

fun signature(o: Options): Bitmap {
    require(o.strokes.isNotEmpty())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(25, 62, 130)
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
    }
    val result = Bitmap.createBitmap(900, 360, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    o.strokes.forEach { canvas.drawLine(it.x*900, it.y*360, it.endX*900, it.endY*360, paint) }
    return result
}

fun lettering(value: String): Bitmap {
    require(value.isNotBlank() && value.length <= 120 && '\n' !in value)
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 72f }
    val width = p.measureText(value).coerceAtLeast(1f)
    val scale = minOf(1f, 1800f / width)
    val result = Bitmap.createBitmap((width * scale).toInt() + 12, (125 * scale).toInt() + 8, Bitmap.Config.ARGB_8888)
    Canvas(result).apply {
        scale(scale, scale)
        drawText(value, 5f, 88f, p)
    }
    return result
}

fun textPdf(value: String, html: Boolean, file: File, progress: (Int,Int) -> Unit) {
    require(value.isNotBlank() && value.length <= 500000)
    val text = if (html) {
        require(value.length <= 50000)
        Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY)
    } else value
    require(text.isNotBlank())
    val layout = StaticLayout.Builder.obtain(text, 0, text.length,
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 13f }, 515)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(3f, 1f).build()
    val pdf = PdfDocument()
    try {
        var start = 0
        var number = 1
        while (start < layout.lineCount) {
            progress(start, layout.lineCount)
            require(number <= 500)
            val top = layout.getLineTop(start)
            var end = start + 1
            while (end < layout.lineCount && layout.getLineBottom(end) - top <= 762) end++
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, number++).create())
            try {
                page.canvas.translate(40f, 40f - top)
                page.canvas.clipRect(0, top, 515, layout.getLineBottom(end - 1))
                layout.draw(page.canvas)
            } finally { pdf.finishPage(page) }
            start = end
        }
        file.outputStream().use { pdf.writeTo(it) }
    } finally { pdf.close() }
}
