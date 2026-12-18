package com.citymaidagency.pdftoolspro

import android.content.Context
import android.graphics.Bitmap
import android.os.*
import android.print.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.io.FileOutputStream

@Composable
fun Reader(file: Document, vm: Workspace) {
    val context = LocalContext.current
    var page by remember(file) { mutableIntStateOf(0) }
    var count by remember(file) { mutableIntStateOf(0) }
    var image by remember(file) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(file) { mutableStateOf(false) }
    var zoom by remember(file, page) { mutableFloatStateOf(1f) }
    var translation by remember(file, page) { mutableStateOf(Offset.Zero) }
    val state = rememberTransformableState { factor, delta, _ ->
        zoom = (zoom * factor).coerceIn(1f, 5f)
        translation = if (zoom <= 1) Offset.Zero else translation + delta
    }
    LaunchedEffect(file, page) {
        image = null
        failed = false
        try {
            val (n, bitmap) = withContext(Dispatchers.IO) {
                renderer(file.file(context)) { pdf ->
                    pdf.pageCount to pdf.openPage(page).use { render(it, 2000) }
                }
            }
            count = n
            image = bitmap
        } catch (e: CancellationException) { throw e }
        catch (_: OutOfMemoryError) { failed = true; vm.message = R.string.low_memory }
        catch (_: Exception) { failed = true; vm.message = R.string.failed }
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { page-- }, enabled = page > 0) { Text(s(R.string.previous)) }
            Text("${page+1} / $count")
            TextButton(onClick = { page++ }, enabled = page+1 < count) { Text(s(R.string.next_page)) }
        }
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().transformable(state),
            contentAlignment = Alignment.Center) {
            val b = image
            if (b != null) Image(b.asImageBitmap(), file.name, Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom; scaleY = zoom; translationX = translation.x; translationY = translation.y
            }) else if (failed) Button(onClick = { vm.open(Tool.UNLOCK, listOf(file)) }) { Text(s(R.string.t_unlock)) }
            else CircularProgressIndicator()
        }
        Row {
            TextButton(onClick = { zoom = 1f; translation = Offset.Zero }) { Text("100%") }
            TextButton(onClick = { vm.open(Tool.PRINT, listOf(file)) }) { Text(s(R.string.t_print)) }
            TextButton(onClick = { send(context, listOf(file), vm) }) { Text(s(R.string.share)) }
        }
    }
}

fun printDocument(context: Context, doc: Document, vm: Workspace) {
    val file = doc.file(context)
    runCatching {
        context.getSystemService(PrintManager::class.java).print(doc.name, object : PrintDocumentAdapter() {
            private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            override fun onLayout(old: PrintAttributes?, new: PrintAttributes, signal: CancellationSignal,
                                  callback: LayoutResultCallback, extras: Bundle?) {
                if (signal.isCanceled) callback.onLayoutCancelled()
                else callback.onLayoutFinished(PrintDocumentInfo.Builder(doc.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN).build(), old != new)
            }
            override fun onWrite(pages: Array<out PageRange>, destination: ParcelFileDescriptor,
                                 signal: CancellationSignal, callback: WriteResultCallback) {
                scope.launch {
                    try {
                        file.inputStream().use { src ->
                            FileOutputStream(destination.fileDescriptor).use { out ->
                                copyBounded(src, out, file.length()) {
                                    if (signal.isCanceled) throw CancellationException()
                                }
                            }
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (_: CancellationException) { callback.onWriteCancelled() }
                    catch (_: Exception) { callback.onWriteFailed(null) }
                }
            }
            override fun onFinish() { scope.cancel() }
        }, null)
    }.onFailure { vm.message = R.string.failed }
}
