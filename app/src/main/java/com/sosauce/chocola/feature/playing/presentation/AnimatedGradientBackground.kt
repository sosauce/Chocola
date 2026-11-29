package com.sosauce.chocola.feature.playing.presentation

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * A gradient from [color] to the theme surface whose axis rotates and drifts on a loop, and which glides to
 * a new colour when the track changes. Ported from SimpMusic's fullscreen-lyrics background; the
 * pixel offsets there were tuned for ~1080px wide screens, so they are scaled by the real width.
 */
@Composable
fun AnimatedGradientBackground(
    color: Color,
    modifier: Modifier = Modifier,
) {
    // Keep the cover's hue visible while retaining contrast with the current theme's controls.
    val surface = MaterialTheme.colorScheme.surface
    val base = lerp(surface, color, 0.4f)

    val start = remember { Animatable(base) }
    val mid1 = remember { Animatable(base.copy(alpha = 0.95f)) }
    val mid2 = remember { Animatable(base.copy(alpha = 0.85f)) }

    LaunchedEffect(base) {
        val spec = tween<Color>(durationMillis = 1200, easing = FastOutSlowInEasing)
        launch { start.animateTo(base, spec) }
        launch { mid1.animateTo(base.copy(alpha = 0.95f), spec) }
        launch { mid2.animateTo(base.copy(alpha = 0.85f), spec) }
    }

    val transition = rememberInfiniteTransition(label = "lyricsGradient")
    val angle by transition.animateFloat(
        initialValue = -45f,
        targetValue = 45f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyricsGradientAngle",
    )
    val offsetX by transition.animateFloat(
        initialValue = -1500f,
        targetValue = 1500f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyricsGradientOffsetX",
    )
    val offsetY by transition.animateFloat(
        initialValue = -1000f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyricsGradientOffsetY",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            // Use an opaque base beneath the translucent gradient stops.
            .background(surface)
            .drawBehind {
                val scale = size.width / REFERENCE_WIDTH_PX
                val radians = angle * PI.toFloat() / 180f
                val opposite = (angle + 180f) * PI.toFloat() / 180f
                val brush = Brush.linearGradient(
                    colors = listOf(
                        start.value,
                        mid1.value,
                        mid2.value,
                        surface.copy(alpha = 0.9f),
                        surface,
                    ),
                    start = Offset(
                        x = (offsetX + cos(radians) * 800f) * scale,
                        y = (offsetY + sin(radians) * 800f) * scale,
                    ),
                    end = Offset(
                        x = (offsetX + 2500f + cos(opposite) * 800f) * scale,
                        y = (offsetY + 2500f + sin(opposite) * 800f) * scale,
                    ),
                )
                drawRect(brush)
            },
    )
}

private const val REFERENCE_WIDTH_PX = 1080f
