package com.opengemini.app.ui.components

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
 * Authentic 4-point rainbow Gemini sparkle icon with optional gentle pulse.
 */
@Composable
fun GeminiSparkle(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    animated: Boolean = false,
) {
    val infinite = rememberInfiniteTransition(label = "sparkle")
    val scale by if (animated) {
        infinite.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "sparkleScale",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    val rotation by if (animated) {
        infinite.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "sparkleRot",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
            },
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val k = 0.14f // pinch sharpness matching Gemini 2026 logo

        val path = Path().apply {
            moveTo(cx, 0f)
            cubicTo(cx + w * k * 0.55f, cy - h * k, cx + w * k, cy - h * k * 0.55f, w, cy)
            cubicTo(cx + w * k, cy + h * k * 0.55f, cx + w * k * 0.55f, cy + h * k, cx, h)
            cubicTo(cx - w * k * 0.55f, cy + h * k, cx - w * k, cy + h * k * 0.55f, 0f, cy)
            cubicTo(cx - w * k, cy - h * k * 0.55f, cx - w * k * 0.55f, cy - h * k, cx, 0f)
            close()
        }

        val brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFEA4335),
                Color(0xFFFBBC05),
                Color(0xFF34A853),
                Color(0xFF4285F4),
            ),
            start = Offset(w * 0.08f, h * 0.12f),
            end = Offset(w * 0.92f, h * 0.88f),
        )
        drawPath(path = path, brush = brush)
    }
}

/**
 * Signature Gemini 2026 deep blue-indigo ambient bottom glow behind the input pill.
 */
@Composable
fun AmbientBottomGlow(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
) {
    val colors = GeminiTheme.colors
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val alphaPrimary = (if (colors.isDark) 0.52f else 0.35f) * intensity
        val alphaSecondary = (if (colors.isDark) 0.36f else 0.25f) * intensity

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.glowPrimary.copy(alpha = alphaPrimary),
                    colors.glowSecondary.copy(alpha = alphaSecondary * 0.7f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.72f, h * 0.96f),
                radius = w * 1.15f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.glowSecondary.copy(alpha = alphaSecondary),
                    Color.Transparent,
                ),
                center = Offset(w * 0.22f, h * 1.0f),
                radius = w * 0.95f,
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
 * Live audio waveform equalizer (dotted line -> symmetric vertical bars reacting to voice RMS).
 * Matches vid1 & vid2 reference recordings.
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
            // Soft bell curve weighting so center bars rise higher like Gemini reference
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
 * Signature 2-line minimal drawer menu icon (=) from the Gemini 2026 top bar.
 */
@Composable
fun TwoLineMenuIcon(
    modifier: Modifier = Modifier,
    color: Color = GeminiTheme.colors.textPrimary,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val y1 = size.height * 0.36f
        val y2 = size.height * 0.64f
        drawLine(
            color = color,
            start = Offset(2.dp.toPx(), y1),
            end = Offset(size.width - 2.dp.toPx(), y1),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(2.dp.toPx(), y2),
            end = Offset(size.width - 2.dp.toPx(), y2),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Small dashed-circle pencil icon for temporary / new chat (top right in screenshot 02).
 */
@Composable
fun DashedNewChatIcon(
    modifier: Modifier = Modifier,
    color: Color = GeminiTheme.colors.textPrimary,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val r = size.minDimension * 0.38f
        val center = Offset(size.width / 2f, size.height / 2f)
        val dotCount = 12
        for (i in 0 until dotCount) {
            // Leave top-right gap for the pencil stroke
            val deg = i * (360f / dotCount)
            if (deg in 290f..345f) continue
            val rad = Math.toRadians(deg.toDouble())
            val x = center.x + (cos(rad) * r).toFloat()
            val y = center.y + (sin(rad) * r).toFloat()
            drawCircle(color = color, radius = 1.dp.toPx(), center = Offset(x, y))
        }
        rotate(degrees = -45f, pivot = center) {
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - 1.4.dp.toPx(), center.y - 7.5.dp.toPx()),
                size = Size(2.8.dp.toPx(), 10.dp.toPx()),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
        }
    }
}

/**
 * Gemini Live voice icon (face/profile waves) matching screenshot 02 bottom-right circle.
 */
@Composable
fun GeminiLiveIcon(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 1.7.dp.toPx()
        val path = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.16f)
            cubicTo(
                size.width * 0.40f, size.height * 0.26f,
                size.width * 0.46f, size.height * 0.44f,
                size.width * 0.38f, size.height * 0.56f,
            )
            lineTo(size.width * 0.47f, size.height * 0.63f)
            lineTo(size.width * 0.36f, size.height * 0.72f)
            cubicTo(
                size.width * 0.32f, size.height * 0.80f,
                size.width * 0.25f, size.height * 0.84f,
                size.width * 0.20f, size.height * 0.86f,
            )
        }
        drawPath(
            path = path,
            color = color,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = StrokeCap.Round),
        )
        // Small sound wave arcs
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(size.width * 0.45f, size.height * 0.36f),
            size = Size(size.width * 0.22f, size.height * 0.36f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(size.width * 0.56f, size.height * 0.24f),
            size = Size(size.width * 0.28f, size.height * 0.60f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}
