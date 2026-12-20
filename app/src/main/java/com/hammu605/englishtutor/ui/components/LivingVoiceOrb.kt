package com.hammu605.englishtutor.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 60fps Canvas-drawn concentric glowing orb with orbiting arc indicator,
 * inspired by modern live voice agent call UIs.
 */
@Composable
fun LivingVoiceOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    size: Dp = 260.dp
) {
    val targetCore = when {
        isListening -> Color(0xFF6EE7B7) // emerald mint
        isSpeaking -> Color(0xFFB897FF)  // soft violet
        isThinking -> Color(0xFFE9DF86)  // warm gold
        else -> Color(0xFFD4C97A)        // calm olive-gold
    }
    val coreColor by animateColorAsState(targetCore, tween(450), label = "orbCore")

    val inf = rememberInfiniteTransition(label = "orbAnim")
    val orbit by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 1700 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )
    val breathe by inf.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breathe"
    )

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val center = Offset(cx, cy)
        val baseR = this.size.minDimension * 0.24f
        val energy = if (isListening) rmsLevel.coerceIn(0f, 1f)
        else if (isSpeaking) 0.45f + 0.25f * sin(breathe * 2f)
        else 0.1f + 0.08f * sin(breathe)

        // Outer ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(coreColor.copy(alpha = 0.22f + energy * 0.14f), Color.Transparent),
                center = center,
                radius = baseR * 2.2f
            ),
            radius = baseR * 2.2f,
            center = center
        )

        // 4 subtle concentric rings
        for (i in 1..4) {
            val ringR = baseR * (1.18f + i * 0.24f) + energy * (i * 5f)
            drawCircle(
                color = coreColor.copy(alpha = (0.14f - i * 0.025f).coerceAtLeast(0.03f)),
                radius = ringR,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // Orbiting progress arc (prominent when thinking/speaking)
        val arcRadius = baseR * 1.42f
        drawArc(
            color = coreColor.copy(alpha = if (isThinking) 0.9f else 0.45f),
            startAngle = orbit,
            sweepAngle = if (isThinking) 92f else 54f,
            useCenter = false,
            topLeft = Offset(cx - arcRadius, cy - arcRadius),
            size = Size(arcRadius * 2f, arcRadius * 2f),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Organic layered inner petals
        val rOuter = baseR * (1.06f + energy * 0.16f)
        val wobbleX = cos(breathe) * (4.dp.toPx() + energy * 5.dp.toPx())
        val wobbleY = sin(breathe * 1.3f) * (4.dp.toPx() + energy * 5.dp.toPx())
        drawCircle(
            color = coreColor.copy(alpha = 0.26f),
            radius = rOuter,
            center = Offset(cx - wobbleX * 0.7f, cy + wobbleY * 0.7f)
        )
        drawCircle(
            color = coreColor.copy(alpha = 0.34f),
            radius = baseR * (0.98f + energy * 0.12f),
            center = Offset(cx + wobbleX, cy - wobbleY * 0.5f)
        )

        // Glowing core sphere
        val coreR = baseR * (0.90f + energy * 0.1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFBE6),
                    coreColor.copy(alpha = 0.92f),
                    coreColor.copy(alpha = 0.40f)
                ),
                center = Offset(cx - coreR * 0.22f, cy - coreR * 0.22f),
                radius = coreR * 1.35f
            ),
            radius = coreR,
            center = center
        )
    }
}
