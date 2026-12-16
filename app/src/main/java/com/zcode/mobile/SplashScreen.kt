package com.zcode.mobile

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlin.math.cos
import kotlin.math.sin

/**
 * About six seconds of terminal-prompt -> spark -> rotating cycle -> Z Agent wordmark,
 * while ZCodeEngine starts in the background. Uses the supplied icon pack's three marks.
 */
@Composable
internal fun ZAgentSplash(vm: MainViewModel, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val view = LocalView.current

    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            val light = vm.settings.themeMode == "light"
            controller?.isAppearanceLightStatusBars = light
            controller?.isAppearanceLightNavigationBars = light
        }
    }

    LaunchedEffect(Unit) {
        if (vm.settings.apiKey.isNotBlank() && !vm.engineReady && !vm.starting) {
            vm.startEngine()
        }
        progress.animateTo(1f, animationSpec = tween(durationMillis = 6000, easing = LinearEasing))
        onFinished()
    }

    val t = progress.value
    val blue = Color(0xFF2F7BFF)
    val fadeOut = 1f - seg(t, 0.93f, 1f)
    val iconAlpha = smooth(seg(t, 0.02f, 0.18f))
    val iconScale = 0.72f + 0.28f * easeOut(seg(t, 0.02f, 0.23f))
    val ringAlpha = smooth(seg(t, 0.08f, 0.24f))
    val sparkAlpha = smooth(seg(t, 0.16f, 0.32f))
    val wordAlpha = smooth(seg(t, 0.28f, 0.45f))
    val wordOffset = (1f - wordAlpha) * 18f
    val statusAlpha = smooth(seg(t, 0.48f, 0.65f))
    val rotation = 10f + t * 1080f
    val cursorOn = ((t * 6000f / 480f).toInt() % 2 == 0)
    val twinkle = 0.85f + 0.15f * sin((t * 6000f / 600f) * 2.0 * Math.PI).toFloat()

    Box(
        Modifier.fillMaxSize()
            .background(Color(0xFF05070E))
            .graphicsLayer { alpha = fadeOut }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(color = Color(0xFF05070E))
            val cy = h * 0.42f
            val radius = w * 0.85f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x663B82FF), Color(0x221C3DFF), Color.Transparent),
                    center = Offset(w * 0.5f, cy),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(w * 0.5f, cy),
            )
            val grid = Color(0x0DFFFFFF)
            val step = 44.dp.toPx()
            var x = 0f
            while (x < w) {
                drawLine(grid, Offset(x, 0f), Offset(x, h), 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(grid, Offset(0f, y), Offset(w, y), 1f)
                y += step
            }
        }

        Column(
            Modifier.align(Alignment.Center).padding(bottom = 38.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                SplashCycleArrow(
                    modifier = Modifier.size(206.dp).graphicsLayer {
                        alpha = ringAlpha
                        rotationZ = rotation
                    },
                    blue = blue,
                )
                Image(
                    painter = painterResource(R.drawable.ic_terminal_logo),
                    contentDescription = "Z Agent",
                    modifier = Modifier.size(128.dp).graphicsLayer {
                        alpha = iconAlpha
                        scaleX = iconScale
                        scaleY = iconScale
                    },
                )
                SplashSpark(
                    modifier = Modifier.align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 8.dp)
                        .size(54.dp)
                        .graphicsLayer {
                            alpha = sparkAlpha
                            scaleX = twinkle
                            scaleY = twinkle
                            rotationZ = t * 240f
                        },
                    blue = blue,
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Z Agent",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 42.sp,
                    letterSpacing = (-1).sp,
                    color = Color(0xFFF7FAFF),
                    modifier = Modifier.graphicsLayer {
                        alpha = wordAlpha
                        translationY = wordOffset
                    },
                )
                Spacer(Modifier.width(5.dp))
                Box(
                    Modifier.width(4.dp).height(36.dp).clip(RoundedCornerShape(2.dp))
                        .background(blue.copy(alpha = if (cursorOn) 1f else 0.18f))
                        .graphicsLayer {
                            alpha = wordAlpha
                            translationY = wordOffset
                        },
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "本地智能体 · 随时待命",
                color = Color(0xFF9FB0D2),
                fontSize = 12.sp,
                letterSpacing = 1.2.sp,
                modifier = Modifier.graphicsLayer { alpha = wordAlpha },
            )

            Spacer(Modifier.height(34.dp))
            Column(
                Modifier.width(232.dp).graphicsLayer { alpha = statusAlpha },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(7.dp).clip(CircleShape)
                            .background(if (vm.engineReady) Color(0xFF34C759) else blue),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(splashStatus(vm), color = Color(0xFFD8E1F4), fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp))
                        .background(Color(0x22FFFFFF)),
                ) {
                    Box(
                        Modifier.fillMaxWidth(fraction = 0.06f + 0.86f * easeInOut(seg(t, 0.06f, 0.88f)))
                            .height(2.dp).background(blue),
                    )
                }
            }
        }

        Text(
            "Z Code 引擎 · 本地运行",
            color = Color(0x66C1CDE6),
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp),
        )
    }
}

