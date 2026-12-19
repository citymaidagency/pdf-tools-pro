package com.citymaidagency.pdftoolspro

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.util.Locale

internal val LocalStrings = staticCompositionLocalOf<Resources> { error("Missing language") }
@Composable fun s(key: Int) = LocalStrings.current.getString(key)
val Red = Color(0xFFD91E39)
val Ink = Color(0xFF202331)
val Paper = Color(0xFFF6F7FA)
val Tile = RoundedCornerShape(20.dp)

class MainActivity : ComponentActivity() {
    private val workspace by viewModels<Workspace>()
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PDFBoxResourceLoader.init(applicationContext)
        if (savedInstanceState == null) receive(intent)
        setContent { App(workspace) }
    }

    @Suppress("DEPRECATION")
    private fun receive(intent: Intent) {
        runCatching {
            val uris = when (intent.action) {
                Intent.ACTION_VIEW -> listOfNotNull(intent.data)
                Intent.ACTION_SEND -> listOfNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
                Intent.ACTION_SEND_MULTIPLE -> intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
                else -> return
            }
            require(uris.size in 1..100 && uris.all {
                it.scheme == "content" && it.authority != "$packageName.files"
            })
            workspace.import(uris, incoming = true)
        }.onFailure { workspace.message = R.string.failed }
    }
}

