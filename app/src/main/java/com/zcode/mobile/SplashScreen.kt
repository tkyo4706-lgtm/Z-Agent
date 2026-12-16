package com.zcode.mobile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Six-second splash:
 *  - only the bare >_ mark (no arrow, no black tile)
 *  - the mark expands horizontally into the Z Agent wordmark
 *  - the whole lockup travels continuously to the real header brand bounds
 *  - the background fades to the actual app UI while the logo itself never fades
 *
 * The engine is started in parallel by [vm].
 */
@Composable
internal fun ZAgentSplash(
    vm: MainViewModel,
    brandBounds: Rect?,
    onFinished: () -> Unit,
) {
    val p = LocalZPalette.current
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(Unit) {
        if (vm.settings.apiKey.isNotBlank() && !vm.engineReady && !vm.starting) {
            vm.startEngine()
        }
        progress.animateTo(1f, animationSpec = tween(durationMillis = 6000, easing = LinearEasing))
        onFinished()
    }

    val sec = progress.value * 6f
    val appear = easeOut(seg(sec, 0.05f, 0.55f))
    val pull = easeInOut(seg(sec, 1.15f, 2.75f))
    val reveal = easeInOut(seg(sec, 1.20f, 2.75f))
    val dock = easeInOut(seg(sec, 3.75f, 5.25f))
    val bgAlpha = 1f - smooth(seg(sec, 4.55f, 5.55f))

    // Mark height in dp. The mark is deliberately a little larger than the wordmark.
    val markHeight = if (sec < 0.75f) {
        (86f * (0.86f + 0.14f * appear)).dp
    } else {
        lerp(86f, BrandMarkHeight.value, dock).dp
    }
    // Wordmark fontSize in sp, matching the header brand at the end.
    val wordFontSize = lerp(50f, BrandWordmarkFontSize.value, dock).sp
    val wordLineHeight = lerp(57.5f, BrandWordmarkLineHeight.value, dock).sp
    val gap = lerp(lerp(0f, 24f, reveal), BrandGap.value, dock).dp

    val wordStyle = BrandWordmarkStyle.copy(
        fontSize = wordFontSize,
        lineHeight = wordLineHeight,
        color = p.text,
    )
    val measuredWord = textMeasurer.measure(
        text = AnnotatedString("Z Agent"),
        style = wordStyle,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
    )
    val wordWidthDp = with(density) { measuredWord.size.width.toDp() }

    val rootCenter = Offset(rootSize.width / 2f, rootSize.height / 2f)
    val startCenter = Offset(rootCenter.x, rootSize.height * 0.3703f)
    val targetCenter = brandBounds?.center ?: startCenter
    val translationX = dock * (targetCenter.x - rootCenter.x)
    val translationY = lerp(startCenter.y - rootCenter.y, targetCenter.y - rootCenter.y, dock)

    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
            .onSizeChanged { rootSize = it },
    ) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = bgAlpha }) {
            if (p.isLight) {
                drawRect(Color(0xFFF2F2F7))
                val center = Offset(size.width * 0.5f, size.height * 0.42f)
                val radius = size.width * 0.85f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x47AECBFF), Color(0x38CEDEFF), Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
                val grid = Color.Black.copy(alpha = 0.03f)
                val step = 44.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
            } else {
                drawRect(Color(0xFF05070E))
                val center = Offset(size.width * 0.5f, size.height * 0.42f)
                val radius = size.width * 0.85f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x613B82FF), Color(0x331E40FF), Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
                val grid = Color.White.copy(alpha = 0.04f)
                val step = 44.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
            }
        }

        if (rootSize != IntSize.Zero) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(
                    Modifier.graphicsLayer {
                        this.alpha = appear
                        this.translationX = translationX
                        this.translationY = translationY
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(
                            if (p.isLight) R.drawable.ic_terminal_mark_dark else R.drawable.ic_terminal_mark
                        ),
                        contentDescription = "Z Agent",
                        modifier = Modifier.size(width = markHeight * BrandMarkAspect, height = markHeight),
                    )
                    Spacer(Modifier.width(gap))
                    Box(Modifier.width(wordWidthDp * reveal).clipToBounds()) {
                        Text(
                            text = "Z Agent",
                            style = wordStyle,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.requiredWidth(wordWidthDp),
                        )
                    }
                }
            }
        }
    }
}

private fun seg(t: Float, start: Float, end: Float): Float = ((t - start) / (end - start)).coerceIn(0f, 1f)
private fun smooth(x: Float): Float = x * x * (3f - 2f * x)
private fun easeOut(x: Float): Float = 1f - (1f - x) * (1f - x) * (1f - x)
private fun easeInOut(x: Float): Float = if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f) * (-2f * x + 2f) * (-2f * x + 2f) / 2f
private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
