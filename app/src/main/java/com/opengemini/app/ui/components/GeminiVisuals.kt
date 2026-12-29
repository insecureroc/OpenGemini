package com.opengemini.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.opengemini.app.ui.theme.GeminiTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact 4-point Gemini 2026 rainbow sparkle matching the reference screenshots & launcher icon.
 */
@Composable
fun GeminiSparkle(
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    animated: Boolean = false,
) {
    val infinite = rememberInfiniteTransition(label = "sparkle")
    val scale by if (animated) {
        infinite.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "sparkleScale",
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.01f)
            cubicTo(w * 0.57f, h * 0.30f, w * 0.70f, h * 0.43f, w * 0.99f, h * 0.50f)
            cubicTo(w * 0.70f, h * 0.57f, w * 0.57f, h * 0.70f, w * 0.50f, h * 0.99f)
            cubicTo(w * 0.43f, h * 0.70f, w * 0.30f, h * 0.57f, w * 0.01f, h * 0.50f)
            cubicTo(w * 0.30f, h * 0.43f, w * 0.43f, h * 0.30f, w * 0.50f, h * 0.01f)
            close()
        }

        // Base multi-color sweep + soft lobe overlays matching exact Gemini 2026 logo
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFEA4335),
                    Color(0xFFFBBC05),
                    Color(0xFF34A853),
                    Color(0xFF4285F4),
                ),
                start = Offset(w * 0.08f, h * 0.25f),
                end = Offset(w * 0.92f, h * 0.75f),
            ),
        )
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xB8EA4335), Color.Transparent),
                center = Offset(w * 0.14f, h * 0.44f),
                radius = w * 0.55f,
            ),
        )
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xB334A853), Color.Transparent),
                center = Offset(w * 0.48f, h * 0.94f),
                radius = w * 0.55f,
            ),
        )
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xD64285F4), Color.Transparent),
                center = Offset(w * 0.94f, h * 0.50f),
                radius = w * 0.62f,
            ),
        )
    }
}

/**
 * Ambient bottom glow that smoothly transitions between:
 * - Chat mode: deep royal blue / indigo
 * - Task mode ("Задача"): rich violet / purple (matching attached screenshot 3!)
 */
@Composable
fun AmbientBottomGlow(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    isTaskMode: Boolean = false,
) {
    val colors = GeminiTheme.colors
    val targetPrimary = when {
        isTaskMode && colors.isDark -> Color(0xFF3B1A8C)
        isTaskMode -> Color(0xFFD1B8FF)
        else -> colors.glowPrimary
    }
    val targetSecondary = when {
        isTaskMode && colors.isDark -> Color(0xFF56198A)
        isTaskMode -> Color(0xFFE1C4FF)
        else -> colors.glowSecondary
    }

    val primaryGlow by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "glowPrimary",
    )
    val secondaryGlow by animateColorAsState(
        targetValue = targetSecondary,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "glowSecondary",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val alphaPrimary = (if (colors.isDark) 0.62f else 0.40f) * intensity
        val alphaSecondary = (if (colors.isDark) 0.46f else 0.28f) * intensity

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = alphaPrimary),
                    secondaryGlow.copy(alpha = alphaSecondary * 0.72f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.72f, h * 0.96f),
                radius = w * 1.18f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryGlow.copy(alpha = alphaSecondary),
                    Color.Transparent,
                ),
                center = Offset(w * 0.20f, h * 1.0f),
                radius = w * 1.0f,
            ),
        )
    }
}

/**
 * Lightweight 3-dot orbit/pulse indicator (transform + alpha only for smooth 60fps).
 */
@Composable
fun ThinkingDotsIcon(
    modifier: Modifier = Modifier,
    color: Color = GeminiTheme.colors.textPrimary,
) {
    val infinite = rememberInfiniteTransition(label = "thinkingDots")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "thinkingPhase",
    )

    Canvas(modifier = modifier.size(18.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.28f
        repeat(3) { idx ->
            val angle = phase + idx * (2f * PI.toFloat() / 3f)
            val x = cx + cos(angle) * r
            val y = cy + sin(angle) * r
            val dotAlpha = 0.45f + 0.55f * ((sin(angle) + 1f) / 2f)
            drawCircle(
                color = color.copy(alpha = dotAlpha),
                radius = size.minDimension * (0.10f + 0.03f * dotAlpha),
                center = Offset(x, y),
            )
        }
    }
}

/**
 * Live audio waveform equalizer reacting to voice RMS amplitude.
 */
@Composable
fun VoiceWaveformBars(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier,
    barColor: Color = GeminiTheme.colors.textPrimary,
) {
    val barCount = 17
    Row(
        modifier = modifier.height(28.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val data = if (amplitudes.size >= barCount) {
            amplitudes.takeLast(barCount)
        } else {
            List(barCount - amplitudes.size) { 0f } + amplitudes
        }
        for (i in 0 until barCount) {
            val raw = data[i].coerceIn(0f, 1f)
            val centerDist = abs(i - (barCount - 1) / 2f) / ((barCount - 1) / 2f)
            val envelope = (1f - centerDist * 0.55f).coerceAtLeast(0.3f)
            val heightDp = (2.5f + raw * envelope * 22f).dp
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(heightDp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor.copy(alpha = 0.45f + 0.55f * raw)),
            )
        }
    }
}

/**
 * Exact 2-line minimal drawer menu icon (=) from Gemini 2026 top bar.
 */
