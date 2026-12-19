package com.citymaidagency.pdftoolspro

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.text.format.Formatter
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

fun openDocument(vm: Workspace, doc: Document) {
    when (doc.ext) {
        "pdf" -> vm.open(Tool.VIEW, listOf(doc))
        "txt" -> vm.open(Tool.CREATE, listOf(doc))
        else -> vm.open(Tool.IMAGE, listOf(doc))
    }
}

fun send(context: Context, files: List<Document>, vm: Workspace, view: Boolean = false) {
    runCatching {
        val uris = ArrayList(files.map { it.uri(context) })
        val type = files.map { it.mime }.distinct().singleOrNull() ?: "*/*"
        val request = Intent().apply {
            if (view) {
                action = Intent.ACTION_VIEW
                setDataAndType(uris.first(), type)
            } else {
                this.type = type
                if (uris.size == 1) {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                } else {
                    action = Intent.ACTION_SEND_MULTIPLE
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                }
            }
            clipData = ClipData.newRawUri(null, uris.first()).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(request, null))
    }.onFailure { vm.message = R.string.failed }
}

@Composable
fun DocumentRow(doc: Document, click: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    Surface(shape = Tile) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(onClick = click).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(when (doc.ext) {
                    "pdf" -> Icons.Rounded.PictureAsPdf
                    "txt" -> Icons.Rounded.Description
                    else -> Icons.Rounded.Photo
                }, null, Modifier.size(28.dp), MaterialTheme.colorScheme.primary)
                Column(Modifier.padding(start = 10.dp)) {
                    Text(doc.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                    Text(Formatter.formatShortFileSize(LocalContext.current, doc.size) + " · " +
                        DateFormat.getDateInstance(DateFormat.SHORT).format(Date(doc.date)),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            actions()
        }
    }
}

@Composable
fun Choices(labels: List<Int>, index: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, key ->
            FilterChip(selected = index == i, onClick = { onSelect(i) }, label = { Text(s(key)) })
        }
    }
}

@Composable
fun FilesScreen(vm: Workspace, files: List<Document>, history: List<Operation>,
                choose: () -> Unit, save: (Document) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableIntStateOf(0) }
    var mode by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var delete by remember { mutableStateOf(listOf<Document>()) }
    var rename by remember { mutableStateOf<Document?>(null) }
    var chooseTool by remember { mutableStateOf(listOf<Document>()) }
    val picked = files.filter { it.key in selected }
    val items = files.filter { (mode == 0 || it.favorite) && it.name.contains(query, true) }.let { list ->
        when (sort) {
            1 -> list.sortedBy { it.name.lowercase() }
            2 -> list.sortedByDescending { it.size }
            else -> list
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Choices(listOf(R.string.files, R.string.favorites, R.string.history), mode) { mode = it; selected = emptySet() }
        if (mode == 2) {
            if (history.isEmpty()) Text(s(R.string.empty))
            LazyColumn {
                items(history) { op ->
                    Tool.entries.find { it.name == op.tool }?.let { t ->
                        ListItem(headlineContent = { Text(s(t.label)) }, leadingContent = { Icon(t.icon, null) },
                            supportingContent = { Text(DateFormat.getDateTimeInstance().format(Date(op.date))) },
                            modifier = Modifier.clickable { vm.open(t) })
                    }
                }
            }
        } else {
            Search(query, R.string.find) { query = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (picked.isEmpty()) {
                    Button(onClick = choose) { Text(s(R.string.import_files)) }
                    Spacer(Modifier.width(8.dp))
                    Choices(listOf(R.string.sort_date, R.string.sort_name, R.string.sort_size), sort) { sort = it }
                } else {
                    IconButton(onClick = { selected = emptySet() }) { Icon(Icons.Rounded.Close, s(R.string.cancel)) }
                    Text(picked.size.toString(),Modifier.weight(1f))
                    IconButton(onClick = { chooseTool = picked }) { Icon(Icons.Rounded.GridView, s(R.string.choose_tool)) }
                    IconButton(onClick = { send(context, picked, vm) }) { Icon(Icons.Rounded.Share, s(R.string.share)) }
                    IconButton(onClick = { delete = picked }) { Icon(Icons.Rounded.Delete, s(R.string.delete)) }
                }
            }
            Text(s(R.string.local_desc), style = MaterialTheme.typography.bodySmall)
            if (items.isEmpty()) Text(s(if (files.isEmpty()) R.string.empty_files else R.string.empty))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.key }) { item ->
                    var menu by remember { mutableStateOf(false) }
                    fun toggle() { selected = if (item.key in selected) selected - item.key else selected + item.key }
                    DocumentRow(item, { if (picked.isEmpty()) openDocument(vm, item) else toggle() }) {
                        if (picked.isNotEmpty()) Checkbox(item.key in selected, { toggle() })
                        else Favorite(item.favorite) { vm.favorite(item) }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, s(R.string.more)) }
                            DropdownMenu(menu, { menu = false }) {
                                @Composable fun option(label: Int, action: () -> Unit) {
                                    DropdownMenuItem(text = { Text(s(label)) }, onClick = { menu = false; action() })
                                }
                                option(R.string.select, ::toggle)
                                option(R.string.open) { openDocument(vm, item) }
                                if (item.ext != "txt") option(R.string.choose_tool) { chooseTool = listOf(item) }
                                option(R.string.export) { save(item) }
                                option(R.string.share) { send(context, listOf(item), vm) }
                                option(R.string.other_app) { send(context, listOf(item), vm, true) }
                                option(R.string.rename) { rename = item }
                                option(R.string.delete) { delete = listOf(item) }
                            }
                        }
                    }
                }
            }
        }
    }
    if (delete.isNotEmpty()) AlertDialog(onDismissRequest = { delete = emptyList() },
        title = { Text(s(R.string.confirm_delete)) }, confirmButton = {
            Button(onClick = { vm.delete(delete); delete = emptyList(); selected = emptySet() }) { Text(s(R.string.delete)) }
        }, dismissButton = { TextButton(onClick = { delete = emptyList() }) { Text(s(R.string.cancel)) } })
    rename?.let { item ->
        var name by remember { mutableStateOf(item.name.substringBeforeLast('.')) }
        AlertDialog(onDismissRequest = { rename = null }, title = { Text(s(R.string.rename)) },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = { Button(onClick = { vm.rename(item, name); rename = null }) { Text(s(R.string.save)) } })
    }
    if (chooseTool.isNotEmpty()) AlertDialog(onDismissRequest = { chooseTool = emptyList() },
        title = { Text(s(R.string.choose_tool)) }, text = {
            val compatible = Tool.entries.filter { t ->
                !t.noFile && (chooseTool.size == 1 || t.multiple) && chooseTool.all { t.accepts(it.ext) }
            }
            if (compatible.isEmpty()) Text(s(R.string.empty))
            LazyColumn { items(compatible) { t ->
                ListItem(leadingContent = { Icon(t.icon, null) }, headlineContent = { Text(s(t.label)) },
                    modifier = Modifier.clickable { vm.open(t, chooseTool.sortedBy { it.ext != "pdf" }) })
            } }
        }, confirmButton = { TextButton(onClick = { chooseTool = emptyList() }) { Text(s(R.string.cancel)) } })
}
