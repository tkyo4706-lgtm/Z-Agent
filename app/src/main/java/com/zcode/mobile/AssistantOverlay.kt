package com.zcode.mobile

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings as AndroidSettings
import android.service.quicksettings.TileService
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

data class OverlaySnapshot(val bitmap: Bitmap?, val screenText: String, val error: String?)
data class OverlayMessage(val role: String, val text: String, val isError: Boolean = false)
data class ApiTurn(val role: String, val text: String, val includeImage: Boolean = false)

/**
 * Bixby-Vision / Circle-to-Search style assistant: freezes the current screen, lets the user
 * circle/paint on it, and asks the configured vision model about the marked content.
 */
class AssistantActivity : ComponentActivity() {
    private var snapshot by mutableStateOf<OverlaySnapshot?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        lifecycleScope.launch {
            val snap = withContext(Dispatchers.IO) { captureUnderlyingScreen() }
            hideSystemBars()
            val settings = SettingsStore(applicationContext).load()
            snapshot = snap
            setContent {
                ZCodeTheme(settings.themeMode, settings.accent) {
                    OverlayAssistantScreen(snap, settings, onClose = { finish() })
                }
            }
        }
    }

    private suspend fun captureUnderlyingScreen(): OverlaySnapshot {
        var svc = ZcodeAccessibilityService.instance
        val deadline = SystemClock.uptimeMillis() + 2500
        while (svc == null && SystemClock.uptimeMillis() < deadline) {
            delay(100)
            svc = ZcodeAccessibilityService.instance
        }
        svc ?: return OverlaySnapshot(
            null, "",
            "还没有开启无障碍服务，无法读取屏幕内容。\n请先打开 Z Agent → 手机操控与助手 → 无障碍服务，然后再回来圈选问。",
        )
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val text = runCatching { svc.underlyingScreenText(packageName) }.getOrDefault("")
            return OverlaySnapshot(null, text, "当前 Android 版本不支持无障碍截图（需要 Android 11 及以上）。")
        }
        val b64 = runCatching { svc.screenshotBase64() }.getOrNull()
            ?: return OverlaySnapshot(
                null, runCatching { svc.underlyingScreenText(packageName) }.getOrDefault(""),
                "截图失败。\n当前页面可能禁止截图（例如支付或安全页面），或者无障碍服务需要重新开启。",
            )
        val decoded = withContext(Dispatchers.Default) {
            runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        } ?: return OverlaySnapshot(null, "", "截图解码失败。")
        val text = runCatching { svc.underlyingScreenText(packageName) }.getOrDefault("")
        return OverlaySnapshot(decoded, text, null)
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

class CircleAssistantTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, AssistantActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(
                    PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
    }
}

