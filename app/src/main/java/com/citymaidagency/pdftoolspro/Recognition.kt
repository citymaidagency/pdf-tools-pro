package com.citymaidagency.pdftoolspro

import android.content.Context
import android.graphics.Bitmap
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

@Synchronized
fun recognize(context: Context, bitmap: Bitmap, language: String): String {
    if (language == "bn") {
        val root = File(context.noBackupFilesDir, "ocr")
        val folder = File(root, "tessdata").apply { mkdirs() }
        val model = File(folder, "ben.traineddata")
        if (model.length() != 855841L) {
            val temp = File(folder, "ben.tmp")
            context.assets.open("tessdata/ben.traineddata").use { src ->
                temp.outputStream().use { src.copyTo(it) }
            }
            check(temp.renameTo(model))
        }
        val api = TessBaseAPI()
        try {
            check(api.init(root.absolutePath, "ben"))
            api.setImage(bitmap)
            return api.getUTF8Text().orEmpty()
        } finally { api.recycle() }
    }
    val client = if (language == "hi")
        TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
    else TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    return try {
        Tasks.await(client.process(InputImage.fromBitmap(bitmap, 0))).text
    } finally { client.close() }
}
