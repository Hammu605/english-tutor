package com.hammu605.englishtutor.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hammu605.englishtutor.ui.theme.MintAccent
import com.hammu605.englishtutor.ui.theme.PurpleDim
import com.hammu605.englishtutor.ui.theme.PurplePrimary
import kotlin.math.sin

@Composable
fun AudioWaveformBars(
    isActive: Boolean,
    rmsLevel: Float = 0.4f,
    barColor: Color = PurplePrimary,
    barCount: Int = 9,
    maxHeight: Dp = 36.dp
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(barCount) { index ->
            val factor = if (isActive) {
                val wave = (sin(phase + index * 0.7f) + 1f) / 2f
                (0.22f + wave * (0.45f + rmsLevel * 0.35f)).coerceIn(0.18f, 1f)
            } else {
                0.18f
            }
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(maxHeight * factor)
                    .background(barColor, RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
fun GlowingTutorOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    size: Dp = 150.dp,
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening || isSpeaking) 1.18f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val accent = if (isListening) MintAccent else PurplePrimary

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .scale(pulse)
                .alpha(if (isListening || isSpeaking) 0.35f else 0.18f)
                .background(
                    Brush.radialGradient(listOf(accent, Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(size * 0.72f)
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.85f),
                            PurpleDim
                        )
                    ),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
