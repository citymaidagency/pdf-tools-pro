package com.citymaidagency.pdftoolspro

import android.content.*
import android.text.format.Formatter
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

val levels = listOf(R.string.high, R.string.balanced, R.string.small)

@Composable
fun Languages(language: String, system: Boolean, update: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val names = mapOf("" to s(R.string.system), "en" to "English", "bn" to "বাংলা", "hi" to "हिन्दी")
        names.forEach { (code, name) ->
            if (system || code.isNotEmpty()) FilterChip(language == code, { update(code) }, { Text(name) })
        }
    }
}

@Composable
fun Field(value: String, label: Int, multi: Boolean = false, secret: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(value, { if (it.length <= (if (multi) 500000 else 50000)) change(it) },
        label = { Text(s(label)) }, modifier = Modifier.fillMaxWidth(), singleLine = !multi,
        minLines = if (multi) 6 else 1, maxLines = if (multi) 15 else 1,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (secret) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default)
}

@Composable
fun Workbench(vm: Workspace, t: Tool, choose: () -> Unit, save: (Document) -> Unit) {
    val ctx = LocalContext.current
    val input = vm.inputs.firstOrNull()
    val o = vm.options
    val scroll = rememberLazyListState()
    if (t == Tool.VIEW && input != null) { Reader(input, vm); return }
    LaunchedEffect(t, input) {
        if (t == Tool.CREATE && input?.ext == "txt") {
            val text = withContext(Dispatchers.IO) { runCatching { input.file(ctx).readText() }.getOrDefault("") }
            vm.options = o.copy(value = text)
        }
    }
    LaunchedEffect(vm.results) { if (vm.results.isNotEmpty()) scroll.scrollToItem(0) }
    LazyColumn(state = scroll, contentPadding = PaddingValues(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (vm.results.isNotEmpty()) {
            item {
                Heading(s(R.string.success))
                val out = vm.results.first()
                if (input != null && t in listOf(Tool.COMPRESS, Tool.SHRINK)) {
                    Text(Formatter.formatFileSize(ctx, input.size) + " → " + Formatter.formatFileSize(ctx, out.size))
                    Text(s(R.string.savings) + " " + savedPercent(input.size, out.size) + "%")
                    if (out.size == input.size) Text(s(R.string.no_saving))
                }
                if (vm.results.size > 1) TextButton(onClick = { send(ctx, vm.results, vm) }) {
                    Text(s(R.string.share) + " (${vm.results.size})")
                }
            }
            items(vm.results) { doc ->
                DocumentRow(doc, { openDocument(vm, doc) }) {
                    IconButton(onClick = { save(doc) }) { Icon(Icons.Rounded.SaveAlt, s(R.string.export)) }
                    IconButton(onClick = { send(ctx, listOf(doc), vm) }) { Icon(Icons.Rounded.Share, s(R.string.share)) }
                }
            }
            item {
                vm.editor?.let { text ->
                    Field(text, R.string.content_text, multi = true) { vm.editor = it }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        TextButton(onClick = {
                            ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, text))
                        }) { Text(s(R.string.copy)) }
                        TextButton(onClick = { vm.saveText(text) }) { Text(s(R.string.save_text)) }
                        TextButton(onClick = {
                            runCatching {
                                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
                                }, null))
                            }.onFailure { vm.message = R.string.failed }
                        }) { Text(s(R.string.share)) }
                        TextButton(onClick = { vm.open(Tool.CREATE); vm.options = vm.options.copy(value = text) }) {
                            Text(s(R.string.t_create))
                        }
                    }
                }
                HorizontalDivider()
            }
        }
        item {
            if (t == Tool.SCAN) Scanner(vm, choose)
            else if (!t.noFile) {
                if (t == Tool.LOGO) Text(s(R.string.logo_hint))
                OutlinedButton(onClick = choose, modifier = Modifier.fillMaxWidth(),
                    enabled = t != Tool.LOGO || vm.inputs.size < 2) {
                    Icon(Icons.Rounded.Add, null)
                    Text(s(R.string.choose))
                }
                Text(s(R.string.local_desc), style = MaterialTheme.typography.bodySmall)
            }
        }
        if (!t.noFile) itemsIndexed(vm.inputs) { i, file ->
            DocumentRow(file, { if (file.ext == "pdf") vm.open(Tool.VIEW, listOf(file)) else send(ctx, listOf(file), vm, true) }) {
                if (t.multiple && i > 0) IconButton(onClick = {
                    vm.inputs = vm.inputs.toMutableList().apply { add(i-1, removeAt(i)) }
                }) { Icon(Icons.Rounded.ArrowUpward, s(R.string.up)) }
                IconButton(onClick = {
                    vm.inputs = vm.inputs.toMutableList().apply { removeAt(i) }
                }) { Icon(Icons.Rounded.Close, s(R.string.remove)) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (t == Tool.SCAN) AdjustScan(vm)
                if (t == Tool.OCR || t == Tool.SCAN && o.scanMode == 2) {
                    Heading(s(R.string.language))
                    Languages(o.language, false) { vm.options = o.copy(language = it) }
                }
                if (t == Tool.COMPRESS || t == Tool.GRAY) Text(s(R.string.flatten))
                if (t in listOf(Tool.SHRINK, Tool.COMPRESS, Tool.IMAGE, Tool.SCAN, Tool.JPG, Tool.GRAY)) {
                    Heading(s(R.string.compression))
                    Choices(levels, o.quality.ordinal) { vm.options = o.copy(quality = Quality.entries[it]) }
                    Text("JPEG ${o.quality.jpeg}% · ≤ ${o.quality.maxSide} px")
                }
                if (t.ranges || t.needsPage) {
                    Field(o.pages, if (t.needsPage) R.string.page else R.string.page_range) { vm.options = o.copy(pages = it) }
                    if (t in listOf(Tool.JPG, Tool.PNG, Tool.ROTATE)) Text(s(R.string.all_pages))
                }
                if (t == Tool.ROTATE) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(90, 180, 270).forEach { angle ->
                        FilterChip(o.angle == angle, { vm.options = o.copy(angle = angle) }, { Text("$angle°") })
                    }
                }
                if (t == Tool.FORM) Field(o.secondary, R.string.form_field) { vm.options = o.copy(secondary = it) }
                if (t == Tool.HTML) Text(s(R.string.html_hint))
                val label = when (t) {
                    Tool.PROTECT -> R.string.new_password
                    Tool.UNLOCK -> R.string.password
                    Tool.SCALE -> R.string.pixels
                    Tool.CROP -> R.string.margin
                    Tool.RESIZE -> R.string.width
                    Tool.METADATA -> R.string.title_name
                    Tool.CREATE, Tool.HTML, Tool.FORM, Tool.NOTE, Tool.STAMP, Tool.WATERMARK -> R.string.content_text
                    else -> null
                }
                if (label != null) Field(o.value, label, t == Tool.CREATE || t == Tool.HTML || t == Tool.NOTE,
                    t == Tool.PROTECT || t == Tool.UNLOCK) { vm.options = o.copy(value = it) }
                if (t == Tool.RESIZE || t == Tool.METADATA)
                    Field(o.secondary, if (t == Tool.RESIZE) R.string.height else R.string.author) {
                        vm.options = o.copy(secondary = it)
                    }
                if (t == Tool.SIGN) Signature(vm)
                if (t.needsPage || t == Tool.LOGO || t == Tool.WATERMARK) {
                    Text(s(R.string.horizontal))
                    Slider(o.x, { vm.options = o.copy(x = it) }, valueRange = .05f.. .95f)
                    Text(s(R.string.vertical))
                    Slider(o.y, { vm.options = o.copy(y = it) }, valueRange = .05f.. .95f)
                }
                val ready = (t.noFile || input != null) && (label == null || o.value.isNotBlank()) &&
                    (t != Tool.MERGE || vm.inputs.size >= 2) && (t != Tool.LOGO || vm.inputs.size == 2) &&
                    (t != Tool.SIGN || o.strokes.isNotEmpty())
                if (t != Tool.VIEW) Button(enabled = ready && !vm.busy, onClick = {
                    if (t == Tool.PRINT && input != null) printDocument(ctx, input, vm) else vm.process()
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(s(if (t == Tool.PRINT) t.label else R.string.process))
                }
            }
        }
    }
}

@Composable
private fun Signature(vm: Workspace) {
    Text(s(R.string.sign_hint))
    Canvas(Modifier.fillMaxWidth().aspectRatio(2.5f).background(Color.White)
        .border(1.dp, Color.Gray).pointerInput(Unit) {
            detectDragGestures { change, delta ->
                val a = change.position - delta
                val b = change.position
                val o = vm.options
                if (o.strokes.size < 6000) vm.options = o.copy(strokes = o.strokes +
                    Stroke(a.x/size.width, a.y/size.height, b.x/size.width, b.y/size.height))
                change.consume()
            }
        }) {
        vm.options.strokes.forEach { p ->
            drawLine(Color(0xFF193E82), Offset(p.x*size.width, p.y*size.height),
                Offset(p.endX*size.width, p.endY*size.height), 2.dp.toPx())
        }
    }
    TextButton(onClick = { vm.options = vm.options.copy(strokes = emptyList()) }) { Text(s(R.string.clear)) }
}
