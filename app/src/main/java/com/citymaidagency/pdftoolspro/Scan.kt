package com.citymaidagency.pdftoolspro

import android.app.Activity
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.google.mlkit.vision.documentscanner.*
import kotlinx.coroutines.*
import java.io.File

@Composable
fun Scanner(vm: Workspace, choose: () -> Unit) {
    val a = requireNotNull(androidx.activity.compose.LocalActivity.current)
    val camera = rememberLauncherForActivityResult(TakePicture()) { ok ->
        vm.capture?.let { capture ->
            if (ok) vm.import(listOf(FileProvider.getUriForFile(a, a.packageName + ".files", capture)), camera = capture)
            else capture.delete()
        }
        vm.capture = null
    }
    val smart = rememberLauncherForActivityResult(StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pages = GmsDocumentScanningResult.fromActivityResultIntent(result.data)?.pages
            vm.import(pages.orEmpty().map { it.imageUri })
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
            runCatching {
                val dir = File(a.cacheDir, "scans").apply { mkdirs() }
                val file = File.createTempFile("camera-", ".jpg", dir)
                vm.capture = file
                camera.launch(FileProvider.getUriForFile(a, a.packageName + ".files", file))
            }.onFailure { vm.capture?.delete(); vm.capture = null; vm.message = R.string.failed }
        }) { Text(s(R.string.camera)) }
        OutlinedButton(onClick = choose) { Text(s(R.string.gallery)) }
    }
    OutlinedButton(onClick = {
        val options = GmsDocumentScannerOptions.Builder().setGalleryImportAllowed(true).setPageLimit(30)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL).build()
        GmsDocumentScanning.getClient(options).getStartScanIntent(a)
            .addOnSuccessListener(a) { smart.launch(IntentSenderRequest.Builder(it).build()) }
            .addOnFailureListener(a) { vm.message = R.string.failed }
    }) { Text(s(R.string.smart)) }
    Text(s(R.string.download), style = MaterialTheme.typography.bodySmall)
}

@Composable
fun AdjustScan(vm: Workspace) {
    val o = vm.options
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    val doc = vm.inputs.getOrNull(page) ?: vm.inputs.firstOrNull()
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(doc, o) {
        delay(100)
        preview = if (doc == null) null else withContext(Dispatchers.IO) {
            runCatching { enhance(decode(doc.file(context), 750), o) }.getOrNull()
        }
    }
    preview?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().height(200.dp)) }
    if (vm.inputs.size > 1) {
        Row {
            TextButton(onClick = { page-- }, enabled = page > 0) { Text(s(R.string.previous)) }
            TextButton(onClick = { page++ }, enabled = page < vm.inputs.lastIndex) { Text(s(R.string.next_page)) }
        }
    }
    Choices(listOf(R.string.color, R.string.gray, R.string.bw), o.filter) { vm.options = o.copy(filter = it) }
    Text(s(R.string.brightness))
    Slider(o.brightness, { vm.options = o.copy(brightness = it) }, valueRange = -100f..100f)
    Text(s(R.string.contrast))
    Slider(o.contrast, { vm.options = o.copy(contrast = it) }, valueRange = .4f..2f)
    Text(s(R.string.crop))
    Slider(o.crop, { vm.options = o.copy(crop = it) }, valueRange = 0f..0.22f)
    Text(s(R.string.perspective))
    Slider(o.perspective, { vm.options = o.copy(perspective = it) }, valueRange = -.18f..0.18f)
    Heading(s(R.string.output))
    Choices(listOf(R.string.t_image, R.string.t_to_jpg, R.string.t_ocr), o.scanMode) {
        vm.options = o.copy(scanMode = it)
    }
}
