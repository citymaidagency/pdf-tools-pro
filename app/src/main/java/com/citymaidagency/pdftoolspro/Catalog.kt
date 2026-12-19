package com.citymaidagency.pdftoolspro

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun Heading(text: String) {
    Text(text, Modifier.padding(top = 12.dp, bottom = 3.dp),
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
fun Search(value: String, hint: Int, change: (String) -> Unit) {
    TextField(value, change, modifier = Modifier.fillMaxWidth(), shape = Tile,
        placeholder = { Text(s(hint)) }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = { if (value.isNotEmpty()) IconButton(onClick = { change("") }) {
            Icon(Icons.Rounded.Close, s(R.string.clear))
        } }, singleLine = true, colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedIndicatorColor = Color.Transparent, focusedIndicatorColor = Color.Transparent))
}

@Composable
private fun ScanHero(start: () -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = Red, contentColor = Color.White) {
        Box(Modifier.background(Brush.linearGradient(listOf(Color(0xFFBA1332),Color(0xFFEB2941), Color(0xFFFA514A))))) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(Color.White.copy(.08f), size.width * .34f, center.copy(x = size.width * .91f))
                drawCircle(Color.White.copy(.08f), size.width * .24f, center.copy(x = size.width * .91f))
            }
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(s(R.string.t_scan), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(s(R.string.scan_sub), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = start, colors = ButtonDefaults.buttonColors(Color.White, Red)) {
                        Icon(Icons.Rounded.PhotoCamera, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s(R.string.start), fontWeight = FontWeight.Bold)
                    }
                }
                Box(Modifier.size(94.dp), contentAlignment = Alignment.Center) {
                    Surface(Modifier.size(55.dp, 76.dp).rotate(-13f), shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFFFB6BB)) {}
                    Surface(Modifier.size(58.dp, 76.dp).rotate(8f), shape = RoundedCornerShape(6.dp),
                        color = Color.White) {
                        Column(Modifier.padding(9.dp),verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(15.dp).background(Red, RoundedCornerShape(3.dp)))
                            repeat(4) { Box(Modifier.fillMaxWidth(if (it == 3) .65f else 1f).height(3.dp)
                                .background(Color(0xFFCACFE0), CircleShape)) }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0xFF5CEADA), CircleShape))
                }
            }
        }
    }
}

@Composable
fun Catalog(vm: Workspace, home: Boolean, config: Config, docs: List<Document>,
            history: List<Operation>, ads: AdManager) {
    var query by rememberSaveable { mutableStateOf("") }
    val text = query.trim()
    val matching = Tool.entries.filter { s(it.label).contains(text, true) ||
        it.name.replace('_',' ').contains(text, true) || s(it.group).contains(text, true) }
    val popular = listOf(Tool.IMAGE, Tool.COMPRESS, Tool.MERGE, Tool.SPLIT, Tool.JPG, Tool.VIEW,
        Tool.PROTECT, Tool.UNLOCK, Tool.SIGN)
    val recent = history.mapNotNull { h -> Tool.entries.find { it.name == h.tool } }.distinct().take(3)
    LazyVerticalGrid(GridCells.Adaptive(98.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 36.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) { Search(query, R.string.search) { query = it } }
        fun section(label: Int, list: List<Tool>) {
            if (list.isEmpty()) return
            item(span = { GridItemSpan(maxLineSpan) }) { Heading(s(label)) }
            items(list) { t ->
                Surface(onClick = { vm.open(t) }, shape = Tile, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 4.dp, vertical = 13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val tint = when (t.group) {
                            R.string.secure -> Color(0xFF6753C5)
                            R.string.to_pdf -> Color(0xFF166BD1)
                            R.string.from_pdf -> Color(0xFF098172)
                            else -> Red
                        }
                        Box(Modifier.size(46.dp).background(tint.copy(.12f), RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(t.icon, null, Modifier.size(28.dp), tint = if (MaterialTheme.colorScheme.surface.luminance() < .3f)
                                lerp(tint, Color.White, .45f) else tint)
                        }
                        Text(s(t.label), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
                            minLines = 2, fontWeight = FontWeight.SemiBold)
                    }
                    if (t.name in config.favorites) Box(Modifier.fillMaxWidth().padding(6.dp)) {
                        Icon(Icons.Rounded.Star, s(R.string.favorites), Modifier.size(16.dp).align(Alignment.TopEnd), Color(0xFFF49D16))
                    }
                }
            }
        }
        if (text.isNotBlank()) {
            if (matching.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Text(s(R.string.empty)) }
            section(R.string.all_tools, matching)
        } else {
            if (home) {
                item(span = { GridItemSpan(maxLineSpan) }) { ScanHero { vm.open(Tool.SCAN) } }
                section(R.string.popular, popular)
                section(R.string.favorites, Tool.entries.filter { it.name in config.favorites })
                section(R.string.recent_tools, recent)
                if (docs.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { Heading(s(R.string.recent_docs)) }
                    items(docs.take(3), span = { GridItemSpan(maxLineSpan) }) { doc ->
                        DocumentRow(doc, { openDocument(vm, doc) }) {
                            IconButton(onClick = { vm.tab = 2 }) { Icon(Icons.Rounded.FolderOpen, s(R.string.files)) }
                        }
                    }
                }
            }
            listOf(R.string.to_pdf, R.string.from_pdf, R.string.organize, R.string.edit,
                R.string.secure, R.string.scanning, R.string.read, R.string.advanced).forEach { group ->
                section(group, Tool.entries.filter { it.group == group })
            }
            if (home) item(span = { GridItemSpan(maxLineSpan) }) { Banner(ads) }
        }
    }
}