@Composable
fun TwoLineMenuIcon(
    modifier: Modifier = Modifier,
    color: Color = GeminiTheme.colors.textPrimary,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 1.9.dp.toPx()
        val y1 = size.height * 0.36f
        val y2 = size.height * 0.64f
        drawLine(
            color = color,
            start = Offset(2.5.dp.toPx(), y1),
            end = Offset(size.width - 2.5.dp.toPx(), y1),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(2.5.dp.toPx(), y2),
            end = Offset(size.width - 2.5.dp.toPx(), y2),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Exact hollow outlined microphone icon from Gemini 2026 bottom bar.
 */
@Composable
fun GeminiMicIcon(
    modifier: Modifier = Modifier,
    color: Color = GeminiTheme.colors.textPrimary,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 1.65.dp.toPx()
        val cx = size.width / 2f
        // Capsule
        drawRoundRect(
            color = color,
            topLeft = Offset(cx - 3.6.dp.toPx(), 2.2.dp.toPx()),
            size = Size(7.2.dp.toPx(), 11.4.dp.toPx()),
            cornerRadius = CornerRadius(3.6.dp.toPx(), 3.6.dp.toPx()),
            style = Stroke(width = stroke),
        )
        // Cradle arc
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - 6.6.dp.toPx(), 6.8.dp.toPx()),
            size = Size(13.2.dp.toPx(), 10.2.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        // Stem
        drawLine(
            color = color,
            start = Offset(cx, 17.0.dp.toPx()),
            end = Offset(cx, 20.0.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Exact dashed-circle + hollow diagonal pencil icon for temporary/new chat (top right in screenshots 1-3).
 */
@Composable
fun DashedNewChatIcon(
    modifier: Modifier = Modifier,
    color: Color = GeminiTheme.colors.textPrimary,
) {
    Canvas(modifier = modifier.size(23.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.38f
        val dotCount = 14
        for (i in 0 until dotCount) {
            val deg = i * (360f / dotCount)
            if (deg in 280f..350f) continue
            val rad = Math.toRadians(deg.toDouble())
            val x = cx + (cos(rad) * r).toFloat()
            val y = cy + (sin(rad) * r).toFloat()
            drawCircle(color = color, radius = 0.95.dp.toPx(), center = Offset(x, y))
        }
        // Hollow angled pencil nib + body pointing into center
        rotate(degrees = 45f, pivot = Offset(cx + 1.5.dp.toPx(), cy - 1.5.dp.toPx())) {
            val px = cx + 1.5.dp.toPx()
            val py = cy - 1.5.dp.toPx()
            val bodyPath = Path().apply {
                moveTo(px - 2.1.dp.toPx(), py - 8.0.dp.toPx())
                lineTo(px + 2.1.dp.toPx(), py - 8.0.dp.toPx())
                lineTo(px + 2.1.dp.toPx(), py + 2.0.dp.toPx())
                lineTo(px, py + 5.2.dp.toPx())
                lineTo(px - 2.1.dp.toPx(), py + 2.0.dp.toPx())
                close()
            }
            drawPath(
                path = bodyPath,
                color = color,
                style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * Exact rounded-square + diagonal pencil icon used for "Чат" button inside Drawer (screenshot 4) & active chat top bar.
 */
@Composable
fun ComposeChatIcon(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val stroke = 1.65.dp.toPx()
        // Rounded U-shape / open box
        drawArc(
            color = color,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(2.dp.toPx(), 4.dp.toPx()),
            size = Size(13.dp.toPx(), 13.5.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawLine(
            color = color,
            start = Offset(8.5.dp.toPx(), 17.5.dp.toPx()),
            end = Offset(14.5.dp.toPx(), 17.5.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(12.dp.toPx(), 12.5.dp.toPx()),
            size = Size(5.dp.toPx(), 5.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        // Diagonal hollow pencil inside top-right opening
        rotate(degrees = 45f, pivot = Offset(12.5.dp.toPx(), 7.5.dp.toPx())) {
            val px = 12.5.dp.toPx()
            val py = 7.5.dp.toPx()
            val p = Path().apply {
                moveTo(px - 1.9.dp.toPx(), py - 6.5.dp.toPx())
                lineTo(px + 1.9.dp.toPx(), py - 6.5.dp.toPx())
                lineTo(px + 1.9.dp.toPx(), py + 2.2.dp.toPx())
                lineTo(px, py + 4.8.dp.toPx())
                lineTo(px - 1.9.dp.toPx(), py + 2.2.dp.toPx())
                close()
            }
            drawPath(p, color = color, style = Stroke(width = stroke * 0.9f, join = StrokeJoin.Round))
        }
    }
}

/**
 * Exact Gemini Live voice icon (speaking profile silhouette + sound arcs) matching attached screenshots 1-3.
 */
@Composable
fun GeminiLiveIcon(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 1.65.dp.toPx()
        val path = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.16f)
            cubicTo(
                size.width * 0.42f, size.height * 0.25f,
                size.width * 0.45f, size.height * 0.42f,
                size.width * 0.37f, size.height * 0.54f,
            )
            lineTo(size.width * 0.48f, size.height * 0.62f)
            lineTo(size.width * 0.38f, size.height * 0.70f)
            cubicTo(
                size.width * 0.34f, size.height * 0.78f,
                size.width * 0.27f, size.height * 0.84f,
                size.width * 0.20f, size.height * 0.86f,
            )
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Two curved sound waves
        drawArc(
            color = color,
            startAngle = -52f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = Offset(size.width * 0.46f, size.height * 0.36f),
            size = Size(size.width * 0.20f, size.height * 0.34f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(size.width * 0.58f, size.height * 0.24f),
            size = Size(size.width * 0.26f, size.height * 0.58f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}
