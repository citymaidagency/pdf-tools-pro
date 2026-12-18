package com.citymaidagency.pdftoolspro

enum class Tool(val label: Int, val group: Int) {
    VIEW(R.string.t_view, R.string.read),
    MERGE(R.string.t_merge, R.string.organize),
    COMPRESS(R.string.t_compress, R.string.organize),
    IMAGE(R.string.t_image, R.string.to_pdf),
    SPLIT(R.string.t_split, R.string.organize),
    JPG(R.string.t_jpg, R.string.from_pdf),
    PNG(R.string.t_png, R.string.from_pdf),
    TEXT(R.string.t_text, R.string.from_pdf),
    CREATE(R.string.t_create, R.string.to_pdf),
    HTML(R.string.t_html, R.string.to_pdf),
    EXTRACT(R.string.t_extract, R.string.organize),
    REMOVE(R.string.t_remove, R.string.organize),
    ROTATE(R.string.t_rotate, R.string.organize),
    REORDER(R.string.t_reorder, R.string.organize),
    DUPLICATE(R.string.t_duplicate, R.string.organize),
    NUMBER(R.string.t_number, R.string.edit),
    WATERMARK(R.string.t_watermark, R.string.edit),
    LOGO(R.string.t_logo, R.string.edit),
    PROTECT(R.string.t_protect, R.string.secure),
    UNLOCK(R.string.t_unlock, R.string.secure),
    SCAN(R.string.t_scan, R.string.scanning),
    OCR(R.string.t_ocr, R.string.scanning),
    CROP(R.string.t_crop, R.string.edit),
    RESIZE(R.string.t_resize, R.string.edit),
    GRAY(R.string.t_gray, R.string.edit),
    SIGN(R.string.t_sign, R.string.edit),
    INFO(R.string.t_info, R.string.advanced),
    METADATA(R.string.t_metadata, R.string.advanced),
    NOTE(R.string.t_note, R.string.edit),
    STAMP(R.string.t_stamp, R.string.edit),
    FORM(R.string.t_form, R.string.advanced),
    HIGHLIGHT(R.string.t_highlight, R.string.edit),
    PRINT(R.string.t_print, R.string.read),
    TO_JPG(R.string.t_to_jpg, R.string.advanced),
    TO_PNG(R.string.t_to_png, R.string.advanced),
    SCALE(R.string.t_scale, R.string.advanced),
    SHRINK(R.string.t_shrink, R.string.advanced);

    val imageInput get() = this in listOf(IMAGE, SCAN, TO_JPG, TO_PNG, SCALE, SHRINK)
    val multiple get() = this in listOf(MERGE, IMAGE, SCAN, OCR, LOGO, SCALE, SHRINK, TO_JPG, TO_PNG)
    val noFile get() = this == CREATE || this == HTML
    val needsPage get() = this in listOf(SIGN, NOTE, STAMP, HIGHLIGHT)
    val ranges get() = this in listOf(EXTRACT, REMOVE, ROTATE, REORDER, DUPLICATE, JPG, PNG)
    fun accepts(ext: String) = when (this) {
        OCR, LOGO -> ext in listOf("jpg", "png", "pdf")
        TO_PNG -> ext == "jpg"
        TO_JPG -> ext == "png"
        else -> if (imageInput) ext == "jpg" || ext == "png" else ext == "pdf"
    }
}

data class Stroke(val x: Float, val y: Float, val endX: Float, val endY: Float)

data class Options(
    val value: String = "",
    val secondary: String = "",
    val pages: String = "",
    val angle: Int = 90,
    val quality: Quality = Quality.BALANCED,
    val strokes: List<Stroke> = emptyList(),
    val filter: Int = 0,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val crop: Float = 0f,
    val perspective: Float = 0f,
    val language: String = "en",
    val scanMode: Int = 0,
    val x: Float = .5f,
    val y: Float = .5f
)