@Composable
private fun OverlayAssistantScreen(snapshot: OverlaySnapshot, settings: AppSettings, onClose: () -> Unit) {
    val p = LocalZPalette.current
    val error = snapshot.error
    if (error != null) {
        CaptureErrorOverlay(error, onClose)
        return
    }
    val context = LocalContext.current
    val bitmap = snapshot.bitmap
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    val activeStroke = remember { mutableStateListOf<Offset>() }
    var input by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<OverlayMessage>() }
    val apiTurns = remember { mutableStateListOf<ApiTurn>() }
    var asking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var visionUsable by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val hazeState = remember { HazeState() }

    BackHandler(onBack = onClose)
    LaunchedEffect(messages.size, asking) {
        if (messages.isNotEmpty()) runCatching { listState.animateScrollToItem(messages.lastIndex) }
    }

    fun submitQuestion(rawQuestion: String) {
        if (asking) return
        val question = rawQuestion.trim().ifBlank {
            if (strokes.isNotEmpty()) "请解释我用笔圈出/画出的内容。" else "请解释当前屏幕上的内容。"
        }
        val profile = SettingsStore(context).load().active
        if (profile.apiKey.isBlank() || profile.baseUrl.isBlank() || profile.model.isBlank()) {
            messages.add(OverlayMessage("assistant", "还没有配置可用模型。请先打开 Z Agent → 模型接入，填写 API Key 并保存。", true))
            return
        }
        val hasStrokes = strokes.isNotEmpty()
        val first = apiTurns.isEmpty()
        val promptText = buildOverlayPrompt(question, snapshot.screenText, hasStrokes)
        apiTurns.add(ApiTurn("user", promptText, includeImage = first && visionUsable && bitmap != null))
        messages.add(OverlayMessage("user", question))
        asking = true
        status = "正在看屏幕…"
        val currentStrokes = strokes.map { it.toList() }
        val turnsForRequest = apiTurns.toList()
        scope.launch {
            val annotated = withContext(Dispatchers.Default) {
                bitmap?.let { encodeJpeg(renderAnnotated(it, currentStrokes)) }
            }
            var imageUsed = visionUsable && annotated != null && turnsForRequest.any { it.includeImage }
            var result = withContext(Dispatchers.IO) {
                runCatching { OverlayApi.ask(profile, turnsForRequest, if (visionUsable) annotated else null) }
            }
            var fallbackNote = ""
            if (result.isFailure && imageUsed) {
                val textOnlyTurns = turnsForRequest.map { it.copy(includeImage = false) }
                val retry = withContext(Dispatchers.IO) {
                    runCatching { OverlayApi.ask(profile, textOnlyTurns, null) }
                }
                if (retry.isSuccess) {
                    visionUsable = false
                    result = retry
                    fallbackNote = "\n\n（当前模型不能读图，已根据屏幕文字回答）"
                }
            }
            asking = false
            result.onSuccess { answer ->
                messages.add(OverlayMessage("assistant", answer.trim() + fallbackNote))
                apiTurns.add(ApiTurn("assistant", answer.trim()))
            }.onFailure { e ->
                if (apiTurns.isNotEmpty() && apiTurns.last().role == "user") apiTurns.removeAt(apiTurns.lastIndex)
                messages.add(OverlayMessage("assistant", "请求失败：${e.message ?: "未知错误"}", true))
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "当前屏幕截图",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
        } else {
            Box(Modifier.fillMaxSize().background(p.bg).padding(24.dp), contentAlignment = Alignment.Center) {
                Text("当前系统不能截图，只能使用屏幕文字提问。", color = p.muted, fontSize = 13.sp)
            }
        }

        ComposeCanvas(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        activeStroke.clear()
                        activeStroke.add(Offset((offset.x / size.width).coerceIn(0f, 1f), (offset.y / size.height).coerceIn(0f, 1f)))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        activeStroke.add(Offset((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f)))
                    },
                    onDragEnd = {
                        if (activeStroke.isNotEmpty()) strokes.add(activeStroke.toList())
                        activeStroke.clear()
                    },
                    onDragCancel = { activeStroke.clear() },
                )
            },
        ) {
            val outline = 12.dp.toPx()
            val core = 7.dp.toPx()
            fun drawStroke(points: List<Offset>) {
                if (points.isEmpty()) return
                if (points.size == 1) {
                    val center = Offset(points[0].x * size.width, points[0].y * size.height)
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = core, center = center)
                    drawCircle(Color(0xFFFFC107), radius = core * 0.62f, center = center)
                    return
                }
                val path = Path()
                points.forEachIndexed { i, pt ->
                    val x = pt.x * size.width
                    val y = pt.y * size.height
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(width = outline, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, Color(0xFFFFC107), style = Stroke(width = core, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            strokes.forEach { drawStroke(it) }
            drawStroke(activeStroke)
        }
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 26.dp, start = 10.dp, end = 10.dp).align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OverlayRoundButton(Icons.Rounded.Close, "关闭", onClose)
            Spacer(Modifier.weight(1f))
            Surface(shape = RoundedCornerShape(50), color = p.surface.copy(alpha = if (p.isLight) 0.5f else 0.42f)) {
                Text("圈选问", color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            }
            Spacer(Modifier.weight(1f))
            OverlayRoundButton(Icons.Rounded.Undo, "撤销") {
                if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
            }
            Spacer(Modifier.width(8.dp))
            OverlayRoundButton(Icons.Rounded.Delete, "清空画笔") { strokes.clear() }
        }

        if (messages.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(50), color = p.surface.copy(alpha = if (p.isLight) 0.5f else 0.42f),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 78.dp),
            ) {
                Text(
                    "圈出或涂画屏幕上的内容，再向 Z Agent 提问",
                    color = p.text, fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (strokes.isNotEmpty() && !asking) {
                Surface(
                    onClick = { submitQuestion("") },
                    shape = RoundedCornerShape(50),
                    color = p.accent,
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = p.onAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("解释圈选内容", color = p.onAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            val panelShape = RoundedCornerShape(24.dp)
            Box(
                Modifier.fillMaxWidth().heightIn(max = 460.dp)
                    .clip(panelShape)
                    .hazeEffect(state = hazeState) {
                        blurRadius = 16.dp
                        backgroundColor = Color.Transparent
                        val tintColor = (if (p.isLight) Color.White else Color(0xFF1C1C1E))
                            .copy(alpha = if (p.isLight) 0.35f else 0.22f)
                        tints = listOf(HazeDefaults.tint(tintColor))
                        fallbackTint = HazeDefaults.tint(tintColor.copy(alpha = 0.60f))
                        noiseFactor = 0.03f
                    }
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                if (p.isLight) Color(0x59FFFFFF) else Color(0x4D1C1C1E),
                                if (p.isLight) Color(0x1FFFFFFF) else Color(0x1A101012),
                            ),
                        ),
                        panelShape,
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(p.glassSheen, p.glassEdge, p.glassSheen)),
                        panelShape,
                    ),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("问 Z Agent", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            settings.active.model, fontSize = 10.sp, color = p.muted,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        if (messages.isNotEmpty()) {
                            TextButton(onClick = {
                                messages.clear()
                                apiTurns.clear()
                                visionUsable = true
                            }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp)) {
                                Text("新对话", fontSize = 11.sp)
                            }
                        }
                    }
                    if (messages.isEmpty()) {
                        Text(
                            "圈出或涂画屏幕上的内容，然后问我；也可以直接输入问题。比如“翻译这里”“这道题怎么做”“这个按钮是干什么的”。",
                            fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 250.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(messages) { msg -> OverlayBubble(msg) }
                        }
                    }
                    if (asking) {
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp, color = p.accent)
                            Spacer(Modifier.width(6.dp))
                            Text(status, fontSize = 11.sp, color = p.muted)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                .background(p.surfaceHigh.copy(alpha = if (p.isLight) 0.40f else 0.30f))
                                .border(1.dp, p.border, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            textStyle = TextStyle(color = p.text, fontSize = 13.sp),
                            cursorBrush = SolidColor(p.accent),
                            maxLines = 3,
                            decorationBox = { inner ->
                                Box {
                                    if (input.isBlank()) Text("问点什么…", color = p.muted, fontSize = 13.sp)
                                    inner()
                                }
                            },
                        )
                        Spacer(Modifier.width(6.dp))
                        FilledIconButton(
                            onClick = {
                                if (!asking) {
                                    submitQuestion(input)
                                    input = ""
                                }
                            },
                            enabled = !asking,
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
}

@Composable
private fun OverlayRoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    val p = LocalZPalette.current
    Surface(
        onClick = onClick, shape = CircleShape,
        color = p.surface.copy(alpha = if (p.isLight) 0.5f else 0.4f),
        border = BorderStroke(1.dp, p.border),
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = p.text, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun OverlayBubble(msg: OverlayMessage) {
    val p = LocalZPalette.current
    if (msg.role == "user") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(shape = RoundedCornerShape(14.dp, 14.dp, 4.dp, 14.dp), color = p.accent) {
                Text(msg.text, color = p.onAccent, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }
    } else {
        Row(Modifier.fillMaxWidth()) {
            Surface(shape = RoundedCornerShape(14.dp), color = if (msg.isError) p.err.copy(alpha = 0.14f) else p.surfaceHigh.copy(alpha = if (p.isLight) 0.55f else 0.45f)) {
                Text(
                    msg.text,
                    color = if (msg.isError) p.err else p.text,
                    fontSize = 12.sp, lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun CaptureErrorOverlay(error: String, onClose: () -> Unit) {
    val p = LocalZPalette.current
    val context = LocalContext.current
    Surface(Modifier.fillMaxSize(), color = p.bg.copy(alpha = 0.97f)) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Surface(shape = RoundedCornerShape(24.dp), color = p.surface, border = BorderStroke(1.dp, p.border)) {
                Column(Modifier.padding(20.dp)) {
                    Text("还不能读取屏幕", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.text)
                    Spacer(Modifier.height(8.dp))
                    Text(error, fontSize = 13.sp, color = p.muted, lineHeight = 20.sp)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                        ) { Text("打开无障碍设置", fontSize = 12.sp) }
                        OutlinedButton(onClick = onClose, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, p.border)) {
                            Text("关闭", fontSize = 12.sp, color = p.text)
                        }
                    }
                }
            }
        }
    }
}

private fun renderAnnotated(source: Bitmap, strokes: List<List<Offset>>): Bitmap {
    if (strokes.isEmpty()) return source
    val out = source.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val w = out.width.toFloat()
    val h = out.height.toFloat()
    val core = max(5f, w / 140f)
    val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(215, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = core * 1.8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(255, 193, 7)
        style = Paint.Style.STROKE
        strokeWidth = core
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    for (stroke in strokes) {
        if (stroke.isEmpty()) continue
        if (stroke.size == 1) {
            val cx = stroke[0].x * w
            val cy = stroke[0].y * h
            canvas.drawCircle(cx, cy, core, Paint(mark).apply { style = Paint.Style.FILL_AND_STROKE })
            continue
        }
        val path = AndroidPath()
        stroke.forEachIndexed { i, pt ->
            if (i == 0) path.moveTo(pt.x * w, pt.y * h) else path.lineTo(pt.x * w, pt.y * h)
        }
        canvas.drawPath(path, outline)
        canvas.drawPath(path, mark)
    }
    return out
}

private fun encodeJpeg(source: Bitmap, maxSide: Int = 2000, quality: Int = 82): String {
    val longest = max(source.width, source.height)
    val scaled = if (longest > maxSide) {
        val scale = maxSide.toFloat() / longest
        Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else source
    val bytes = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, quality, bytes)
    return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
}

private fun buildOverlayPrompt(question: String, screenText: String, hasStrokes: Boolean): String = buildString {
    append("用户问题：").append(question).append("\n")
    if (hasStrokes) {
        append("说明：截图上的黄色涂画是用户手指画的圈选/标记，请重点解释被圈出或画出的区域。\n")
    } else {
        append("说明：用户没有画标记。\n")
    }
    if (screenText.isNotBlank()) {
        append("当前屏幕的无障碍文字（只作辅助，可能不完整）：\n")
        append(screenText.take(6000))
    } else {
        append("当前没有读到无障碍文字，只能依赖截图。\n")
    }
}

private object OverlayApi {
    private const val SYSTEM_PROMPT =
        "你是 Z Agent 的屏幕圈选助手。用户把手机当前屏幕冻结成一张截图，并可能用手指画圈、划线标出了某些内容。" +
            "请结合截图（以及附带的屏幕无障碍文字）回答用户的问题。\n" +
            "要求：\n" +
            "1. 如果截图上有黄色笔迹，要优先解释被标记的区域：翻译、识别、解释按钮/物品、解答题目或说明作用。\n" +
            "2. 看不清、截图中没有或无法确定的内容要直说，不要编造。\n" +
            "3. 默认用简体中文回答；用户用其他语言提问就用相同语言。先给结论，再给必要步骤，表达简洁直接。\n" +
            "4. 屏幕文字来自无障碍节点，可能不完整或重复；它是辅助信息。"

    fun ask(profile: ProviderProfile, turns: List<ApiTurn>, imageBase64: String?): String {
        val base = profile.baseUrl.trim().trimEnd('/')
        if (base.isEmpty()) error("接口地址为空")
        val anthropic = profile.apiType == "anthropic-messages"
        val responses = profile.apiType == "openai-responses"
        val url: String
        val body = JSONObject()
        val headers = linkedMapOf<String, String>()
        headers["Accept"] = "application/json"
        when {
            anthropic -> {
                url = if (base.endsWith("/v1")) "$base/messages" else "$base/v1/messages"
                headers["x-api-key"] = profile.apiKey
                headers["anthropic-version"] = "2023-06-01"
                body.put("model", profile.model)
                body.put("max_tokens", 1200)
                body.put("system", SYSTEM_PROMPT)
                val arr = JSONArray()
                turns.forEach { t ->
                    val msg = JSONObject().put("role", t.role)
                    if (t.role == "user" && t.includeImage && imageBase64 != null) {
                        val content = JSONArray()
                        content.put(JSONObject().put("type", "image").put("source", JSONObject()
                            .put("type", "base64").put("media_type", "image/jpeg").put("data", imageBase64)))
                        content.put(JSONObject().put("type", "text").put("text", t.text))
                        msg.put("content", content)
                    } else {
                        msg.put("content", t.text)
                    }
                    arr.put(msg)
                }
                body.put("messages", arr)
            }
            responses -> {
                url = "$base/responses"
                headers["Authorization"] = "Bearer ${profile.apiKey}"
                body.put("model", profile.model)
                body.put("max_output_tokens", 1200)
                body.put("instructions", SYSTEM_PROMPT)
                val input = JSONArray()
                turns.forEach { t ->
                    val msg = JSONObject().put("role", t.role)
                    if (t.role == "user" && t.includeImage && imageBase64 != null) {
                        val content = JSONArray()
                        content.put(JSONObject().put("type", "input_text").put("text", t.text))
                        content.put(JSONObject().put("type", "input_image").put("image_url", "data:image/jpeg;base64,$imageBase64"))
                        msg.put("content", content)
                    } else {
                        msg.put("content", t.text)
                    }
                    input.put(msg)
                }
                body.put("input", input)
            }
            else -> {
                url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
                headers["Authorization"] = "Bearer ${profile.apiKey}"
                body.put("model", profile.model)
                body.put("max_tokens", 1200)
                body.put("stream", false)
                val arr = JSONArray()
                arr.put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                turns.forEach { t ->
                    val msg = JSONObject().put("role", t.role)
                    if (t.role == "user" && t.includeImage && imageBase64 != null) {
                        val content = JSONArray()
                        content.put(JSONObject().put("type", "text").put("text", t.text))
                        content.put(JSONObject().put("type", "image_url")
                            .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$imageBase64")))
                        msg.put("content", content)
                    } else {
                        msg.put("content", t.text)
                    }
                    arr.put(msg)
                }
                body.put("messages", arr)
            }
        }
        var connection: HttpURLConnection? = null
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            connection = conn
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 15_000
            conn.readTimeout = 90_000
            conn.setRequestProperty("Content-Type", "application/json")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val msg = extractError(text)
                error("HTTP $code：${msg.ifBlank { "请求被拒绝" }}")
            }
            val root = JSONObject(text)
            val answer = when {
                anthropic -> {
                    val content = root.optJSONArray("content")
                    val sb = StringBuilder()
                    if (content != null) for (i in 0 until content.length()) {
                        val part = content.optJSONObject(i) ?: continue
                        if (part.optString("type") == "text") sb.append(part.optString("text"))
                    }
                    sb.toString()
                }
                responses -> {
                    val direct = root.optString("output_text")
                    if (direct.isNotBlank()) direct else {
                        val sb = StringBuilder()
                        val output = root.optJSONArray("output")
                        if (output != null) for (i in 0 until output.length()) {
                            val item = output.optJSONObject(i) ?: continue
                            val content = item.optJSONArray("content") ?: continue
                            for (j in 0 until content.length()) {
                                val part = content.optJSONObject(j) ?: continue
                                val type = part.optString("type")
                                if (type == "output_text" || type == "text") sb.append(part.optString("text"))
                            }
                        }
                        sb.toString()
                    }
                }
                else -> {
                    val message = root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                    val content = message?.opt("content")
                    val textOut = when (content) {
                        is String -> content
                        is JSONArray -> {
                            val sb = StringBuilder()
                            for (i in 0 until content.length()) {
                                val part = content.optJSONObject(i)
                                if (part?.optString("type") == "text") sb.append(part.optString("text"))
                            }
                            sb.toString()
                        }
                        else -> message?.optString("reasoning_content").orEmpty()
                    }
                    textOut
                }
            }
            if (answer.isBlank()) error("模型没有返回文字，请换个问题或换支持视觉的模型再试。")
            return answer.trim()
        } catch (e: Exception) {
            throw if (e is IllegalStateException) e else IllegalStateException(e.message ?: e.javaClass.simpleName)
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractError(body: String): String = runCatching {
        val j = JSONObject(body)
        val e = j.optJSONObject("error")
        e?.optString("message")?.ifBlank { null }
            ?: j.optString("message").ifBlank { null }
            ?: e?.optString("type")?.ifBlank { null }
    }.getOrNull() ?: body.take(300)
}
