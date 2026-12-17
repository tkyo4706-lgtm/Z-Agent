package com.zcode.mobile

import android.app.Activity
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.BitmapFactory
import android.app.role.RoleManager
import android.content.Intent
import java.io.File
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && SettingsStore(this).load().keepAlive) {
            EngineKeepAliveService.start(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (routeAssistToOverlay(intent)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            runCatching { notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
        }
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            ZCodeTheme(vm.settings.themeMode, vm.settings.accent) {
                ZCodeApp(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (SettingsStore(this).load().keepAlive) {
            EngineKeepAliveService.start(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeAssistToOverlay(intent)
    }

    /** In case the system or a saved role points an ASSIST action at the main activity. */
    private fun routeAssistToOverlay(intent: Intent?): Boolean {
        val action = intent?.action ?: return false
        if (action != Intent.ACTION_ASSIST && action != "android.intent.action.VOICE_ASSIST") return false
        startActivity(
            Intent(this, AssistantActivity::class.java).setAction(action)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
        finish()
        return true
    }
}

internal data class ZPalette(
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val bubble: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val good: Color,
    val warn: Color,
    val err: Color,
    val border: Color,
    val isLight: Boolean = true,
    val glassTop: Color = Color(0xCCFFFFFF),
    val glassBottom: Color = Color(0x99FFFFFF),
    val glassSheen: Color = Color(0xFFFFFFFF),
    val glassEdge: Color = Color(0x66FFFFFF),
    val aurora1: Color = Color(0xFF8EC5FF),
    val aurora2: Color = Color(0xFFC4B5FD),
    val aurora3: Color = Color(0xFFFFD2B0),
)

private val accentColors = linkedMapOf(
    "blue" to Color(0xFF2F7BFF),
    "violet" to Color(0xFF8B7CFF),
    "green" to Color(0xFF22C55E),
    "orange" to Color(0xFFF59E0B),
    "pink" to Color(0xFFEC4899),
)

private fun accentColor(id: String): Color = accentColors[id] ?: accentColors["blue"]!!

private fun paletteFor(mode: String, accentId: String): ZPalette {
    val accent = accentColor(accentId)
    return if (mode == "light") ZPalette(
        bg = Color(0xFFF2F2F7), surface = Color(0xCCFFFFFF), surfaceHigh = Color(0xB3E5E5EA),
        bubble = Color(0xB3FFFFFF), text = Color(0xFF111113), muted = Color(0xFF6C6C72),
        accent = accent, onAccent = Color.White, good = Color(0xFF1FBF6B),
        warn = Color(0xFFFF9500), err = Color(0xFFFF3B30), border = Color(0x1F000000),
        isLight = true,
        glassTop = Color(0xCCFFFFFF), glassBottom = Color(0x99FFFFFF),
        glassSheen = Color(0xB3FFFFFF), glassEdge = Color(0x66FFFFFF),
    ) else ZPalette(
        bg = Color(0xFF000000), surface = Color(0xCC1C1C1E), surfaceHigh = Color(0xB32C2C2E),
        bubble = Color(0xCC2C2C2E), text = Color(0xFFF5F5F7), muted = Color(0xFFA1A1AA),
        accent = accent, onAccent = Color.White, good = Color(0xFF34C759),
        warn = Color(0xFFFF9F0A), err = Color(0xFFFF453A), border = Color(0x29FFFFFF),
        isLight = false,
        glassTop = Color(0xCC2A2A2D), glassBottom = Color(0x99151517),
        glassSheen = Color(0x4DFFFFFF), glassEdge = Color(0x26FFFFFF),
    )
}

/** Translucent frosted glass: soft shadow, matte tint, luminous rim, optional real backdrop blur. */
private fun Modifier.liquidGlass(
    p: ZPalette,
    shape: Shape,
    elevation: Dp = 10.dp,
    tint: Color? = null,
    hazeState: HazeState? = null,
): Modifier {
    val fillColors = if (tint != null) {
        listOf(
            tint.copy(alpha = if (p.isLight) 0.28f else 0.32f),
            tint.copy(alpha = if (p.isLight) 0.12f else 0.16f),
        )
    } else {
        val factor = if (hazeState != null) 0.58f else 1f
        listOf(
            p.glassTop.copy(alpha = p.glassTop.alpha * factor),
            p.glassBottom.copy(alpha = p.glassBottom.alpha * factor),
        )
    }
    // Avoid Modifier.shadow here: its shadow layer paints an opaque/rectangular backing behind
    // translucent glass on Android, which shows up as an unwanted rectangle inside cards.
    var m = this.clip(shape)
    if (hazeState != null) {
        val tintColor = if (p.isLight) Color.White else Color(0xFF1C1C1E)
        m = m.hazeEffect(state = hazeState) {
            blurRadius = 22.dp
            backgroundColor = Color.Transparent
            tints = listOf(HazeDefaults.tint(tintColor))
            fallbackTint = HazeDefaults.tint(tintColor)
            noiseFactor = 0.08f
        }
    }
    return m
        .background(Brush.verticalGradient(fillColors), shape)
        .border(
            1.dp,
            Brush.linearGradient(listOf(p.glassSheen, p.glassEdge, p.glassSheen)),
            shape,
        )
}

internal val LocalZPalette = staticCompositionLocalOf { paletteFor("dark", "blue") }

@Composable
fun ZCodeTheme(themeMode: String, accentId: String, content: @Composable () -> Unit) {
    val p = paletteFor(themeMode, accentId)
    val scheme = if (themeMode == "light") {
        lightColorScheme(
            primary = p.accent, onPrimary = p.onAccent, primaryContainer = p.accent.copy(alpha = 0.14f), onPrimaryContainer = p.accent,
            secondary = p.muted, onSecondary = Color.White, secondaryContainer = p.surfaceHigh, onSecondaryContainer = p.text,
            tertiary = p.warn, onTertiary = Color.White, tertiaryContainer = p.warn.copy(alpha = 0.16f), onTertiaryContainer = p.warn,
            background = p.bg, onBackground = p.text, surface = p.surface, onSurface = p.text,
            surfaceVariant = p.surfaceHigh, onSurfaceVariant = p.muted,
            outline = p.border, outlineVariant = p.border, error = p.err, onError = Color.White,
            errorContainer = p.err.copy(alpha = 0.12f), onErrorContainer = p.err,
            surfaceTint = p.accent, inverseSurface = p.text, inverseOnSurface = p.surface, inversePrimary = p.accent,
            surfaceContainerLowest = p.surface, surfaceContainerLow = p.surface, surfaceContainer = p.surface,
            surfaceContainerHigh = p.surface, surfaceContainerHighest = p.surfaceHigh,
        )
    } else {
        darkColorScheme(
            primary = p.accent, onPrimary = p.onAccent, primaryContainer = p.accent.copy(alpha = 0.20f), onPrimaryContainer = p.accent,
            secondary = p.muted, onSecondary = Color.Black, secondaryContainer = p.surfaceHigh, onSecondaryContainer = p.text,
            tertiary = p.warn, onTertiary = Color.Black, tertiaryContainer = p.warn.copy(alpha = 0.18f), onTertiaryContainer = p.warn,
            background = p.bg, onBackground = p.text, surface = p.surface, onSurface = p.text,
            surfaceVariant = p.surfaceHigh, onSurfaceVariant = p.muted,
            outline = p.border, outlineVariant = p.border, error = p.err, onError = Color.White,
            errorContainer = p.err.copy(alpha = 0.16f), onErrorContainer = p.err,
            surfaceTint = p.accent, inverseSurface = p.text, inverseOnSurface = p.surface,
            surfaceContainerLowest = p.bg, surfaceContainerLow = p.surface, surfaceContainer = p.surface,
            surfaceContainerHigh = p.surfaceHigh, surfaceContainerHighest = p.surfaceHigh,
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = themeMode == "light"
            controller.isAppearanceLightNavigationBars = themeMode == "light"
        }
    }
    CompositionLocalProvider(LocalZPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZCodeApp(vm: MainViewModel) {
    val p = LocalZPalette.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var quickSheet by remember { mutableStateOf(false) }
    var modelSheet by remember { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var brandBounds by remember { mutableStateOf<Rect?>(null) }
    val hazeState = remember { HazeState() }

    LaunchedEffect(vm.modelPickerRequest) {
        if (vm.modelPickerRequest > 0) {
            kotlinx.coroutines.delay(120)
            quickSheet = false
            modelSheet = true
        }
    }

    BackHandler(enabled = vm.page != AppPage.CHAT && vm.page != AppPage.ONBOARDING) { vm.back() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.autoCheckForUpdates()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) { vm.autoCheckForUpdates() }
    LaunchedEffect(vm.page) {
        if (vm.page != AppPage.CHAT) showSplash = false
    }

    Box(Modifier.fillMaxSize().background(p.bg)) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = vm.page == AppPage.CHAT,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(296.dp),
                    drawerContainerColor = p.surface.copy(alpha = if (p.isLight) 0.94f else 0.92f),
                    drawerContentColor = p.text,
                ) {
                    DrawerContent(
                        vm = vm,
                        onClose = { scope.launch { drawerState.close() } },
                        onNavigate = { target ->
                            scope.launch { drawerState.close() }
                            vm.go(target)
                        },
                    )
                }
            },
        ) {
            Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                when (vm.page) {
                    AppPage.ONBOARDING -> OnboardingPage(vm)
                    AppPage.CHAT -> ChatPage(vm, onMenu = { scope.launch { drawerState.open() } }, onQuick = { quickSheet = true }, hazeState = hazeState, hideBrand = showSplash, onBrandBounds = { brandBounds = it })
                    AppPage.FILES -> FilesPage(vm)
                    AppPage.TERMINAL -> TerminalPage(vm)
                    AppPage.PLUGINS -> PluginsPage(vm)
                    AppPage.PHONE -> PhonePage(vm)
                    AppPage.PHONE_POLICY -> PhonePolicyPage(vm)
                    AppPage.SETTINGS -> SettingsPage(vm)
                    AppPage.MODELS -> ModelsPage(vm)
                    AppPage.PROVIDER_EDIT -> ProviderEditPage(vm)
                    AppPage.CHAT_SETTINGS -> ChatSettingsPage(vm)
                    AppPage.APPEARANCE -> AppearancePage(vm)
                    AppPage.BACKGROUND -> BackgroundPage(vm)
                    AppPage.ABOUT -> AboutPage(vm)
                    AppPage.HISTORY -> HistoryPage(vm)
                    AppPage.WORKBENCH -> WorkbenchPage(vm)
                    AppPage.USAGE -> UsagePage(vm)
                }
            }
        }
    }
    if (quickSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { quickSheet = false },
            sheetState = sheetState,
            containerColor = p.surface.copy(alpha = if (p.isLight) 0.96f else 0.94f),
            contentColor = p.text,
        ) {
            QuickPanel(vm, onDismiss = { quickSheet = false })
        }
    }
    if (modelSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { modelSheet = false },
            sheetState = sheetState,
            containerColor = p.surface.copy(alpha = if (p.isLight) 0.96f else 0.94f),
            contentColor = p.text,
        ) {
            ModelPickerSheet(
                vm = vm,
                onDismiss = { modelSheet = false },
                onManage = { modelSheet = false; vm.go(AppPage.MODELS) },
            )
        }
    }
    if (!showSplash && vm.showUpdatePrompt && vm.updateAvailable) {
        UpdatePromptDialog(vm, onDismiss = { vm.dismissUpdatePrompt() })
    }
    if (showSplash && vm.page == AppPage.CHAT) {
        ZAgentSplash(vm, brandBounds = brandBounds, onFinished = { showSplash = false })
    }
}

@Composable
private fun UpdatePromptDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    val p = LocalZPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (vm.updateDownloaded) "新版本已下载" else "发现新版本 ${vm.latestVersion}",
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column {
                Text(
                    when {
                        vm.updateDownloading -> "正在下载更新 ${vm.updateProgress}%"
                        vm.updateDownloaded -> "下载完成，点击安装更新。"
                        else -> "当前版本 ${BuildConfig.VERSION_NAME}"
                    },
                    fontSize = 12.sp, color = p.muted,
                )
                if (!vm.updateDownloading && !vm.updateDownloaded && vm.latestNotes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        vm.latestNotes.trim().take(500), fontSize = 12.sp, color = p.text,
                        maxLines = 8, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (vm.updateError.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(vm.updateError, fontSize = 11.sp, color = p.err)
                }
                if (vm.updateDownloading) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (vm.updateProgress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = p.accent, trackColor = p.surfaceHigh,
                    )
                }
            }
        },
        confirmButton = {
            when {
                vm.updateDownloaded -> TextButton(onClick = { vm.installDownloadedUpdate() }) { Text("安装更新") }
                vm.updateDownloading -> TextButton(onClick = {}, enabled = false) { Text("下载中 ${vm.updateProgress}%") }
                else -> TextButton(onClick = { vm.downloadUpdate() }) { Text("下载更新") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (vm.updateDownloading) "后台下载" else "稍后") }
        },
    )
}

@Composable
private fun DrawerContent(vm: MainViewModel, onClose: () -> Unit, onNavigate: (AppPage) -> Unit) {
    val p = LocalZPalette.current
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_terminal_logo),
                contentDescription = "Z Agent",
                modifier = Modifier.size(38.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("Z Agent", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.text)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (vm.engineReady) p.good else p.warn))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (vm.engineReady) "引擎就绪 · ${vm.settings.active.name}" else vm.engineStatus,
                        fontSize = 10.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = { onClose(); vm.resetToChat(); vm.newChat() },
                enabled = vm.engineReady && !vm.starting && !vm.running,
            ) { Icon(Icons.Rounded.Add, contentDescription = "新对话", tint = p.text) }
        }
        Spacer(Modifier.height(4.dp))
        ConversationListBody(
            vm = vm,
            onOpen = { id ->
                onClose()
                vm.openConversation(id)
            },
            modifier = Modifier.weight(1f),
        )
        val settingsCardShape = RoundedCornerShape(18.dp)
        Surface(
            onClick = { onClose(); onNavigate(AppPage.WORKBENCH) },
            shape = settingsCardShape, color = Color.Transparent,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                .liquidGlass(p, settingsCardShape, 8.dp),
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(p.surfaceHigh),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Settings, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("设置", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                    Text("工作台 · 模型 · 插件 · 手机操控", fontSize = 10.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.muted, modifier = Modifier.size(18.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(if (vm.engineReady) p.good else p.warn))
            Spacer(Modifier.width(6.dp))
            Text("Z Agent 0.9.25", fontSize = 10.sp, color = p.muted)
            Spacer(Modifier.weight(1f))
            Text("本地引擎", fontSize = 10.sp, color = p.muted)
        }
    }
}