@Composable
fun App(vm: Workspace) {
    val context = LocalContext.current
    val config by vm.preferences.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val resources = remember(config.language, configuration) {
        val updated = Configuration(configuration)
        if (config.language.isNotBlank()) updated.setLocale(Locale.forLanguageTag(config.language))
        context.createConfigurationContext(updated).resources
    }
    val commerce = rememberCommerce(vm)
    val dark = if (config.theme == 0) isSystemInDarkTheme() else config.theme == 2
    val gold = commerce.gold && (commerce.premium || commerce.rewarded)
    val scheme = if (dark) darkColorScheme(
        primary = if (gold) Color(0xFFFFD376) else Color(0xFFFF9AA7),
        onPrimary = Color(0xFF490014), background = Color(0xFF121319),
        surface = Color(0xFF20212B), surfaceVariant = Color(0xFF323440),
        onSurface = Paper, onBackground = Paper, onSurfaceVariant = Color(0xFFC4C4CD),
        secondaryContainer = Color(0xFF54202A), onSecondaryContainer = Color(0xFFFFB3BD)
    ) else lightColorScheme(
        primary = if (gold) Color(0xFF865B08) else Red, onPrimary = Color.White,
        background = Paper, surface = Color.White, surfaceVariant = Color(0xFFEEF0F5),
        onSurface = Ink, onBackground = Ink, onSurfaceVariant = Color(0xFF616678),
        secondaryContainer = Color(0xFFFFE4E7), onSecondaryContainer = Color(0xFFB10B2C)
    )
    CompositionLocalProvider(LocalStrings provides resources) {
        MaterialTheme(colorScheme = scheme) {
            if (commerce.needsAgeScreen) AgeScreen(commerce::chooseAge)
            else Root(vm, config, commerce)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Root(vm: Workspace, config: Config, ads: AdManager) {
    val context = LocalContext.current
    val docs by vm.docs.collectAsStateWithLifecycle(initialValue = emptyList())
    val history by vm.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val snackbar = remember { SnackbarHostState() }
    val strings = LocalStrings.current
    val current = vm.tool
    LaunchedEffect(vm.message) {
        val key = vm.message
        if (key != 0) {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(strings.getString(key))
            vm.message = 0
        }
    }
    val picker = rememberLauncherForActivityResult(OpenMultipleDocuments()) { vm.import(it) }
    val single = rememberLauncherForActivityResult(OpenDocument()) { vm.import(listOfNotNull(it)) }
    val destination = rememberLauncherForActivityResult(StartActivityForResult()) {
        val uri = it.data?.data
        if (it.resultCode == Activity.RESULT_OK && uri != null) vm.saveTo(uri) else vm.export = null
    }
    val choose: () -> Unit = {
        val types = when {
            current == Tool.LOGO -> if (vm.inputs.isEmpty()) arrayOf("application/pdf") else arrayOf("image/jpeg","image/png")
            current == null || current == Tool.OCR -> arrayOf("application/pdf","image/jpeg","image/png")
            current.imageInput -> arrayOf("image/jpeg","image/png")
            else -> arrayOf("application/pdf")
        }
        runCatching {
            if (current != null && (!current.multiple || current == Tool.LOGO)) single.launch(types)
            else picker.launch(types)
        }.onFailure { vm.message = R.string.failed }
    }
    val save: (Document) -> Unit = { file ->
        vm.export = file
        runCatching {
            destination.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = file.mime
                putExtra(Intent.EXTRA_TITLE, file.name)
            })
        }.onFailure { vm.message = R.string.failed }
    }
    fun back() {
        if (vm.busy) { vm.cancel(); return }
        if (current != null) {
            if (vm.results.isNotEmpty()) ads.transition(vm.completed)
            vm.open(null)
        } else vm.tab = 0
    }
    BackHandler(current != null || vm.tab != 0 || vm.busy) { back() }
    val tabs = listOf(R.string.home, R.string.all_tools, R.string.files, R.string.settings)
    val icons = listOf(Icons.Rounded.Home, Icons.Rounded.GridView, Icons.Rounded.Folder, Icons.Rounded.Settings)
    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    if (current != null) IconButton(onClick = ::back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, s(R.string.back))
                    } else if (vm.tab == 0) Surface(Modifier.padding(start = 16.dp).size(38.dp),
                        color = Red, shape = RoundedCornerShape(12.dp)) {
                        Image(painterResource(R.drawable.mark), null)
                    }
                },
                title = { Text(s(current?.label ?: if (vm.tab == 0) R.string.app_name else tabs[vm.tab]),
                    fontWeight = FontWeight.Bold, maxLines = 1) },
                actions = {
                    if (current != null) Favorite(current.name in config.favorites) {
                        vm.configure(config.copy(favorites = if (current.name in config.favorites)
                            config.favorites - current.name else config.favorites + current.name))
                    } else if (vm.tab == 0) {
                        IconButton(onClick = { vm.tab = 2 }) { Icon(Icons.Rounded.History, s(R.string.history)) }
                    }
                }
            )
        },
        bottomBar = {
            if (current == null) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { index, name ->
                    NavigationBarItem(selected = vm.tab == index, onClick = { vm.tab = index },
                        icon = { Icon(icons[index], null) }, label = { Text(s(name), maxLines = 1) })
                }
            }
        }
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 960.dp).fillMaxSize().padding(horizontal = 16.dp)) {
                if (current != null) key(current) { Workbench(vm, current, choose, save) }
                else Crossfade(vm.tab, label = "tabs") { tab ->
                    when (tab) {
                        0,1 -> Catalog(vm, tab == 0, config, docs, history, ads)
                        2 -> FilesScreen(vm, docs, history, choose, save)
                        else -> Settings(vm, config, ads)
                    }
                }
            }
        }
    }
    if (vm.busy) AlertDialog(onDismissRequest = {}, title = { Text(s(R.string.working)) },
        text = {
            if (vm.progress < 0) LinearProgressIndicator(Modifier.fillMaxWidth())
            else LinearProgressIndicator(progress = { vm.progress }, modifier = Modifier.fillMaxWidth())
        }, confirmButton = { TextButton(onClick = vm::cancel) { Text(s(R.string.cancel)) } })
}

@Composable
fun Favorite(active: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(if (active) Icons.Rounded.Star else Icons.Rounded.StarOutline, s(R.string.favorites),
            tint = if (active) Color(0xFFF49D16) else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