private fun splashStatus(vm: MainViewModel): String = when {
    vm.engineReady -> "引擎已就绪"
    vm.starting -> "正在启动引擎…"
    vm.settings.apiKey.isBlank() -> "等待配置模型"
    else -> vm.engineStatus.take(24)
}

@Composable
private fun SplashCycleArrow(modifier: Modifier, blue: Color) {
    Canvas(modifier) {
        val stroke = 7.dp.toPx()
        val inset = stroke / 2f + 12.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        drawArc(
            color = Color(0xFFF5F8FF),
            startAngle = 32f,
            sweepAngle = 294f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val angle = Math.toRadians(326.0)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (size.width - inset * 2f) / 2f
        val point = Offset(cx + cos(angle).toFloat() * radius, cy + sin(angle).toFloat() * radius)
        val tangent = Offset(-sin(angle).toFloat(), cos(angle).toFloat())
        val radial = Offset(cos(angle).toFloat(), sin(angle).toFloat())
        val arrow = Path().apply {
            val tip = point + tangent * 30.dp.toPx()
            val base = point - tangent * 8.dp.toPx()
            moveTo(tip.x, tip.y)
            lineTo(base.x + radial.x * 14.dp.toPx(), base.y + radial.y * 14.dp.toPx())
            lineTo(base.x - radial.x * 14.dp.toPx(), base.y - radial.y * 14.dp.toPx())
            close()
        }
        drawPath(arrow, blue)
    }
}

@Composable
private fun SplashSpark(modifier: Modifier, blue: Color) {
    Canvas(modifier) {
        fun star(cx: Float, cy: Float, r: Float, color: Color) {
            val path = Path()
            for (i in 0 until 8) {
                val ang = Math.PI / 2.0 + i * Math.PI / 4.0
                val rr = if (i % 2 == 0) r else r * 0.28f
                val x = cx + cos(ang).toFloat() * rr
                val y = cy + sin(ang).toFloat() * rr
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
        }
        star(size.width * 0.42f, size.height * 0.56f, size.minDimension * 0.34f, Color(0xFFF5F8FF))
        star(size.width * 0.79f, size.height * 0.26f, size.minDimension * 0.20f, blue)
    }
}

private fun seg(t: Float, start: Float, end: Float): Float = ((t - start) / (end - start)).coerceIn(0f, 1f)
private fun smooth(x: Float): Float = x * x * (3f - 2f * x)
private fun easeOut(x: Float): Float = 1f - (1f - x) * (1f - x)
private fun easeInOut(x: Float): Float = if (x < 0.5f) 2f * x * x else 1f - (-2f * x + 2f).let { it * it } / 2f