@Composable
private fun WorkbenchPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    PageScaffold("工作台", vm) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
        ) {
            Spacer(Modifier.height(6.dp))
            SidebarItem(Icons.Rounded.Add, "新对话", accent = true) {
                vm.resetToChat(); vm.newChat()
            }
            SidebarItem(Icons.Rounded.Search, "圈选问屏幕") {
                context.startActivity(Intent(context, AssistantActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "工具", fontSize = 10.sp, color = p.muted, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp, top = 2.dp),
            )
            SidebarItem(Icons.Rounded.AutoAwesome, "选择模型") { vm.requestModelPicker() }
            SidebarItem(Icons.Rounded.Tune, "模型接入") { vm.go(AppPage.MODELS) }
            SidebarItem(Icons.Rounded.Extension, "插件市场") { vm.go(AppPage.PLUGINS) }
            SidebarItem(Icons.Rounded.PhoneAndroid, "手机操控与助手") { vm.go(AppPage.PHONE) }
            SidebarItem(Icons.Rounded.FolderOpen, "工作区文件") { vm.go(AppPage.FILES) }
            SidebarItem(Icons.Rounded.Code, "终端") { vm.go(AppPage.TERMINAL) }
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(color = p.border, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
            SidebarItem(Icons.Rounded.Settings, "设置") { vm.go(AppPage.SETTINGS) }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SidebarItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    selected: Boolean = false,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val p = LocalZPalette.current
    val highlight = selected || accent
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
            .liquidGlass(p, shape, if (highlight) 7.dp else 4.dp, tint = if (highlight) p.accent else null),
    ) {
        Row(
            Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (highlight) p.accent.copy(alpha = 0.16f) else p.surfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = if (highlight) p.accent else p.text.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                title, fontSize = 13.5.sp,
                color = if (highlight) p.accent else p.text,
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun PageScaffold(
    title: String,
    vm: MainViewModel,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalZPalette.current
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(Icons.Rounded.ArrowBack, "返回", onClick = { vm.back() })
            Text(
                title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.text,
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            actions()
        }
        Column(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

@Composable
private fun SectionCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalZPalette.current
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        if (title != null) {
            Text(
                title, fontSize = 11.sp, color = p.muted, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp, bottom = 5.dp, top = 4.dp),
            )
        }
        val shape = RoundedCornerShape(22.dp)
        Surface(
            shape = shape, color = Color.Transparent,
            modifier = Modifier.fillMaxWidth().liquidGlass(p, shape, 8.dp),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), content = content)
        }
    }
}

@Composable
private fun ChoicePill(label: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalZPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) p.accent else p.surfaceHigh,
        contentColor = if (selected) p.onAccent else p.text,
    ) {
        Text(
            label,
            fontSize = 12.sp,
            color = if (selected) p.onAccent else p.text,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun GlassIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color? = null,
    size: Dp = 38.dp,
) {
    val p = LocalZPalette.current
    Box(
        modifier = Modifier.size(size)
            .liquidGlass(p, CircleShape, if (enabled) 5.dp else 1.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon, contentDescription = contentDescription,
            tint = (tint ?: p.text).copy(alpha = if (enabled) 1f else 0.45f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun StatusPill(text: String, color: Color, background: Color = color.copy(alpha = 0.15f)) {
    Surface(shape = RoundedCornerShape(50), color = background) {
        Text(text, fontSize = 10.sp, color = color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val p = LocalZPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = p.text)
            if (subtitle.isNotBlank()) Text(subtitle, fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun OnboardingPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_terminal_logo),
                contentDescription = "Z Agent 图标",
                modifier = Modifier.size(96.dp),
            )
            Spacer(Modifier.height(18.dp))
            Text("Z Agent", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = p.text)
            Text("你的手机 AI 助手", fontSize = 15.sp, color = p.muted, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(22.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = p.surface, border = BorderStroke(1.dp, p.border)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OnboardLine("1", "选择模型", "DeepSeek、智谱、OpenAI、Anthropic、本地模型都支持。")
                    OnboardLine("2", "连接手机", "可选：开启无障碍操控，或设为系统默认助手。")
                    OnboardLine("3", "直接开聊", "读写文件、执行命令、装插件，都由本地 Z Code 引擎完成。")
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { vm.go(AppPage.MODELS) },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("开始配置模型", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            TextButton(onClick = { vm.go(AppPage.PHONE) }) { Text("先看看手机操控", color = p.muted, fontSize = 12.sp) }
            Spacer(Modifier.height(4.dp))
            val authorShape = RoundedCornerShape(50)
            Surface(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://space.bilibili.com/1508653145")))
                    }
                },
                shape = authorShape, color = Color.Transparent,
                modifier = Modifier.liquidGlass(p, authorShape, 4.dp, tint = Color(0xFFFB7299)),
            ) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.bili_avatar),
                        contentDescription = "作者 B站头像",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(28.dp).clip(CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("作者 · T0Kyo_ · B站", fontSize = 11.sp, color = p.muted)
                }
            }
        }
    }
}

@Composable
private fun OnboardLine(num: String, title: String, body: String) {
    val p = LocalZPalette.current
    Row {
        Box(Modifier.size(26.dp).clip(CircleShape).background(p.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Text(num, color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = p.text, fontWeight = FontWeight.Medium)
            Text(body, fontSize = 12.sp, color = p.muted)
        }
    }
}

@Composable
private fun ChatPage(
    vm: MainViewModel,
    onMenu: () -> Unit,
    onQuick: () -> Unit,
    hazeState: HazeState? = null,
    hideBrand: Boolean = false,
    onBrandBounds: (Rect) -> Unit = {},
) {
    val p = LocalZPalette.current
    var input by remember { mutableStateOf("") }
    LaunchedEffect(vm.composerDraft) {
        vm.takeComposerDraft()?.let { input = it }
    }
    val activeSummary = vm.history.firstOrNull { it.isActive }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(Icons.Rounded.Menu, "对话列表", onClick = onMenu, size = 42.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier
                        .graphicsLayer { alpha = if (hideBrand) 0f else 1f }
                        .onGloballyPositioned { onBrandBounds(it.boundsInRoot()) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(
                            if (p.isLight) R.drawable.ic_terminal_mark_dark else R.drawable.ic_terminal_mark
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(BrandMarkWidth, BrandMarkHeight),
                    )
                    Spacer(Modifier.width(BrandGap))
                    Text(
                        "Z Agent",
                        style = BrandWordmarkStyle.copy(color = p.text),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(3.dp))
                val modelShape = RoundedCornerShape(50)
                Row(
                    Modifier.fillMaxWidth()
                        .liquidGlass(p, modelShape, 2.dp)
                        .clickable(enabled = !vm.running) { vm.requestModelPicker() }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (vm.engineReady) p.good else p.warn))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (vm.engineReady) "${shortModelName(vm.settings.model)} · ${reasoningLabel(vm.settings.reasoning)}" else vm.engineStatus,
                        fontSize = 11.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(Icons.Rounded.ExpandMore, contentDescription = "选择模型", tint = p.muted, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(Modifier.width(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassIconButton(Icons.Rounded.Tune, "快捷面板", onClick = onQuick, size = 38.dp)
                GlassIconButton(
                    Icons.Rounded.Add, "新对话",
                    onClick = { vm.resetToChat(); vm.newChat() },
                    enabled = vm.engineReady && !vm.starting,
                    tint = if (vm.engineReady) p.text else p.muted,
                    size = 38.dp,
                )
            }
        }
        if (activeSummary != null) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    chatUsageText(activeSummary, vm.settings.active.contextWindow),
                    fontSize = 9.sp, color = p.muted.copy(alpha = 0.82f), maxLines = 1,
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Box(
                Modifier.fillMaxSize().then(if (hazeState != null) Modifier.hazeSource(hazeState) else Modifier),
            ) {
                if (vm.messages.isEmpty()) {
                    MinimalEmpty(vm)
                } else {
                    MessageList(vm)
                }
            }
            ChatComposer(vm, input, Modifier.align(Alignment.BottomCenter), hazeState = hazeState) { input = it }
        }
    }
}

@Composable
private fun MinimalEmpty(vm: MainViewModel) {
    val p = LocalZPalette.current
    Box(Modifier.fillMaxSize().padding(bottom = 70.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "有什么可以帮你？",
                fontSize = 21.sp, fontWeight = FontWeight.Medium,
                color = p.muted.copy(alpha = 0.78f),
            )
            if (!vm.engineReady) {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (vm.starting) "正在启动本地引擎…" else vm.engineStatus,
                    fontSize = 11.sp, color = p.muted.copy(alpha = 0.7f),
                )
                if (!vm.starting) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { vm.startEngine() },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, p.border),
                    ) { Text("启动引擎", fontSize = 12.sp, color = p.text) }
                }
            }
        }
    }
}

@Composable
private fun MessageList(vm: MainViewModel) {
    val listState = rememberLazyListState()
    val last = vm.messages.lastOrNull()
    LaunchedEffect(vm.messages.size, last?.text?.length, last?.reasoning?.length, last?.status, last?.files?.size) {
        if (vm.messages.isNotEmpty()) listState.animateScrollToItem(vm.messages.lastIndex)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(vm.messages, key = { it.id }) { msg -> MessageItem(vm, msg) }
    }
}

@Composable
private fun MessageItem(vm: MainViewModel, msg: UiMessage) {
    val p = LocalZPalette.current
    val scale = vm.settings.fontScale
    if (msg.role == "system") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Surface(shape = RoundedCornerShape(12.dp), color = p.err.copy(alpha = 0.12f)) {
                Text(msg.text, color = p.err, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
        return
    }
    if (msg.role == "user") {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            if (msg.files.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                    msg.files.forEach { file -> ChatFileCard(file) }
                }
            }
            if (msg.text.isNotBlank()) {
                if (msg.files.isNotEmpty()) Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                    color = p.accent,
                    modifier = Modifier.widthIn(max = 300.dp),
                ) {
                    SelectionContainer {
                        Text(
                            msg.text, color = p.onAccent, fontSize = (15 * scale).sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
            if (msg.status != null) {
                Text(
                    msg.status,
                    fontSize = 10.sp,
                    color = if (msg.isError) p.err else p.muted,
                    modifier = Modifier.padding(top = 3.dp, end = 4.dp),
                )
            }
        }
        return
    }
    Row(Modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(R.drawable.ic_terminal_logo),
            contentDescription = null,
            modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Z Agent", fontSize = 11.sp, color = p.muted)
                Spacer(Modifier.width(6.dp))
                if (vm.running && msg.id == vm.messages.lastOrNull()?.id) {
                    CircularProgressIndicator(Modifier.size(10.dp), strokeWidth = 1.5.dp, color = p.accent)
                }
            }
            Spacer(Modifier.height(3.dp))
            if (vm.settings.showReasoning && msg.reasoning.isNotBlank()) {
                ReasoningBlock(msg.id, msg.reasoning)
                Spacer(Modifier.height(6.dp))
            }
            if (msg.text.isNotBlank()) {
                SelectionContainer {
                    Text(msg.text, fontSize = (15 * scale).sp, color = p.text, lineHeight = (22 * scale).sp)
                }
            }
            if (msg.status != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    msg.status, fontSize = 11.sp, color = if (msg.isError) p.err else p.muted,
                )
            }
            if (msg.files.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    msg.files.forEach { file -> ChatFileCard(file) }
                }
            }
            if (msg.text.isNotBlank() && msg.status == null) {
                MessageActions(vm, msg)
            }
        }
    }
}

@Composable
private fun MessageActions(vm: MainViewModel, msg: UiMessage) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        IconButton(onClick = { copyPlainText(context, msg.text) }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "复制", tint = p.muted, modifier = Modifier.size(15.dp))
        }
        IconButton(onClick = { vm.speakMessage(msg.id, msg.text) }, modifier = Modifier.size(30.dp)) {
            Icon(
                if (vm.speakingMessageId == msg.id) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                contentDescription = if (vm.speakingMessageId == msg.id) "停止朗读" else "朗读",
                tint = if (vm.speakingMessageId == msg.id) p.accent else p.muted,
                modifier = Modifier.size(15.dp),
            )
        }
        IconButton(onClick = { sharePlainText(context, msg.text) }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Rounded.Share, contentDescription = "分享文字", tint = p.muted, modifier = Modifier.size(15.dp))
        }
    }
}

private fun copyPlainText(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Z Agent", text))
    Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
}

private fun sharePlainText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "分享文字")) }
        .onFailure { Toast.makeText(context, it.message ?: "分享失败", Toast.LENGTH_SHORT).show() }
}

@Composable
private fun ChatFileCard(file: ChatFile) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    var showViewer by remember(file.id) { mutableStateOf(false) }
    if (file.isImageFile()) {
        val bitmap = rememberChatImage(file, 1200)
        if (bitmap != null) {
            Surface(
                onClick = { showViewer = true },
                shape = RoundedCornerShape(14.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.widthIn(max = 260.dp),
            ) {
                Column {
                    Image(
                        bitmap = bitmap,
                        contentDescription = file.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(170.dp),
                    )
                    Row(Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(file.name, fontSize = 11.sp, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatChatFileSize(file.size), fontSize = 10.sp, color = p.muted)
                        }
                        IconButton(onClick = { shareChatFile(context, file) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Share, contentDescription = "分享文件", tint = p.muted, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
            if (showViewer) ImagePreviewDialog(file) { showViewer = false }
            return
        }
    }
    Surface(
        onClick = { openChatFile(context, file) },
        shape = RoundedCornerShape(14.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier.widthIn(max = 300.dp),
    ) {
        Row(Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = p.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(file.name, fontSize = 12.sp, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatChatFileSize(file.size), fontSize = 10.sp, color = p.muted)
            }
            IconButton(onClick = { shareChatFile(context, file) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Share, contentDescription = "分享文件", tint = p.muted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ImagePreviewDialog(file: ChatFile, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val bitmap = rememberChatImage(file, 2400)
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformable = rememberTransformableState { zoom, pan, _ ->
        val next = (scale * zoom).coerceIn(1f, 8f)
        scale = next
        offset = if (next > 1f) offset + pan else Offset.Zero
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap, contentDescription = file.name, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                        .transformable(transformable)
                        .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                )
            } else {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
            }
            Row(Modifier.align(Alignment.TopStart).padding(top = 26.dp, start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                ViewerIconButton(Icons.Rounded.Close, "关闭图片") { onDismiss() }
                Spacer(Modifier.width(8.dp))
                ViewerIconButton(Icons.Rounded.Share, "分享图片") { shareChatFile(context, file) }
            }
            Text(
                file.name, color = Color.White.copy(alpha = 0.82f), fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 24.dp),
            )
        }
    }
}

@Composable
private fun ViewerIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = Color.Black.copy(alpha = 0.45f)) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun rememberChatImage(file: ChatFile, maxDim: Int): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, file.path, maxDim) {
        value = withContext(Dispatchers.IO) { decodeChatImage(file.path, maxDim)?.asImageBitmap() }
    }
    return bitmap
}

private fun decodeChatImage(path: String, maxDim: Int): android.graphics.Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val w = bounds.outWidth
        val h = bounds.outHeight
        if (w <= 0 || h <= 0) return null
        var sample = 1
        while (maxOf(w, h) / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inJustDecodeBounds = false
            inSampleSize = sample
        }
        BitmapFactory.decodeFile(path, opts)
    }.getOrNull()
}

private fun formatChatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "文件"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    return String.format("%.1f MB", kb / 1024.0)
}

private fun openChatFile(context: Context, file: ChatFile) {
    val f = File(file.path)
    if (!f.isFile) {
        Toast.makeText(context, "文件已不存在", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, file.mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "打开文件"))
    }.onFailure { Toast.makeText(context, it.message ?: "没有可打开此文件的应用", Toast.LENGTH_SHORT).show() }
}

private fun shareChatFile(context: Context, file: ChatFile) {
    val f = File(file.path)
    if (!f.isFile) {
        Toast.makeText(context, "文件已不存在", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享文件"))
    }.onFailure { Toast.makeText(context, it.message ?: "分享失败", Toast.LENGTH_SHORT).show() }
}

@Composable
private fun ReasoningBlock(id: Long, reasoning: String) {
    val p = LocalZPalette.current
    var expanded by remember(id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Surface(
            onClick = { expanded = !expanded },
            shape = RoundedCornerShape(12.dp),
            color = p.surface,
            border = BorderStroke(1.dp, p.border),
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = p.muted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("思考过程", fontSize = 11.sp, color = p.muted, modifier = Modifier.weight(1f))
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null, tint = p.muted, modifier = Modifier.size(16.dp),
                )
            }
        }
        if (expanded) {
            Text(
                reasoning.takeLast(2400), fontSize = 12.sp, color = p.muted,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp),
            )
        }
    }
}

@Composable
private fun ChatComposer(vm: MainViewModel, input: String, modifier: Modifier = Modifier, hazeState: HazeState? = null, onInput: (String) -> Unit) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    val scale = vm.settings.fontScale
    var textFieldValue by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(input)) }
    val attachmentRowScroll = rememberScrollState()
    var showAttachMenu by remember { mutableStateOf(false) }
    var cameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.addChatAttachments(uris)
    }
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) vm.addChatAttachments(uris)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) cameraUri?.let { vm.addChatAttachments(listOf(it)) }
        cameraUri = null
    }
    // Keep the external input state and the basic text field in sync.
    if (textFieldValue.text != input) {
        textFieldValue = androidx.compose.ui.text.input.TextFieldValue(input, androidx.compose.ui.text.TextRange(input.length))
    }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val autoSend = vm.consumeAssistantVoice()
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!text.isNullOrBlank()) {
                if (autoSend && vm.engineReady) {
                    vm.send(text)
                    onInput("")
                } else {
                    onInput(if (input.isBlank()) text else input + " " + text)
                }
            }
        }
    }
    fun launchVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "和 Z Agent 说点什么")
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure { vm.consumeAssistantVoice() }
    }
    LaunchedEffect(vm.voiceRequestId) {
        if (vm.voiceRequestId > 0 && vm.claimVoiceLaunch()) launchVoice()
    }
    Column(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ComposerChip(Icons.Rounded.AutoAwesome, "${shortModelName(vm.settings.model)} · ${reasoningLabel(vm.settings.reasoning)}") {
                if (!vm.running) vm.requestModelPicker()
            }
            ComposerChip(Icons.Rounded.Bolt, modeLabel(vm.settings.active.mode)) { vm.cycleMode() }
            if (vm.settings.phoneControl) ComposerChip(Icons.Rounded.PhoneAndroid, "手机") { vm.go(AppPage.PHONE) }
            if (!vm.engineReady) ComposerChip(Icons.Rounded.Info, if (vm.starting) "引擎启动中" else "启动引擎") {
                if (!vm.starting) vm.startEngine()
            }
        }
        if (vm.pendingAttachments.isNotEmpty() || vm.attachingFiles) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(attachmentRowScroll).padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                vm.pendingAttachments.forEach { file ->
                    Surface(shape = RoundedCornerShape(14.dp), color = p.surface, border = BorderStroke(1.dp, p.border)) {
                        Row(Modifier.padding(start = 10.dp, end = 2.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (file.isImageFile()) {
                                val thumb = rememberChatImage(file, 200)
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb, contentDescription = file.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)),
                                    )
                                } else {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = p.muted, modifier = Modifier.size(14.dp))
                                }
                            } else {
                                Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = p.muted, modifier = Modifier.size(14.dp))
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(file.name, fontSize = 11.sp, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp))
                            IconButton(onClick = { vm.removePendingAttachment(file.id) }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "移除附件", tint = p.muted, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                if (vm.attachingFiles) {
                    Text("正在添加文件…", fontSize = 11.sp, color = p.muted)
                }
            }
        }
        if (vm.attachmentNotice.isNotBlank()) {
            Text(vm.attachmentNotice, fontSize = 10.sp, color = p.err, modifier = Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(4.dp))
        val composerShape = RoundedCornerShape(30.dp)
        Surface(
            shape = composerShape, color = Color.Transparent,
            modifier = Modifier.fillMaxWidth().liquidGlass(p, composerShape, 16.dp, hazeState = hazeState),
        ) {
            Row(
                Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Box {
                    IconButton(
                        onClick = { showAttachMenu = true },
                        enabled = !vm.running && !vm.attachingFiles && vm.pendingAttachments.size < 9,
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "添加文件或图片", tint = p.muted, modifier = Modifier.size(22.dp))
                    }
                    DropdownMenu(expanded = showAttachMenu, onDismissRequest = { showAttachMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("相册") },
                            onClick = {
                                showAttachMenu = false
                                imageLauncher.launch("image/*")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("拍照") },
                            onClick = {
                                showAttachMenu = false
                                runCatching {
                                    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                                    val f = File(dir, "capture-${System.currentTimeMillis()}.jpg").apply { createNewFile() }
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                    cameraUri = uri
                                    cameraLauncher.launch(uri)
                                }.onFailure {
                                    Toast.makeText(context, it.message ?: "无法打开相机", Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("文件") },
                            onClick = {
                                showAttachMenu = false
                                fileLauncher.launch(arrayOf("*/*"))
                            },
                        )
                    }
                }
                IconButton(onClick = { launchVoice() }) {
                    Icon(Icons.Rounded.Mic, contentDescription = "语音输入", tint = p.muted, modifier = Modifier.size(22.dp))
                }
                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { v ->
                        textFieldValue = v
                        onInput(v.text)
                    },
                    modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                    textStyle = TextStyle(color = p.text, fontSize = (15 * scale).sp, lineHeight = (21 * scale).sp),
                    cursorBrush = SolidColor(p.accent),
                    maxLines = 6,
                    decorationBox = { inner ->
                        Box {
                            if (input.isBlank()) {
                                Text(
                                    if (vm.running) "生成中 · 可直接插话…" else "给 Z Agent 发消息…",
                                    color = p.muted, fontSize = (15 * scale).sp,
                                )
                            }
                            inner()
                        }
                    },
                )
                Spacer(Modifier.width(6.dp))
                if (vm.running) {
                    FilledIconButton(
                        onClick = { vm.stopTurn() },
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = p.err),
                    ) { Icon(Icons.Rounded.Stop, contentDescription = "停止整轮", tint = Color.White) }
                    if (input.isNotBlank()) {
                        Spacer(Modifier.width(4.dp))
                        FilledIconButton(
                            onClick = {
                                if (vm.engineReady) {
                                    vm.interject(input)
                                    onInput("")
                                }
                            },
                            enabled = vm.engineReady,
                            modifier = Modifier.size(40.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = p.accent, contentColor = p.onAccent,
                                disabledContainerColor = p.surfaceHigh, disabledContentColor = p.muted,
                            ),
                        ) { Icon(Icons.Rounded.Send, contentDescription = "插话") }
                    }
                } else {
                    val canSend = vm.engineReady && !vm.attachingFiles &&
                        (input.isNotBlank() || vm.pendingAttachments.isNotEmpty())
                    FilledIconButton(
                        onClick = {
                            if (canSend) {
                                vm.send(input)
                                onInput("")
                            }
                        },
                        enabled = canSend,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = p.accent, contentColor = p.onAccent,
                            disabledContainerColor = p.surfaceHigh, disabledContentColor = p.muted,
                        ),
                    ) { Icon(Icons.Rounded.Send, contentDescription = "发送") }
                }
            }
        }
    }
}

@Composable
private fun ComposerChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val p = LocalZPalette.current
    Surface(
        onClick = onClick, shape = RoundedCornerShape(50), color = p.surfaceHigh,
    ) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = p.accent, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, fontSize = 10.sp, color = p.muted, maxLines = 1)
        }
    }
}

private fun marketplaceLabel(raw: String): String = when (raw) {
    "zcode-plugins-official" -> "ZCode 官方插件"
    "claude-plugins-official" -> "Claude 官方插件"
    "zcode-local" -> "本地插件"
    else -> raw
}

private fun modeLabel(mode: String): String = when (mode) {
    "yolo" -> "自动执行"
    "build" -> "构建"
    "edit" -> "编辑"
    "plan" -> "计划"
    else -> mode
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickPanel(vm: MainViewModel, onDismiss: () -> Unit) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("快捷操作", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.text, modifier = Modifier.weight(1f))
            Text(vm.engineStatus, fontSize = 11.sp, color = p.muted)
        }
        Spacer(Modifier.height(12.dp))
        Surface(shape = RoundedCornerShape(18.dp), color = p.surfaceHigh) {
            Column(Modifier.padding(14.dp)) {
                Text("当前模型", fontSize = 11.sp, color = p.muted)
                Text("${vm.settings.active.name} · ${vm.settings.model}", fontSize = 15.sp, color = p.text, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("${if (vm.engineReady) "引擎已就绪" else vm.engineStatus} · 模式 ${modeLabel(vm.settings.active.mode)}", fontSize = 11.sp, color = p.muted)
            }
        }
        Spacer(Modifier.height(10.dp))
        QuickAction(Icons.Rounded.Search, "圈选问屏幕", "冻结当前屏幕，圈画后让模型解释") {
            onDismiss()
            context.startActivity(Intent(context, AssistantActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        QuickAction(Icons.Rounded.Share, "分享当前对话", "导出为 Markdown 文件并分享") {
            onDismiss()
            shareConversationMarkdown(context, vm)
        }
        QuickAction(Icons.Rounded.AutoAwesome, "选择模型", "当前：${shortModelName(vm.settings.model)} · ${reasoningLabel(vm.settings.reasoning)}") { onDismiss(); vm.requestModelPicker() }
        QuickAction(Icons.Rounded.Tune, "管理模型接入", "API Key、接口地址与渠道") { onDismiss(); vm.go(AppPage.MODELS) }
        QuickAction(Icons.Rounded.Extension, "插件市场", "安装和管理 ZCode 插件") { onDismiss(); vm.go(AppPage.PLUGINS) }
        QuickAction(Icons.Rounded.PhoneAndroid, "手机操控与助手", "无障碍、默认助手、截图") { onDismiss(); vm.go(AppPage.PHONE) }
        QuickAction(Icons.Rounded.FolderOpen, "工作区文件", "浏览和编辑本地文件") { onDismiss(); vm.go(AppPage.FILES) }
        QuickAction(Icons.Rounded.Code, "终端", "运行命令") { onDismiss(); vm.go(AppPage.TERMINAL) }
        QuickAction(Icons.Rounded.Settings, "全部设置", "对话、外观、诊断") { onDismiss(); vm.go(AppPage.SETTINGS) }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("手机操控工具", fontSize = 13.sp, color = p.text)
                Text("让模型调用无障碍读屏和点击", fontSize = 10.sp, color = p.muted)
            }
            Switch(checked = vm.settings.phoneControl, onCheckedChange = { vm.setPhoneControl(it) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("新对话", fontSize = 13.sp, color = p.text)
                Text("保留当前设置，清空上下文", fontSize = 10.sp, color = p.muted)
            }
            TextButton(onClick = { onDismiss(); vm.resetToChat(); vm.newChat() }) { Text("开始", fontSize = 12.sp) }
        }
    }
}

private fun shareConversationMarkdown(context: Context, vm: MainViewModel) {
    if (vm.messages.isEmpty()) {
        Toast.makeText(context, "当前对话还没有消息", Toast.LENGTH_SHORT).show()
        return
    }
    val title = vm.history.firstOrNull { it.isActive }?.title?.ifBlank { "Z Agent 对话" } ?: "Z Agent 对话"
    val sb = StringBuilder()
    sb.append("# ").append(title).append("\n\n")
    sb.append("- 模型：").append(vm.settings.active.name).append(" · ").append(vm.settings.model).append("\n")
    sb.append("- 版本：Z Agent 0.9.25\n")
    for (m in vm.messages) {
        if (m.role == "system") continue
        val label = if (m.role == "user") "用户" else "Z Agent"
        if (m.text.isNotBlank()) {
            sb.append("\n## ").append(label).append("\n\n").append(m.text).append("\n")
        }
        if (m.files.isNotEmpty()) {
            sb.append("\n附件：\n")
            m.files.forEach { sb.append("- ").append(it.name).append("（").append(formatChatFileSize(it.size)).append("）\n") }
        }
    }
    runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "z-agent-chat-${System.currentTimeMillis()}.md")
        file.writeText(sb.toString(), Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/markdown"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享对话"))
    }.onFailure {
        // Fallback to plain text if sharing a file is not available.
        sharePlainText(context, sb.toString())
    }
}

@Composable
private fun QuickAction(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val p = LocalZPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(p.surfaceHigh), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, color = p.text)
            Text(subtitle, fontSize = 10.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingsPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    PageScaffold("设置", vm) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            val settingsHeaderShape = RoundedCornerShape(20.dp)
            Surface(shape = settingsHeaderShape, color = Color.Transparent, modifier = Modifier.fillMaxWidth().liquidGlass(p, settingsHeaderShape, 8.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_terminal_logo),
                        contentDescription = "Z Agent 图标",
                        modifier = Modifier.size(52.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Z Agent", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.text)
                        Text("版本 0.9.25 · 本地 Z Code 引擎", fontSize = 11.sp, color = p.muted)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(if (vm.engineReady) p.good else p.warn))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                vm.engineStatus, fontSize = 11.sp, color = p.muted, maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            if (!vm.engineReady && !vm.starting) {
                                TextButton(
                                    onClick = { vm.startEngine() },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                ) { Text("启动引擎", fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            SectionCard("模型与对话") {
                SettingsRow(Icons.Rounded.AutoAwesome, "选择模型", "${shortModelName(vm.settings.model)} · ${reasoningLabel(vm.settings.reasoning)}") { vm.requestModelPicker() }
                HorizontalDivider(color = p.border)
                SettingsRow(Icons.Rounded.Tune, "模型接入", "API Key、接口地址与渠道") { vm.go(AppPage.MODELS) }
                HorizontalDivider(color = p.border)
                SettingsRow(Icons.Rounded.Bolt, "对话", "思考过程、字号、运行模式") { vm.go(AppPage.CHAT_SETTINGS) }
                HorizontalDivider(color = p.border)
                SettingsRow(
                    Icons.Rounded.BarChart, "Token 用量",
                    "本机累计 ${formatCompactTokens(vm.history.sumOf { it.totalTokens })} tokens",
                ) { vm.go(AppPage.USAGE) }
            }
            SectionCard("手机与扩展") {
                SettingsRow(Icons.Rounded.PhoneAndroid, "手机操控与助手", if (vm.settings.phoneControl) "默认助手、无障碍、截图" else "手机操控工具已关闭") { vm.go(AppPage.PHONE) }
                HorizontalDivider(color = p.border)
                SettingsRow(Icons.Rounded.Bolt, "后台保活", if (vm.settings.keepAlive) "已开启 · 前台服务与通知" else "已关闭") { vm.go(AppPage.BACKGROUND) }
                HorizontalDivider(color = p.border)
                SettingsRow(Icons.Rounded.Extension, "插件市场", "已安装 ${vm.installedPlugins.size} 个插件") { vm.go(AppPage.PLUGINS) }
            }
            SectionCard("工作区") {
                SettingsRow(Icons.Rounded.FolderOpen, "工作区文件", "/workspace · 浏览和编辑") { vm.go(AppPage.FILES) }
                HorizontalDivider(color = p.border)
                SettingsRow(Icons.Rounded.Code, "终端", "bash、node、rg、git 随包提供") { vm.go(AppPage.TERMINAL) }
            }
            SectionCard("外观与系统") {
                SettingsRow(Icons.Rounded.Palette, "外观", if (vm.settings.themeMode == "light") "浅色主题" else "深色主题") { vm.go(AppPage.APPEARANCE) }
                HorizontalDivider(color = p.border)
                SettingsRow(Icons.Rounded.Info, "关于与诊断", "版本、引擎日志、第三方说明") { vm.go(AppPage.ABOUT) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val p = LocalZPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(p.surfaceHigh), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = p.text)
            Text(subtitle, fontSize = 11.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ModelsPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    PageScaffold(
        "模型接入", vm,
        actions = {
            IconButton(onClick = { vm.addCustomProvider() }) {
                Icon(Icons.Rounded.Add, contentDescription = "添加自定义提供商", tint = p.text)
            }
        },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            Surface(shape = RoundedCornerShape(20.dp), color = p.accent.copy(alpha = 0.12f), border = BorderStroke(1.dp, p.accent.copy(alpha = 0.35f))) {
                Column(Modifier.padding(16.dp)) {
                    Text("当前使用", fontSize = 11.sp, color = p.muted)
                    Text("${vm.settings.active.name} · ${vm.settings.model}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.text)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "这里是模型接入：配置 API Key、接口地址和渠道。模型选择可以在聊天页顶部的模型胶囊、左侧“选择模型”或下面的按钮打开。",
                        fontSize = 11.sp, color = p.muted,
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { vm.requestModelPicker() }, contentPadding = PaddingValues(0.dp)) {
                        Text("打开模型选择 →", fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("全部提供商", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
            vm.settings.profiles.forEach { profile ->
                ProviderCard(vm, profile)
                Spacer(Modifier.height(8.dp))
            }
            OutlinedButton(
                onClick = { vm.addCustomProvider() },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = p.text, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("添加自定义提供商", color = p.text, fontSize = 13.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "DeepSeek 走官方 Anthropic 兼容端点；智谱、Z.ai、通义等预设使用 OpenAI 兼容端点。支持从接口拉取模型列表。",
                fontSize = 10.sp, color = p.muted,
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ProviderCard(vm: MainViewModel, profile: ProviderProfile) {
    val p = LocalZPalette.current
    val active = profile.id == vm.settings.activeId
    val configured = profile.apiKey.isNotBlank()
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().liquidGlass(p, shape, 6.dp, tint = if (active) p.accent else null)
            .clickable { vm.openProviderEdit(profile.id) },
    ) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(if (active) p.accent else p.surfaceHigh),
                contentAlignment = Alignment.Center,
            ) { Text(profile.name.take(1), color = if (active) p.onAccent else p.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(profile.name, fontSize = 14.sp, color = p.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(6.dp))
                    if (active) StatusPill("使用中", p.accent) else if (!configured) StatusPill("未配置", p.warn) else if (profile.id !in SettingsStore.defaults().map { it.id }) StatusPill("自定义", p.muted)
                }
                Text(
                    "${apiTypeLabel(profile.apiType)} · ${profile.model.ifBlank { "未设置模型" }}",
                    fontSize = 11.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
                )
                Text(
                    profile.baseUrl.ifBlank { "还没有填写接口地址" },
                    fontSize = 10.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (!active && configured) {
                TextButton(onClick = { vm.selectModel(profile.id, profile.model) }) { Text("使用", fontSize = 12.sp) }
            } else {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ProviderEditPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    val id = vm.editingProviderId
    val original = vm.settings.profiles.firstOrNull { it.id == id }
    if (original == null) {
        PageScaffold("模型渠道", vm) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { Text("没有找到这个提供商", color = p.muted) }
        }
        return
    }
    var draft by remember(id) { mutableStateOf(original) }
    var showKey by remember { mutableStateOf(false) }
    var contextText by remember(draft.id) { mutableStateOf(draft.contextWindow.toString()) }
    var outputText by remember(draft.id) { mutableStateOf(draft.maxOutputTokens.toString()) }
    val isDefault = remember(draft.id) { SettingsStore.defaults().any { it.id == draft.id } }
    fun edit(transform: (ProviderProfile) -> ProviderProfile) { draft = transform(draft) }
    PageScaffold(draft.name.ifBlank { "编辑提供商" }, vm) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            SectionCard("基本信息") {
                OutlinedTextField(
                    value = draft.name, onValueChange = { v -> edit { it.copy(name = v) } },
                    label = { Text("显示名称") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
                OutlinedTextField(
                    value = draft.baseUrl, onValueChange = { v -> edit { it.copy(baseUrl = v) } },
                    label = { Text("接口地址（Base URL）") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    textStyle = TextStyle(fontSize = 13.sp),
                )
                OutlinedTextField(
                    value = draft.apiKey, onValueChange = { v -> edit { it.copy(apiKey = v) } },
                    label = { Text("API Key") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "隐藏" else "显示", fontSize = 11.sp) } },
                    textStyle = TextStyle(fontSize = 13.sp),
                )
                Text("密钥只保存在 App 私有目录，并写入本机引擎的 provider 配置。", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 4.dp))
            }
            SectionCard("接口协议") {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("openai-chat-completions", "openai-responses", "anthropic-messages").forEach { t ->
                        ChoicePill(apiTypeLabel(t), draft.apiType == t) { edit { it.copy(apiType = t) } }
                    }
                }
            }
            SectionCard("模型") {
                OutlinedTextField(
                    value = draft.model, onValueChange = { v -> edit { it.copy(model = v) } },
                    label = { Text("模型 ID") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    textStyle = TextStyle(fontSize = 13.sp),
                )
                if (draft.models.isNotEmpty()) {
                    Text("预设模型（点一下填入）", fontSize = 11.sp, color = p.muted)
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        draft.models.forEach { m -> ChoicePill(m, draft.model == m) { edit { it.copy(model = m) } } }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { vm.testProvider(draft) },
                        enabled = !vm.testingProvider && draft.baseUrl.isNotBlank() && draft.apiKey.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text(if (vm.testingProvider) "测试中…" else "测试连接 / 拉取模型", fontSize = 12.sp) }
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = { vm.scanLocalAi() }, enabled = !vm.scanningLocal) {
                        Text(if (vm.scanningLocal) "扫描中…" else "扫描本机 AI", fontSize = 12.sp)
                    }
                }
                if (vm.testResult.isNotBlank()) {
                    Text(vm.testResult, fontSize = 10.sp, color = p.muted, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 4.dp))
                }
                if (vm.localEndpoints.isNotEmpty()) {
                    Text("本机 AI 服务（点一下填入）", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        vm.localEndpoints.forEach { ep ->
                            ChoicePill(ep.baseUrl, draft.baseUrl == ep.baseUrl) {
                                edit { it.copy(baseUrl = ep.baseUrl, apiType = "openai-chat-completions", model = ep.models.first(), models = ep.models) }
                            }
                        }
                    }
                }
                if (vm.testModels.isNotEmpty()) {
                    Text("接口返回的模型（点一下填入）", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        vm.testModels.forEach { m ->
                            ChoicePill(m, draft.model == m) { edit { it.copy(model = m, models = (it.models + m).distinct()) } }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            SectionCard("上下文与输出") {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = contextText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(8)
                            contextText = clean
                            clean.toIntOrNull()?.let { n ->
                                edit { it.copy(contextWindow = n.coerceIn(1024, 10_000_000)) }
                            }
                        },
                        label = { Text("上下文大小（token）", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = outputText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(8)
                            outputText = clean
                            clean.toIntOrNull()?.let { n ->
                                edit { it.copy(maxOutputTokens = n.coerceIn(256, 4_000_000)) }
                            }
                        },
                        label = { Text("最大输出（token）", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("常用上下文", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(32768 to "32K", 128000 to "128K", 200000 to "200K", 1000000 to "1M").forEach { (n, label) ->
                        ChoicePill(label, draft.contextWindow == n) {
                            contextText = n.toString()
                            edit { it.copy(contextWindow = n) }
                        }
                    }
                }
                Text("常用输出上限", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 2.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(8192 to "8K", 16384 to "16K", 64000 to "64K", 128000 to "128K", 200000 to "200K", 384000 to "384K").forEach { (n, label) ->
                        ChoicePill(label, draft.maxOutputTokens == n) {
                            outputText = n.toString()
                            edit { it.copy(maxOutputTokens = n) }
                        }
                    }
                }
                Text("按模型真实能力填写。上下文过大会导致请求被拒绝；输出上限不能超过模型支持的最大值。保存并使用后重启会话生效。", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 6.dp))
            }
            SectionCard("输入支持") {
                Text(
                    "按所选模型的实际能力开启；引擎会据此决定能否读取这些类型的内容。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 6.dp),
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChoicePill("文本", draft.supportsText) { edit { it.copy(supportsText = !it.supportsText) } }
                    ChoicePill("图片", draft.supportsImage) { edit { it.copy(supportsImage = !it.supportsImage) } }
                    ChoicePill("视频", draft.supportsVideo) { edit { it.copy(supportsVideo = !it.supportsVideo) } }
                    ChoicePill("PDF", draft.supportsPdf) { edit { it.copy(supportsPdf = !it.supportsPdf) } }
                }
            }
            SectionCard("思考档位") {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    draft.reasoningOptions.forEach { r ->
                        ChoicePill(reasoningLabel(r), draft.reasoning == r) { edit { it.copy(reasoning = r) } }
                    }
                }
            }
            SectionCard("运行模式") {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("yolo", "build", "edit", "plan").forEach { m ->
                        ChoicePill(modeLabel(m), draft.mode == m) { edit { it.copy(mode = m) } }
                    }
                }
                Text("自动执行：引擎直接调用工具；构建 / 编辑 / 计划：更保守。", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 6.dp))
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { vm.saveProvider(draft, activate = true) },
                    enabled = draft.apiKey.isNotBlank() && draft.baseUrl.isNotBlank() && draft.model.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                    modifier = Modifier.weight(1f),
                ) { Text("保存并使用") }
                OutlinedButton(
                    onClick = { vm.saveProvider(draft, activate = false); vm.back() },
                    enabled = draft.name.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, p.border),
                    modifier = Modifier.weight(1f),
                ) { Text("仅保存", color = p.text) }
            }
            if (!isDefault) {
                TextButton(onClick = { vm.deleteProvider(draft.id) }, modifier = Modifier.padding(top = 2.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = p.err, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("删除这个提供商", color = p.err, fontSize = 12.sp)
                }
            }
            Text(
                "“保存并使用”会切换当前提供商并重启引擎，当前会话上下文会清空。",
                fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 20.dp),
            )
        }
    }
}

@Composable
private fun ChatSettingsPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    PageScaffold("对话", vm) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            SectionCard("显示") {
                ToggleRow("显示思考过程", "在回复上方折叠显示模型的思考内容", vm.settings.showReasoning) { vm.setChatPrefs(showReasoning = it) }
                HorizontalDivider(color = p.border)
                Text("正文字号", fontSize = 14.sp, color = p.text, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    listOf(0.9f to "小", 1.0f to "标准", 1.15f to "大").forEach { (v, label) ->
                        ChoicePill(label, vm.settings.fontScale == v) { vm.setChatPrefs(fontScale = v) }
                    }
                }
            }
            SectionCard("运行模式") {
                Text("当前会话的模式，点击立即生效。", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("yolo", "build", "edit", "plan").forEach { m ->
                        ChoicePill(modeLabel(m), vm.settings.active.mode == m) { vm.setMode(m) }
                    }
                }
            }
            SectionCard("模型") {
                SettingsRow(Icons.Rounded.Tune, "模型接入", "${vm.settings.active.name} · ${vm.settings.model}") { vm.go(AppPage.MODELS) }
                Text("模型选择在聊天页顶部的模型胶囊或左侧“选择模型”里；API Key、接口地址和渠道在“模型接入”里。", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 6.dp))
            }
            Text("语音输入由系统识别服务完成；普通麦克风按钮会把识别结果填入输入框。", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun AppearancePage(vm: MainViewModel) {
    val p = LocalZPalette.current
    PageScaffold("外观", vm) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            SectionCard("主题") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    ChoicePill("深色", vm.settings.themeMode == "dark") { vm.setAppearance(themeMode = "dark") }
                    ChoicePill("浅色", vm.settings.themeMode == "light") { vm.setAppearance(themeMode = "light") }
                }
            }
            SectionCard("强调色") {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    linkedMapOf("blue" to "蓝", "violet" to "紫", "green" to "绿", "orange" to "橙", "pink" to "粉").forEach { (id, label) ->
                        val color = accentColor(id)
                        val selected = vm.settings.accent == id
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(42.dp).clip(CircleShape).background(color)
                                    .border(if (selected) 3.dp else 1.dp, if (selected) p.text else p.border, CircleShape)
                                    .clickable { vm.setAppearance(accent = id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(label, fontSize = 11.sp, color = if (selected) p.text else p.muted)
                        }
                    }
                }
            }
            SectionCard("预览") {
                Column(Modifier.padding(vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp), color = p.accent) {
                            Text("帮我看看这个项目", color = p.onAccent, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(24.dp).clip(CircleShape).background(p.surfaceHigh), contentAlignment = Alignment.Center) {
                            Text("Z", fontSize = 10.sp, color = p.accent, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("好的，我先读取工作区里的文件，再告诉你结构。", fontSize = 13.sp, color = p.text)
                    }
                }
            }
            Text("所有界面颜色都在本机生效，不会上传任何主题选择。", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun PhonePage(vm: MainViewModel) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val roleManager = remember { context.getSystemService(RoleManager::class.java) }
    val roleAvailable = remember { roleManager?.isRoleAvailable(RoleManager.ROLE_ASSISTANT) == true }
    var assistantRole by remember { mutableStateOf(roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true) }
    var adbPairCode by remember { mutableStateOf("") }
    var adbPairPort by remember { mutableStateOf("") }
    var adbConnectPort by remember { mutableStateOf("") }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        assistantRole = roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true
    }
    fun openAssistantSettings() {
        runCatching { context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshPhoneState()
                vm.refreshAdbShellState()
                assistantRole = roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        vm.refreshPhoneState()
        vm.refreshAdbShellState()
        assistantRole = roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true
    }
    PageScaffold("手机操控与助手", vm) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            SectionCard("手机访问权限") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("访问手机文件", fontSize = 14.sp, color = p.text)
                        Text(
                            if (vm.settings.phoneFiles && vm.isAllFilesAccessGranted()) "已开启：AI 可以在 /sdcard 读取和写入文件"
                            else if (vm.settings.phoneFiles) "已在 App 中开启，但系统“所有文件访问权限”还没授予"
                            else "未开启（AI 只能访问 App 工作区）",
                            fontSize = 11.sp, color = if (vm.settings.phoneFiles && vm.isAllFilesAccessGranted()) p.good else p.warn,
                        )
                    }
                    OutlinedButton(
                        onClick = { vm.setPhoneFiles(!vm.settings.phoneFiles) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.border),
                    ) { Text(if (vm.settings.phoneFiles) "关闭" else "开启", fontSize = 12.sp, color = p.text) }
                }
                if (vm.settings.phoneFiles) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, android.net.Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }) { Text(if (vm.isAllFilesAccessGranted()) "查看所有文件权限" else "授予所有文件访问权限", fontSize = 11.sp) }
                        TextButton(onClick = { vm.restartEngine() }) { Text("重启引擎生效", fontSize = 11.sp) }
                    }
                }
                Text(
                    "开启后引擎里会多出 /sdcard 路径，AI 可以用文件工具和 Bash 直接读写下载、相册、文档等共享存储；关闭或未授权时只能访问 App 私有工作区。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )
            }
            SectionCard("操控限制") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("手机操控限制", fontSize = 14.sp, color = p.text)
                        Text(
                            "确认方式：${PhonePolicy.modeLabel(vm.settings.confirmMode)} · 不碰 ${vm.settings.denyPackages.size} 个 · 每步确认 ${vm.settings.confirmPackages.size} 个",
                            fontSize = 11.sp, color = p.muted,
                        )
                    }
                    OutlinedButton(
                        onClick = { vm.go(AppPage.PHONE_POLICY) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.border),
                    ) { Text("设置", fontSize = 12.sp, color = p.text) }
                }
                Text(
                    "支付、银行、券商类 App 默认“不碰”，微信默认“每一步都确认”；系统设置、支付密码、验证码默认交还给你。可以设置确认方式、应用名单和解除限制。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )
            }
            SectionCard("默认助手 · 替换 Bixby / 小爱同学") {
                Text(
                    "把 Z Agent 设为系统默认数字助理后，三星长按侧键、其他机型长按电源键或语音唤起助手时，会弹出“圈选问”聊天浮层：冻结当前屏幕、可圈画并直接问当前模型。",
                    fontSize = 12.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (assistantRole) p.good else p.warn))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            assistantRole -> "当前默认助手：Z Agent"
                            roleAvailable -> "当前默认助手：不是 Z Agent"
                            else -> "系统没有向第三方应用开放默认助手角色"
                        },
                        fontSize = 13.sp, color = p.text, modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (roleManager != null && roleAvailable) {
                                runCatching { roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT)) }
                                    .onFailure { openAssistantSettings() }
                            } else {
                                openAssistantSettings()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                    ) { Text(if (assistantRole) "已是默认助手" else "设为默认助手", fontSize = 12.sp) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { openAssistantSettings() }) { Text("打开系统助手设置", fontSize = 12.sp) }
                    TextButton(onClick = {
                        context.startActivity(Intent(context, AssistantActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }) { Text("试一下圈选问", fontSize = 12.sp) }
                }
                Text(
                    "三星 One UI 路径：设置 → 高级功能 → 侧键 → 长按 → 选“数字助理”或“Z Agent 圈选问”。如果之前绑定过 Z Agent 主图标，需要重新选一次圈选问，否则长按仍会打开主界面。\n" +
                    "列表里只有 Bixby 时，先在 设置 → 应用 → 选择默认应用 → 数字助理应用 选 Z Agent，再回来把侧键长按改为唤醒数字助理。仍被系统锁定时，可用“圈选问 Z Agent”磁贴或“圈选问屏幕”快捷方式。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )
            }
            SectionCard("无障碍操控") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Z Agent 无障碍服务", fontSize = 14.sp, color = p.text)
                        Text(if (vm.accessibilityEnabled) "已开启，模型可以读屏和操作" else "未开启", fontSize = 11.sp, color = if (vm.accessibilityEnabled) p.good else p.warn)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.border),
                    ) { Text("打开无障碍设置", fontSize = 12.sp, color = p.text) }
                }
                Text(
                    "开启路径：系统设置 → 无障碍 → 已下载的应用 → Z Agent → 开启。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                )
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }) { Text("应用信息（开启时可允许受限设置）", fontSize = 11.sp) }
                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = p.border)
                ToggleRow(
                    "向模型提供手机操控工具",
                    "模型会通过 MCP 工具读取屏幕、点击、滑动、输入文字、打开应用和截图",
                    vm.settings.phoneControl,
                ) { vm.setPhoneControl(it) }
                if (vm.phoneNotice.isNotBlank()) {
                    Text(vm.phoneNotice, fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 4.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Button(
                        onClick = { vm.testPhoneControl() },
                        enabled = !vm.phoneBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                    ) { Text(if (vm.phoneBusy) "读取中…" else "读取当前屏幕", fontSize = 12.sp) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { vm.restartEngine() },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.border),
                    ) { Text("重启引擎", fontSize = 12.sp, color = p.text) }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { vm.refreshPhoneState() }) { Text("刷新状态", fontSize = 11.sp) }
                }
                if (vm.phoneDump.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(14.dp), color = p.surfaceHigh) {
                        Text(
                            vm.phoneDump, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = p.muted,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                Text(
                    "工具：phone_screen · phone_tap · phone_swipe · phone_input_text · phone_tap_text · phone_press_key · phone_open_app · phone_list_apps · phone_current_app · phone_screenshot · phone_android_shell · phone_file",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
                Text(
                    "另有 agent_send_file：AI 可以把工作区文件发到对话里；这个工具不依赖手机操控开关。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 4.dp),
                )
                Text(
                    "AI 调用手机工具时，屏幕顶部会出现“Z Agent 正在操控手机”的悬浮条；点“停止操控”只停止本轮的手机工具，AI 仍会继续思考并用文字回复。要停止整轮回复，点输入框里的红色停止键。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            SectionCard("ADB 访问（Android Shell）") {
                Text(
                    "连接后模型可以用 phone_android_shell 在本机执行 Android sh 命令，不是 Ubuntu bash；需要先开启上面的「向模型提供手机操控工具」。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    if (vm.adbShellReady) "当前通道：${vm.adbShellBackend}" else "当前通道：未连接",
                    fontSize = 12.sp, color = if (vm.adbShellReady) p.good else p.muted,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    vm.adbShellStatus,
                    fontSize = 10.sp, color = if (vm.adbShellReady) p.muted else p.muted,
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                )
                HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                Text("Shizuku", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                Text(
                    "先安装并启动 Shizuku；点“连接 Shizuku”时会请求授权，然后在 shell/root 身份下运行手机命令。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 2.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)) {
                    Button(
                        onClick = { vm.connectShizukuShell() },
                        enabled = !vm.adbShellBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                    ) { Text(if (vm.adbShellBusy) "处理中…" else "连接 Shizuku", fontSize = 12.sp) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { vm.disconnectAdbShell() },
                        enabled = !vm.adbShellBusy && (vm.adbShellReady || vm.adbShellStatus != "ADB 未连接"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.border),
                    ) { Text("断开 ADB", fontSize = 12.sp, color = p.text) }
                }
                HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    "AI 调用 phone_android_shell 时同样需要开启无障碍服务，用于显示顶部操控提示和停止按钮。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 4.dp),
                )
                Text("直接 ADB（无线调试）", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                Text(
                    "打开系统开发者选项 → 无线调试，开启后点“使用配对码配对设备”。填六位配对码和弹窗里的配对端口，再填无线调试页面显示的本机连接端口；连接端口通常与配对端口不同。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 2.dp),
                )
                OutlinedTextField(
                    value = adbPairCode,
                    onValueChange = { adbPairCode = it.filter(Char::isDigit).take(6) },
                    label = { Text("配对码（6 位）", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = adbPairPort,
                        onValueChange = { adbPairPort = it.filter(Char::isDigit).take(5) },
                        label = { Text("配对端口", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = adbConnectPort,
                        onValueChange = { adbConnectPort = it.filter(Char::isDigit).take(5) },
                        label = { Text("连接端口", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)) {
                    Button(
                        onClick = { vm.pairAndConnectDirectAdb(adbPairCode, adbPairPort, adbConnectPort) },
                        enabled = !vm.adbShellBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                    ) { Text(if (vm.adbShellBusy) "处理中…" else "配对并连接", fontSize = 12.sp) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { vm.connectDirectAdb(adbConnectPort) },
                        enabled = !vm.adbShellBusy && adbConnectPort.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.border),
                    ) { Text("仅连接（已配对）", fontSize = 12.sp, color = p.text) }
                }
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    contentPadding = PaddingValues(0.dp),
                ) { Text("打开开发者选项", fontSize = 11.sp) }
                Text(
                    "连接只使用本机无线调试端口（127.0.0.1）；配对码不会保存。连接失败时请重新打开配对弹窗并确认两个端口。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Text(
                "隐私提示：无障碍读屏内容只在本机回环端口传给 Z Code 引擎，随模型请求发送给你配置的模型提供方。密码、支付和受保护的系统页面通常不可读。",
                fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
private fun PluginsPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    LaunchedEffect(Unit) { if (!vm.pluginsLoaded && !vm.pluginsLoading) vm.loadPlugins() }
    var pluginScope by remember { mutableStateOf("all") }
    fun matchesScope(plugin: PluginInfo): Boolean = when (pluginScope) {
        "official" -> plugin.publisherType == "official"
        "community" -> plugin.publisherType == "community"
        "personal" -> plugin.publisherType == "personal"
        else -> true
    }
    val installedIds = vm.installedPlugins.map { it.id }.toSet()
    val installed = vm.installedPlugins.filter(::matchesScope)
    val market = vm.marketplacePlugins.filter { it.id !in installedIds && matchesScope(it) }
    PageScaffold(
        "插件市场", vm,
        actions = {
            GlassIconButton(
                Icons.Rounded.Refresh, "刷新插件市场",
                onClick = { vm.loadPlugins(forceRefresh = true) }, enabled = !vm.pluginsLoading,
            )
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (vm.pluginNotice.isNotBlank()) {
                Surface(shape = RoundedCornerShape(14.dp), color = p.surfaceHigh, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                    Text(vm.pluginNotice, fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(10.dp), maxLines = 5, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!vm.pluginsLoaded && vm.pluginsLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = p.accent, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("正在读取插件目录…", fontSize = 12.sp, color = p.muted)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PluginScopeChip("全部", pluginScope == "all") { pluginScope = "all" }
                            PluginScopeChip("官方", pluginScope == "official") { pluginScope = "official" }
                            PluginScopeChip("社区", pluginScope == "community") { pluginScope = "community" }
                            PluginScopeChip("个人", pluginScope == "personal") { pluginScope = "personal" }
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(18.dp), color = p.accent.copy(alpha = 0.10f), border = BorderStroke(1.dp, p.accent.copy(alpha = 0.3f))) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("插件中心", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                                    Text(
                                        "已安装 ${vm.installedPlugins.size} 个 · 市场可用 ${vm.marketplacePlugins.size} 个。安装或开关插件后，重启引擎生效。",
                                        fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 3.dp),
                                    )
                                }
                                TextButton(onClick = { vm.restartEngine() }) { Text("重启引擎", fontSize = 12.sp) }
                            }
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(18.dp), color = p.surface, border = BorderStroke(1.dp, p.border)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("自己写插件", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                                Text(
                                    "让 AI 用 plugin-creator 技能在工作区 plugins/ 下写源码并生成 marketplace.json；完成后把这本地的市场导进来，再到“市场可安装”里安装。",
                                    fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 4.dp),
                                )
                                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Button(
                                        onClick = { vm.startPluginCreatorChat() },
                                        enabled = vm.engineReady && !vm.running && !vm.pluginDevBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                                    ) { Text("让 AI 写插件", fontSize = 12.sp) }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { vm.addWorkspacePluginMarket() },
                                        enabled = vm.engineReady && !vm.pluginDevBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, p.border),
                                    ) { Text(if (vm.pluginDevBusy) "处理中…" else "导入工作区市场", fontSize = 12.sp, color = p.text) }
                                }
                                Text(
                                    "源码会出现在工作区的 plugins/ 目录；导入后可在这里的管理列表里安装、启用或更新。",
                                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }
                    item { PluginSectionLabel("已安装") }
                    if (installed.isEmpty()) {
                        item { Text("没有已安装的匹配插件。", fontSize = 12.sp, color = p.muted, modifier = Modifier.padding(8.dp)) }
                    }
                    items(installed, key = { "i_${it.id}" }) { plugin -> PluginCard(vm, plugin, true) }
                    item { PluginSectionLabel("市场可安装") }
                    if (market.isEmpty()) {
                        item {
                            Text(
                                if (vm.pluginsLoading) "正在加载…" else when (pluginScope) {
                                    "community" -> "暂无社区插件，或社区目录还未刷新完成。"
                                    "personal" -> "还没有个人市场或本地插件。"
                                    else -> "市场里暂时没有更多可安装插件。"
                                },
                                fontSize = 12.sp, color = p.muted, modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                    items(market, key = { "m_${it.id}" }) { plugin -> PluginCard(vm, plugin, false) }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun PluginScopeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalZPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) p.accent else p.surface,
        border = BorderStroke(1.dp, if (selected) p.accent else p.border),
    ) {
        Text(
            label,
            color = if (selected) p.onAccent else p.text,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun PluginSectionLabel(text: String) {
    val p = LocalZPalette.current
    Text(text, fontSize = 11.sp, color = p.muted, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp))
}

@Composable
private fun PluginCard(vm: MainViewModel, plugin: PluginInfo, installed: Boolean) {
    val p = LocalZPalette.current
    Surface(shape = RoundedCornerShape(18.dp), color = p.surface, border = BorderStroke(1.dp, p.border), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(plugin.name, fontSize = 14.sp, color = p.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (installed) {
                    StatusPill(if (plugin.enabled) "已启用" else "已禁用", if (plugin.enabled) p.good else p.muted)
                } else StatusPill("未安装", p.muted)
                if (plugin.version.isNotBlank()) Text("  v${plugin.version}", fontSize = 10.sp, color = p.muted)
            }
            if (plugin.description.isNotBlank()) {
                Text(plugin.description, fontSize = 11.sp, color = p.muted, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                if (plugin.skills > 0) Text("技能 ${plugin.skills}  ", fontSize = 10.sp, color = p.muted)
                if (plugin.mcp > 0) Text("MCP ${plugin.mcp}  ", fontSize = 10.sp, color = p.muted)
                when (plugin.publisherType) {
                    "community" -> Text("社区  ", fontSize = 10.sp, color = p.accent)
                    "personal" -> Text("个人  ", fontSize = 10.sp, color = p.accent)
                }
                if (plugin.marketplace.isNotBlank()) Text(marketplaceLabel(plugin.marketplace), fontSize = 10.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.weight(1f))
                if (installed) {
                    TextButton(onClick = { vm.pluginAction(if (plugin.enabled) "disable" else "enable", plugin) }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(if (plugin.enabled) "禁用" else "启用", fontSize = 11.sp)
                    }
                    TextButton(onClick = { vm.pluginAction("update", plugin) }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("更新", fontSize = 11.sp) }
                    TextButton(onClick = { vm.pluginAction("uninstall", plugin) }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text("卸载", fontSize = 11.sp, color = p.err)
                    }
                } else {
                    Button(
                        onClick = { vm.pluginAction("install", plugin) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                    ) { Text("安装", fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
private fun FilesPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    var editingPath by remember { mutableStateOf<String?>(null) }
    var editingText by remember { mutableStateOf("") }
    var showNew by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    PageScaffold(
        "工作区文件", vm,
        actions = {
            GlassIconButton(Icons.Rounded.Refresh, "刷新", onClick = { vm.loadFiles() })
            GlassIconButton(Icons.Rounded.Add, "新建文件", onClick = { showNew = true })
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "/" + vm.currentDir.ifEmpty { "workspace" },
                    modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = { vm.parentDir() }, enabled = vm.currentDir.isNotEmpty()) { Text("上一级", fontSize = 12.sp) }
            }
            if (notice.isNotBlank()) Text(notice, color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 16.dp))
            HorizontalDivider(color = p.border)
            if (vm.files.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("这个目录是空的", color = p.muted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    items(vm.files, key = { it.path }) { item ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                if (item.isDir) {
                                    vm.enterDir(item.name)
                                    notice = ""
                                } else {
                                    vm.readWorkspaceFile(item.path)
                                        .onSuccess { editingPath = item.path; editingText = it; notice = "" }
                                        .onFailure { notice = it.message ?: "读取失败" }
                                }
                            }.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (item.isDir) Icons.Rounded.FolderOpen else Icons.Rounded.Code,
                                contentDescription = null, tint = if (item.isDir) p.accent else p.muted, modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(item.name, fontSize = 14.sp, color = p.text, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
    val path = editingPath
    if (path != null) {
        AlertDialog(
            onDismissRequest = { editingPath = null },
            title = { Text(path, fontSize = 13.sp, fontFamily = FontFamily.Monospace) },
            text = {
                OutlinedTextField(
                    value = editingText, onValueChange = { editingText = it },
                    modifier = Modifier.fillMaxWidth().height(300.dp),
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.writeWorkspaceFile(path, editingText)
                        .onSuccess { editingPath = null; notice = "已保存" }
                        .onFailure { notice = it.message ?: "保存失败" }
                }) { Text("保存") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        vm.deleteWorkspaceFile(path)
                            .onSuccess { editingPath = null }
                            .onFailure { notice = it.message ?: "删除失败" }
                    }) { Text("删除", color = p.err) }
                    TextButton(onClick = { editingPath = null }) { Text("关闭") }
                }
            },
        )
    }
    if (showNew) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNew = false },
            title = { Text("新建文件", fontSize = 16.sp) },
            text = {
                Column {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        label = { Text("文件名（可带子路径）") }, singleLine = true,
                    )
                    if (notice.isNotBlank()) Text(notice, color = p.err, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        vm.createWorkspaceFile(name)
                            .onSuccess { showNew = false; notice = "" }
                            .onFailure { notice = it.message ?: "创建失败" }
                    },
                ) { Text("创建") }
            },
            dismissButton = { TextButton(onClick = { showNew = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun TerminalPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    var cmd by remember { mutableStateOf("") }
    val scroll = rememberScrollState()
    LaunchedEffect(vm.terminalOutput.length) { scroll.scrollTo(scroll.maxValue) }
    PageScaffold(
        "终端", vm,
        actions = { TextButton(onClick = { vm.clearTerminal() }) { Text("清空", fontSize = 12.sp) } },
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp)).background(p.surface)
                    .verticalScroll(scroll).horizontalScroll(rememberScrollState()).padding(12.dp),
            ) {
                Text(
                    vm.terminalOutput.ifEmpty { "在下方输入命令。\nnode / bash / rg / git 已随 App 提供，工作区是 App 私有目录。" },
                    fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = p.text,
                )
            }
            Surface(shape = RoundedCornerShape(20.dp), color = p.surface, border = BorderStroke(1.dp, p.border), modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.Bottom) {
                    OutlinedTextField(
                        value = cmd, onValueChange = { cmd = it }, modifier = Modifier.weight(1f),
                        placeholder = { Text("ls -l", fontSize = 13.sp) }, maxLines = 4,
                        textStyle = TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { vm.runTerminal(cmd); cmd = "" },
                        enabled = !vm.terminalRunning && cmd.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                    ) { Text(if (vm.terminalRunning) "运行中" else "运行", fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
private fun UsagePage(vm: MainViewModel) {
    val p = LocalZPalette.current
    val chats = vm.history
    val total = chats.sumOf { it.totalTokens }
    val input = chats.sumOf { it.inputTokens }
    val output = chats.sumOf { it.outputTokens }
    val reasoning = chats.sumOf { it.reasoningTokens }
    val cacheRead = chats.sumOf { it.cacheReadTokens }
    val cacheWrite = chats.sumOf { it.cacheWriteTokens }
    PageScaffold("Token 用量", vm) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            val totalShape = RoundedCornerShape(22.dp)
            Surface(
                shape = totalShape, color = Color.Transparent,
                modifier = Modifier.fillMaxWidth().liquidGlass(p, totalShape, 8.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("本机累计", fontSize = 11.sp, color = p.muted)
                    Text("${formatCompactTokens(total)} tokens", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = p.text)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UsageMetric("输入", formatCompactTokens(input), Modifier.weight(1f))
                        UsageMetric("输出", formatCompactTokens(output), Modifier.weight(1f))
                        UsageMetric("推理", formatCompactTokens(reasoning), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "缓存读取 ${formatCompactTokens(cacheRead)} · 缓存写入 ${formatCompactTokens(cacheWrite)}",
                        fontSize = 10.sp, color = p.muted,
                    )
                    Text(
                        "共 ${chats.count { it.totalTokens > 0 }} 个对话有用量记录",
                        fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val current = chats.firstOrNull { it.isActive }
            SectionCard("当前会话") {
                if (current == null) {
                    Text("还没有活动对话", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(vertical = 10.dp))
                } else {
                    Text(
                        current.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UsageMetric("上下文占用", contextPercentText(current.contextTokens, vm.settings.active.contextWindow), Modifier.weight(1f))
                        UsageMetric("本次输入", formatCompactTokens(current.inputTokens), Modifier.weight(1f))
                        UsageMetric("本会话总量", formatCompactTokens(current.totalTokens), Modifier.weight(1f))
                    }
                    Text(
                        "上次请求输入 ${formatCompactTokens(current.contextTokens)} / ${formatTokens(vm.settings.active.contextWindow)} 上下文",
                        fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                    )
                }
            }
            SectionCard("按对话统计") {
                val used = chats.filter { it.totalTokens > 0 }.sortedByDescending { it.totalTokens }
                if (used.isEmpty()) {
                    Text("暂无 token 用量记录", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(vertical = 10.dp))
                } else {
                    used.forEachIndexed { index, item ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.title, fontSize = 13.sp, color = p.text,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${item.messageCount} 条消息 · 上下文 ${formatCompactTokens(item.contextTokens)}",
                                    fontSize = 10.sp, color = p.muted,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("${formatCompactTokens(item.totalTokens)} tokens", fontSize = 12.sp, color = p.accent)
                        }
                        if (index < used.lastIndex) HorizontalDivider(color = p.border)
                    }
                }
            }
            Text(
                "token 用量来自引擎返回的 usage；未返回 usage 的旧对话计为 0。上下文占比按上次请求的输入 token 估算。",
                fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(12.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun UsageMetric(label: String, value: String, modifier: Modifier = Modifier) {
    val p = LocalZPalette.current
    Column(modifier) {
        Text(label, fontSize = 10.sp, color = p.muted)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun contextPercentText(contextTokens: Long, contextWindow: Int): String =
    if (contextTokens > 0 && contextWindow > 0) {
        val percent = (contextTokens * 100.0 / contextWindow).coerceIn(0.0, 100.0)
        "${"%.1f".format(java.util.Locale.US, percent)}%"
    } else "—"

@Composable
private fun PhonePolicyPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    var addPackage by remember { mutableStateOf("") }
    var addRule by remember { mutableStateOf("deny") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showUnlockConfirm by remember { mutableStateOf<String?>(null) }
    var selectedAppLabel by remember { mutableStateOf("") }
    val allApps = remember { vm.launchableApps() }

    fun update(newSettings: AppSettings) { vm.savePhonePolicy(newSettings) }

    fun setRule(pkg: String, rule: String) {
        val s = vm.settings
        val deny = s.denyPackages.toMutableList()
        val confirm = s.confirmPackages.toMutableList()
        deny.remove(pkg); confirm.remove(pkg)
        when (rule) {
            "deny" -> deny.add(pkg)
            "confirm" -> confirm.add(pkg)
        }
        update(s.copy(denyPackages = deny, confirmPackages = confirm))
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加应用规则", fontSize = 16.sp) },
            text = {
                Column {
                    OutlinedTextField(
                        value = addPackage,
                        onValueChange = { addPackage = it.trim() },
                        label = { Text("包名（如 com.tencent.mm）", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("deny" to "不碰", "confirm" to "每一步都确认", "normal" to "照常").forEach { (key, label) ->
                            if (addRule == key) {
                                Button(onClick = { addRule = key }, shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent)) { Text(label, fontSize = 11.sp) }
                            } else {
                                OutlinedButton(onClick = { addRule = key }, shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, p.border)) { Text(label, fontSize = 11.sp, color = p.text) }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("常用应用：", fontSize = 11.sp, color = p.muted)
                    Column(Modifier.padding(top = 4.dp)) {
                        allApps.take(12).forEach { (pkg, label) ->
                            TextButton(onClick = { addPackage = pkg; selectedAppLabel = label }, contentPadding = PaddingValues(0.dp)) {
                                Text("$label · $pkg", fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (addPackage.isNotBlank()) {
                        setRule(addPackage, addRule)
                        addPackage = ""
                        showAddDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("取消") } },
        )
    }

    val unlockToShow = showUnlockConfirm
    if (unlockToShow != null) {
        val (title, desc, key) = when (unlockToShow) {
            "systemPages" -> Triple("解除限制：系统设置", "开启后 AI 可以操作系统设置页、权限页、安装器、安全中心和通知栏。AI 可能被网页、消息或文件中的内容误导，由此造成的损失由你自行承担。不建议长期开启。", "systemPages")
            "secretFields" -> Triple("解除限制：密码和验证码", "开启后 AI 可以在输入框里填写密码、验证码和支付密码。操作记录只显示 ••••。请在信任当前对话内容时再开启，用完请关闭。", "secretFields")
            else -> Triple("解除限制：Z Agent 自身", "开启后 AI 可以在 Z Agent 自己的界面里点按和输入，可能误改设置或删除对话。请在需要时临时开启，用完关闭。", "ownApp")
        }
        AlertDialog(
            onDismissRequest = { showUnlockConfirm = null },
            title = { Text(title, fontSize = 16.sp) },
            text = { Text(desc, fontSize = 12.sp, color = p.muted, lineHeight = 18.sp) },
            confirmButton = {
                TextButton(onClick = {
                    val s = vm.settings
                    val new = when (key) {
                        "systemPages" -> s.copy(unlockSystemPages = true)
                        "secretFields" -> s.copy(unlockSecretFields = true)
                        else -> s.copy(unlockOwnApp = true)
                    }
                    update(new)
                    showUnlockConfirm = null
                }) { Text("我了解风险，开启", color = p.err) }
            },
            dismissButton = { TextButton(onClick = { showUnlockConfirm = null }) { Text("取消") } },
        )
    }

    PageScaffold("手机操控限制", vm) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            SectionCard("确认方式") {
                Text(
                    "决定 AI 操作手机前是否先向你确认。系统设置、密码和验证码、Z Agent 自身和“不碰”应用始终受保护，除非在下方“解除限制”。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                )
                listOf(
                    "ask" to "每次都询问（推荐）",
                    "task" to "本任务免确认：本轮只问一次",
                    "always" to "始终免确认（不推荐）",
                ).forEach { (key, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                        RadioButton(
                            selected = vm.settings.confirmMode == key,
                            onClick = { update(vm.settings.copy(confirmMode = key)) },
                        )
                        Text(label, fontSize = 13.sp, color = p.text, modifier = Modifier.weight(1f))
                    }
                }
                Text(
                    "确认卡固定三档：允许一次 / 本轮允许 / 取消；30 秒不选按取消处理。Android Shell 命令每一条都要确认，始终免确认不适用。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )
            }
            SectionCard("应用名单") {
                Text(
                    "不碰：AI 不能读也不能操作这个应用；每一步都确认：读屏可以，但每个写操作都要问；照常：按确认方式处理。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                )
                val allPkgs = (vm.settings.denyPackages + vm.settings.confirmPackages).distinct()
                if (allPkgs.isEmpty()) {
                    Text("还没有应用规则。", fontSize = 12.sp, color = p.muted, modifier = Modifier.padding(vertical = 8.dp))
                } else {
                    allPkgs.forEach { pkg ->
                        val rule = PhonePolicy.ruleFor(vm.settings, pkg)
                        val label = PhonePolicy.labelFor(context, pkg)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(label, fontSize = 13.sp, color = p.text)
                                Text(pkg, fontSize = 10.sp, color = p.muted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("deny" to "不碰", "confirm" to "每步确认", "normal" to "照常").forEach { (key, lab) ->
                                    if (rule == key) {
                                        Button(onClick = { setRule(pkg, key) }, shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent)) { Text(lab, fontSize = 10.sp) }
                                    } else {
                                        OutlinedButton(onClick = { setRule(pkg, key) }, shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            border = BorderStroke(1.dp, p.border)) { Text(lab, fontSize = 10.sp, color = p.text) }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = p.border)
                    }
                }
                TextButton(onClick = { showAddDialog = true }) { Text("添加应用", fontSize = 12.sp) }
            }
            SectionCard("始终允许") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("始终允许这些应用", fontSize = 13.sp, color = p.text)
                        Text("开启后 AI 可不再询问就把内容发到名单里的应用和打开它们；系统设置、密码、支付框和不碰应用仍会拦。", fontSize = 10.sp, color = p.muted)
                    }
                    Switch(checked = vm.settings.alwaysAllowEnabled, onCheckedChange = { enabled ->
                        update(vm.settings.copy(alwaysAllowEnabled = enabled))
                    })
                }
                if (vm.settings.alwaysAllowEnabled) {
                    if (vm.settings.alwaysAllowPackages.isEmpty()) {
                        Text("还没有加入应用。", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 6.dp))
                    }
                    vm.settings.alwaysAllowPackages.forEach { pkg ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(PhonePolicy.labelFor(context, pkg), fontSize = 12.sp, color = p.text, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                update(vm.settings.copy(alwaysAllowPackages = vm.settings.alwaysAllowPackages - pkg))
                            }) { Text("移除", fontSize = 11.sp) }
                        }
                    }
                    TextButton(onClick = { showAddDialog = true }) { Text("从应用名单选择", fontSize = 11.sp) }
                }
                Text(
                    "开启后 AI 不再询问即可把内容发给名单内的应用，发出后无法撤回。",
                    fontSize = 10.sp, color = p.warn, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
            SectionCard("解除限制") {
                Text("三项默认关闭。开启后 AI 可以在无人确认时执行对应操作；请只在需要时临时开启，用完关闭。", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
                listOf(
                    "systemPages" to ("系统设置" to "允许操作系统设置、权限页、安装器、安全中心和通知栏"),
                    "secretFields" to ("密码和验证码" to "允许填写密码、验证码和支付密码"),
                    "ownApp" to ("Z Agent 自身" to "允许在 Z Agent 自己的界面点按和输入"),
                ).forEach { (key, value) ->
                    val current = when (key) {
                        "systemPages" -> vm.settings.unlockSystemPages
                        "secretFields" -> vm.settings.unlockSecretFields
                        else -> vm.settings.unlockOwnApp
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(value.first, fontSize = 13.sp, color = p.text)
                            Text(value.second, fontSize = 10.sp, color = p.muted)
                        }
                        Switch(checked = current, onCheckedChange = { on ->
                            if (on) showUnlockConfirm = key
                            else {
                                val s = vm.settings
                                update(when (key) {
                                    "systemPages" -> s.copy(unlockSystemPages = false)
                                    "secretFields" -> s.copy(unlockSecretFields = false)
                                    else -> s.copy(unlockOwnApp = false)
                                })
                            }
                        })
                    }
                }
                if (vm.settings.unlockSystemPages || vm.settings.unlockSecretFields || vm.settings.unlockOwnApp) {
                    Text("已解除部分限制", fontSize = 11.sp, color = p.err, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
                }
            }
            Text(
                "提示：银行、支付类 App 在“应用名单”里调整；Android Shell 每次执行都单独确认，不受始终允许和本任务免确认影响。",
                fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
private fun BackgroundPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationsEnabled by remember { mutableStateOf((context.getSystemService(android.app.NotificationManager::class.java))?.areNotificationsEnabled() == true) }
    var batteryIgnored by remember { mutableStateOf((context.getSystemService(android.os.PowerManager::class.java))?.isIgnoringBatteryOptimizations(context.packageName) == true) }
    var serviceRunning by remember { mutableStateOf(EngineKeepAliveService.running) }

    fun refreshStatus() {
        notificationsEnabled = (context.getSystemService(android.app.NotificationManager::class.java))?.areNotificationsEnabled() == true
        batteryIgnored = (context.getSystemService(android.os.PowerManager::class.java))?.isIgnoringBatteryOptimizations(context.packageName) == true
        serviceRunning = EngineKeepAliveService.running
    }

    fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    fun requestBatteryExemption() {
        val request = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            android.net.Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(request) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshStatus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) { refreshStatus() }

    PageScaffold("后台保活", vm) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            SectionCard("内置后台保活") {
                ToggleRow(
                    "后台保活",
                    "常驻前台服务，退出应用后仍可快速长按唤起圈选问",
                    vm.settings.keepAlive,
                ) { enabled ->
                    vm.setKeepAlive(enabled)
                    refreshStatus()
                }
                HorizontalDivider(color = p.border)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (serviceRunning) p.good else p.warn))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (serviceRunning) "保活服务运行中" else "保活服务未运行",
                        fontSize = 13.sp, color = p.text, modifier = Modifier.weight(1f),
                    )
                    if (vm.settings.keepAlive && !serviceRunning) {
                        TextButton(onClick = {
                            EngineKeepAliveService.start(context)
                            serviceRunning = true
                        }) { Text("立即启动", fontSize = 12.sp) }
                    }
                }
                Text(
                    "进程被系统杀掉时，圈选问的长按唤起会变慢或失效。常驻通知会降低后台上限，但不代表系统永远不会回收应用。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 6.dp),
                )
            }
            SectionCard("系统权限") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (notificationsEnabled) p.good else p.warn))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (notificationsEnabled) "通知已允许" else "通知被阻止，保活服务无法显示常驻通知",
                        fontSize = 13.sp, color = p.text, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { openNotificationSettings() }) {
                        Text(if (notificationsEnabled) "通知设置" else "允许通知", fontSize = 12.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (batteryIgnored) p.good else p.warn))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (batteryIgnored) "已忽略电池优化" else "电池优化未忽略，后台可能被限制",
                        fontSize = 13.sp, color = p.text, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { requestBatteryExemption() }) {
                        Text(if (batteryIgnored) "电池设置" else "允许后台", fontSize = 12.sp)
                    }
                }
                Text(
                    "如果允许通知的开关是灰色的：到「应用信息」右上角选择「允许受限设置」，再回来打开。只开启前台保活还不够，系统省电模式仍可能限制后台。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                )
            }
            SectionCard("保活做了什么") {
                Text(
                    "1. 常驻前台服务：降低系统回收应用的几率。\n" +
                    "2. 常驻通知：可随时点回 Z Agent，也方便知道保活是否运行。\n" +
                    "3. CPU 唤醒锁：只在模型正在回复时持有，回复结束立即释放。\n" +
                    "4. 开机恢复：如果系统允许，开机后自动恢复保活。",
                    fontSize = 11.sp, color = p.muted,
                    lineHeight = 18.sp, modifier = Modifier.padding(vertical = 10.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AboutPage(vm: MainViewModel) {
    val p = LocalZPalette.current
    var diagnostics by remember { mutableStateOf("") }
    PageScaffold("关于与诊断", vm) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            val aboutHeaderShape = RoundedCornerShape(20.dp)
            Surface(shape = aboutHeaderShape, color = Color.Transparent, modifier = Modifier.fillMaxWidth().liquidGlass(p, aboutHeaderShape, 8.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(R.drawable.ic_terminal_logo),
                        contentDescription = "Z Agent 图标",
                        modifier = Modifier.size(72.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Z Agent", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.text)
                    Text("版本 0.9.25 · Android 原生界面", fontSize = 11.sp, color = p.muted)
                }
            }
            val biliShape = RoundedCornerShape(22.dp)
            val biliContext = LocalContext.current
            Surface(
                onClick = {
                    runCatching {
                        biliContext.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://space.bilibili.com/1508653145")))
                    }
                },
                shape = biliShape, color = Color.Transparent,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .liquidGlass(p, biliShape, 8.dp, tint = Color(0xFFFB7299)),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.bili_avatar),
                        contentDescription = "T0Kyo_ 的 B站头像",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(CircleShape)
                            .border(2.dp, Color(0xFFFB7299), CircleShape),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("作者 · B站", fontSize = 10.sp, color = p.muted)
                        Text("T0Kyo_", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.text)
                        Text("点击打开我的 B站主页", fontSize = 11.sp, color = p.muted)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
            val qqShape = RoundedCornerShape(22.dp)
            Surface(
                onClick = {
                    val clipboard = biliContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Z Agent 用户QQ群", "1130524682"))
                    android.widget.Toast.makeText(biliContext, "已复制 QQ 群号：1130524682", android.widget.Toast.LENGTH_SHORT).show()
                },
                shape = qqShape, color = Color.Transparent,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .liquidGlass(p, qqShape, 8.dp, tint = Color(0xFF36C5F0)),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF36C5F0)),
                        contentAlignment = Alignment.Center,
                    ) { Text("QQ", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("用户 QQ 群", fontSize = 10.sp, color = p.muted)
                        Text("1130524682", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.text)
                        Text("点击复制群号", fontSize = 11.sp, color = p.muted)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
            SectionCard("软件更新") {
                Text("当前版本 ${BuildConfig.VERSION_NAME}", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 8.dp))
                if (vm.updateStatus.isNotBlank()) {
                    Text(
                        vm.updateStatus, fontSize = 11.sp,
                        color = if (vm.updateError.isNotBlank()) p.err else p.muted,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (vm.updateError.isNotBlank()) {
                    Text(vm.updateError, fontSize = 10.sp, color = p.err, modifier = Modifier.padding(top = 2.dp))
                }
                if (vm.updateAvailable) {
                    Spacer(Modifier.height(6.dp))
                    Text("最新版本 ${vm.latestVersion}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                    if (vm.latestNotes.isNotBlank()) {
                        Text(
                            vm.latestNotes.trim().take(600), fontSize = 10.sp, color = p.muted,
                            maxLines = 6, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (vm.updateDownloaded) {
                            Button(
                                onClick = { vm.installDownloadedUpdate() },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                            ) { Text("安装更新", fontSize = 12.sp) }
                        } else {
                            Button(
                                onClick = { vm.downloadUpdate() },
                                enabled = !vm.updateDownloading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                            ) { Text(if (vm.updateDownloading) "下载中 ${vm.updateProgress}%" else "下载更新", fontSize = 12.sp) }
                        }
                        Spacer(Modifier.width(8.dp))
                        if (vm.latestReleaseUrl.isNotBlank()) {
                            TextButton(onClick = {
                                runCatching {
                                    biliContext.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(vm.latestReleaseUrl)))
                                }
                            }) { Text("打开发布页", fontSize = 12.sp) }
                        }
                    }
                    if (vm.updateDownloading) {
                        LinearProgressIndicator(
                            progress = { (vm.updateProgress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            color = p.accent, trackColor = p.surfaceHigh,
                        )
                    }
                }
                Row(Modifier.padding(top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { vm.checkForUpdates() },
                        enabled = !vm.updateChecking && !vm.updateDownloading,
                    ) { Text(if (vm.updateChecking) "检查中…" else "检查更新", fontSize = 12.sp) }
                    if (vm.latestReleaseUrl.isNotBlank() && !vm.updateAvailable) {
                        TextButton(onClick = {
                            runCatching {
                                biliContext.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(vm.latestReleaseUrl)))
                            }
                        }) { Text("打开发布页", fontSize = 12.sp) }
                    }
                }
                Text(
                    "自动检测 GitHub 仓库 ${"tkyo4706-lgtm/Z-Agent"} 的最新 Release；发布新版本后，打开 App 或回到前台会提示。",
                    fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            SectionCard("引擎") {
                SettingsRow(Icons.Rounded.Bolt, "本地 Z Code 引擎", "CLI 0.18.4 · 在手机本地运行", onClick = { vm.restartEngine() })
                HorizontalDivider(color = p.border)
                Text("当前模型：${vm.settings.active.name} · ${vm.settings.model}", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(vertical = 8.dp))
                Text("状态：${vm.engineStatus}", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(bottom = 8.dp))
            }
            SectionCard("引擎日志") {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { diagnostics = vm.refreshDiagnostics() }) { Text("查看最近日志", fontSize = 12.sp) }
                    TextButton(onClick = { vm.restartEngine() }) { Text("重启引擎", fontSize = 12.sp) }
                }
                if (diagnostics.isNotBlank()) {
                    Text(
                        diagnostics.takeLast(2600), fontSize = 10.sp, color = p.muted,
                        fontFamily = FontFamily.Monospace, modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
            SectionCard("关于") {
                Text(
                    "Z Agent 的界面由本地 Android 客户端实现；推理、工具、子智能体、插件与 MCP 由官方 ZCode 引擎执行。引擎与第三方运行时的许可信息随安装包保留。交互布局参考了开源项目 dsh-go 的设计。",
                    fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(vertical = 10.dp),
                )
            }
            Text("模型请求只发送给你配置的模型提供方；API Key 保存在 App 私有目录。", fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(12.dp))
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun apiTypeLabel(value: String): String = when (value) {
    "openai-chat-completions" -> "OpenAI Chat"
    "openai-responses" -> "OpenAI Responses"
    "anthropic-messages" -> "Anthropic"
    else -> value
}

private fun reasoningLabel(value: String): String = when (value) {
    "disabled" -> "关闭"
    "enabled" -> "开启"
    "low" -> "低"
    "medium" -> "中"
    "high" -> "高"
    "xhigh" -> "超高"
    "max" -> "最大"
    else -> value
}

private fun shortModelName(raw: String): String {
    val name = if (raw.contains('/')) raw.substringAfterLast('/') else raw
    val stripped = name.replace(Regex("^(?i)deepseek[-_ ]?"), "")
    val words = stripped.split(Regex("[-_ ]+")).filter { it.isNotEmpty() }.joinToString(" ") { w ->
        if (w.length == 1) w.uppercase() else w.replaceFirstChar { it.uppercase() }
    }
    return words.ifEmpty { raw }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ConversationListBody(
    vm: MainViewModel,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalZPalette.current
    var pendingDelete by remember { mutableStateOf<ConversationSummary?>(null) }
    var menuFor by remember { mutableStateOf<ConversationSummary?>(null) }
    var renameFor by remember { mutableStateOf<ConversationSummary?>(null) }
    var renameText by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("全部") }
    val filters = listOf("全部", "置顶", "运行中", "归档")
    val visitedDays = remember(vm.history) {
        vm.history.map { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date(it.updatedAt)) }.distinct().size
    }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("来过 $visitedDays 天", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                Text(
                    "${vm.history.count { !it.archived }} 个对话 · ${vm.history.count { it.archived }} 个归档",
                    fontSize = 10.sp, color = p.muted,
                )
            }
        }
        ConversationSearchField(query) { query = it }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            filters.forEach { label ->
                ChoicePill(label, filter == label) { filter = label }
            }
        }
        val shown = vm.history.filter { item ->
            val filterOk = when (filter) {
                "置顶" -> item.pinned && !item.archived
                "运行中" -> item.isActive && vm.running
                "归档" -> item.archived
                else -> !item.archived || query.isNotBlank()
            }
            val queryOk = query.isBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.preview.contains(query, ignoreCase = true)
            filterOk && queryOk
        }
        if (vm.history.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 60.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = p.muted, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("还没有对话", fontSize = 14.sp, color = p.text, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    Text("发出第一条消息后才会建立对话", fontSize = 10.sp, color = p.muted)
                }
            }
        } else if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 60.dp), contentAlignment = Alignment.Center) {
                Text("没有符合条件的对话", fontSize = 12.sp, color = p.muted)
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                items(shown, key = { it.id }) { item ->
                    ConversationListRow(
                        item = item,
                        onClick = { onOpen(item.id) },
                        onLongClick = { menuFor = item },
                        onMore = { menuFor = item },
                    )
                }
            }
        }
    }

    val menu = menuFor
    if (menu != null) {
        ModalBottomSheet(
            onDismissRequest = { menuFor = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = p.surface.copy(alpha = if (p.isLight) 0.96f else 0.94f),
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    menu.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
                HistoryMenuAction(Icons.Rounded.PushPin, if (menu.pinned) "取消置顶" else "置顶") {
                    vm.setPinned(menu.id, !menu.pinned); menuFor = null
                }
                HistoryMenuAction(Icons.Rounded.Edit, "重命名") {
                    renameFor = menu
                    renameText = menu.title
                    menuFor = null
                }
                HistoryMenuAction(
                    if (menu.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    if (menu.archived) "恢复并保留" else "归档",
                ) { vm.setArchived(menu.id, !menu.archived); menuFor = null }
                HistoryMenuAction(Icons.Rounded.Delete, "永久删除", danger = true) {
                    pendingDelete = menu
                    menuFor = null
                }
            }
        }
    }

    val ren = renameFor
    if (ren != null) {
        AlertDialog(
            onDismissRequest = { renameFor = null },
            title = { Text("重命名对话", fontSize = 16.sp) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("标题", fontSize = 11.sp) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.renameConversation(ren.id, renameText)
                    renameFor = null
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { renameFor = null }) { Text("取消") } },
        )
    }

    val del = pendingDelete
    if (del != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("永久删除对话？", fontSize = 16.sp) },
            text = { Text("“${del.title}”将从本机删除，无法恢复。", fontSize = 13.sp, color = p.muted) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteConversation(del.id)
                    pendingDelete = null
                }) { Text("删除", color = p.err) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun ConversationSearchField(query: String, onQuery: (String) -> Unit) {
    val p = LocalZPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp), color = p.surface,
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = p.muted, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Box(Modifier.weight(1f)) {
                if (query.isBlank()) Text("搜索对话", fontSize = 12.sp, color = p.muted)
                BasicTextField(
                    value = query, onValueChange = onQuery, singleLine = true,
                    textStyle = TextStyle(fontSize = 12.sp, color = p.text),
                    cursorBrush = SolidColor(p.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Close, contentDescription = "清空搜索", tint = p.muted,
                    modifier = Modifier.size(16.dp).clickable { onQuery("") },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryPage(vm: MainViewModel) {
    PageScaffold(
        "对话列表",
        vm,
        actions = {
            GlassIconButton(
                Icons.Rounded.Add, "新对话",
                onClick = { vm.resetToChat(); vm.newChat() },
                enabled = vm.engineReady && !vm.starting && !vm.running,
            )
        },
    ) {
        ConversationListBody(
            vm = vm,
            onOpen = { vm.openConversation(it) },
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationListRow(
    item: ConversationSummary,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: () -> Unit,
) {
    val p = LocalZPalette.current
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().liquidGlass(p, shape, 6.dp, tint = if (item.isActive) p.accent else null)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.pinned) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = p.accent, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        item.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.isActive) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill("当前", p.accent)
                    }
                    if (item.archived) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill("已归档", p.muted)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(item.preview, fontSize = 11.sp, color = p.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(
                    "${formatListTime(item.updatedAt)} · ${item.messageCount} 条消息 · ${formatCompactTokens(item.totalTokens)} tokens",
                    fontSize = 10.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onMore) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "对话操作", tint = p.muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HistoryMenuAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val p = LocalZPalette.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (danger) p.err else p.text.copy(alpha = 0.75f), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, fontSize = 14.sp, color = if (danger) p.err else p.text)
    }
}

private fun formatListTime(ms: Long): String {
    val now = java.util.Calendar.getInstance()
    val then = java.util.Calendar.getInstance().apply { timeInMillis = ms }
    val sameYear = now.get(java.util.Calendar.YEAR) == then.get(java.util.Calendar.YEAR)
    val sameDay = sameYear && now.get(java.util.Calendar.DAY_OF_YEAR) == then.get(java.util.Calendar.DAY_OF_YEAR)
    return when {
        sameDay -> java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ms))
        sameYear -> java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ms))
        else -> java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date(ms))
    }
}

private fun formatCompactTokens(n: Long): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale.US, "%.2fM", n / 1_000_000.0)
    n >= 1000 -> String.format(java.util.Locale.US, "%.1fK", n / 1000.0)
    else -> n.toString()
}

private fun chatUsageText(summary: ConversationSummary, contextWindow: Int): String {
    val context = summary.contextTokens
    val ctx = if (context > 0 && contextWindow > 0) {
        val percent = (context * 100.0 / contextWindow).coerceIn(0.0, 100.0)
        "上下文 ${"%.1f".format(java.util.Locale.US, percent)}% · "
    } else "上下文 — · "
    return ctx + "已用 ${formatCompactTokens(summary.totalTokens)} tokens"
}

private fun formatTokens(n: Int): String = when {
    n >= 1_000_000 && n % 1_000_000 == 0 -> "${n / 1_000_000}M"
    n >= 1000 -> "${n / 1000}K"
    else -> n.toString()
}

private fun capabilitySummary(profile: ProviderProfile): String {
    val parts = ArrayList<String>()
    if (profile.supportsText) parts.add("文本")
    if (profile.supportsImage) parts.add("图片")
    if (profile.supportsVideo) parts.add("视频")
    if (profile.supportsPdf) parts.add("PDF")
    return if (parts.isEmpty()) "未设置输入类型" else parts.joinToString(" · ")
}

private fun modelTagline(profile: ProviderProfile, model: String): String {
    val lower = model.lowercase()
    return when {
        lower.contains("v4-pro") -> "更强的推理与编码"
        lower.contains("deepseek") && lower.contains("flash") -> "更快、更省"
        lower.contains("glm-5.4") -> "主力旗舰"
        lower.contains("flashx") || lower.contains("glm-5.3-flash") -> "快速轻量"
        lower.contains("glm-5.3") -> "稳定通用"
        lower.contains("glm-5v") -> "视觉与多模态"
        lower.contains("gpt-5.4-pro") -> "旗舰推理"
        lower.contains("gpt-5.4-mini") || lower.contains("nano") -> "轻量快速"
        lower.startsWith("gpt-5") -> "通用高级推理"
        lower.contains("sonnet") -> "均衡主力"
        lower.contains("opus") -> "旗舰能力"
        lower.contains("haiku") -> "快速轻量"
        lower.contains("kimi") && lower.contains("code") -> "代码专用"
        lower.contains("kimi") -> "长上下文"
        lower.contains("qwen") -> "通义千问"
        lower.contains("llama") || lower.contains("coder") -> "本地模型"
        else -> profile.name
    }
}

@Composable
private fun ChannelPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalZPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) p.accent.copy(alpha = 0.16f) else p.surfaceHigh,
        border = BorderStroke(1.dp, if (selected) p.accent.copy(alpha = 0.65f) else p.border),
    ) {
        Text(
            label,
            fontSize = 12.sp,
            color = if (selected) p.text else p.muted,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ModelCard(
    vm: MainViewModel,
    channel: ProviderProfile,
    model: String,
    selected: Boolean,
    onPick: () -> Unit,
) {
    val p = LocalZPalette.current
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onPick,
        shape = shape,
        color = Color.Transparent,
        modifier = Modifier.liquidGlass(p, shape, 5.dp, tint = if (selected) p.accent else null),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    shortModelName(model), fontSize = 14.sp, color = p.text,
                    fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    modelTagline(channel, model), fontSize = 10.sp, color = p.muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    capabilitySummary(channel), fontSize = 9.sp, color = p.accent.copy(alpha = 0.85f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "上下文 ${formatTokens(channel.contextWindow)} · 输出 ${formatTokens(channel.maxOutputTokens)}",
                    fontSize = 9.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(20.dp).clip(CircleShape)
                    .background(if (selected) p.accent else Color.Transparent)
                    .border(1.5.dp, if (selected) p.accent else p.muted.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Text("✓", color = p.onAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ModelPickerSheet(vm: MainViewModel, onDismiss: () -> Unit, onManage: () -> Unit) {
    val p = LocalZPalette.current
    val channels = vm.settings.profiles.filter {
        it.apiKey.isNotBlank() && (it.model.isNotBlank() || it.models.any { m -> m.isNotBlank() })
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp).padding(bottom = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("选择模型", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.text, modifier = Modifier.weight(1f))
            IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = p.muted) }
        }
        if (channels.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(p.surfaceHigh), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = p.accent, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text("还没有可用的模型", fontSize = 16.sp, color = p.text, fontWeight = FontWeight.SemiBold)
                Text("先在“模型接入”里填写 API Key 并保存，模型才会出现在这里。", fontSize = 12.sp, color = p.muted, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onManage,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                ) { Text("管理模型接入", fontSize = 13.sp) }
            }
            return@Column
        }
        var capabilityFilter by remember { mutableStateOf<String?>(null) }
        val filters = listOf(
            null to "全部", "text" to "文本", "image" to "图片", "video" to "视频", "pdf" to "PDF",
        )
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            filters.forEach { (key, label) ->
                ChoicePill(label, capabilityFilter == key) { capabilityFilter = key }
            }
        }
        val shownChannels = channels.filter { ch ->
            when (capabilityFilter) {
                null -> true
                "text" -> ch.supportsText
                "image" -> ch.supportsImage
                "video" -> ch.supportsVideo
                "pdf" -> ch.supportsPdf
                else -> true
            }
        }
        if (shownChannels.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            val filterLabel = filters.firstOrNull { it.first == capabilityFilter }?.second ?: ""
            Text(
                "没有声明支持「$filterLabel」的渠道。\n去“模型接入”里给对应模型开启输入支持。",
                fontSize = 12.sp, color = p.muted,
            )
            TextButton(onClick = onManage) { Text("管理模型接入", fontSize = 12.sp) }
            return@Column
        }
        var selectedChannelId by remember {
            mutableStateOf(vm.settings.activeId.takeIf { id -> shownChannels.any { it.id == id } } ?: shownChannels.first().id)
        }
        val channel = shownChannels.firstOrNull { it.id == selectedChannelId } ?: shownChannels.first()
        Spacer(Modifier.height(8.dp))
        if (shownChannels.size > 1) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shownChannels.forEach { ch ->
                    ChannelPill(ch.name, ch.id == channel.id) { selectedChannelId = ch.id }
                }
            }
        } else {
            Text(channel.name, fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(start = 4.dp))
        }
        Spacer(Modifier.height(12.dp))
        val models = (listOf(channel.model) + channel.models).filter { it.isNotBlank() }.distinct()
        if (models.isEmpty()) {
            Text("这个渠道还没有模型，去“模型接入”里添加。", fontSize = 12.sp, color = p.muted)
            TextButton(onClick = onManage) { Text("管理模型接入", fontSize = 12.sp) }
        } else {
            models.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { m ->
                        val selected = vm.settings.activeId == channel.id && vm.settings.model == m
                        Box(Modifier.weight(1f)) {
                            ModelCard(vm, channel, m, selected) {
                                if (!vm.running) {
                                    if (!selected) vm.selectModel(channel.id, m)
                                    onDismiss()
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        val active = vm.settings.active
        if (active.reasoningOptions.size >= 2) {
            Text("思考深度", fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 4.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                active.reasoningOptions.forEach { r ->
                    ChoicePill(reasoningLabel(r), active.reasoning == r) {
                        if (!vm.running) {
                            vm.selectReasoning(r)
                            onDismiss()
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onManage) { Text("管理模型接入 ›", fontSize = 12.sp) }
        }
        if (vm.running) {
            Text("当前正在执行任务，等这一轮结束再切换模型。", fontSize = 10.sp, color = p.warn, modifier = Modifier.fillMaxWidth())
        }
        Text(
            "点模型卡片立即切换，当前会话的上下文会保留。思考深度立即生效。",
            fontSize = 10.sp, color = p.muted, modifier = Modifier.padding(top = 4.dp),
        )
    }
}
