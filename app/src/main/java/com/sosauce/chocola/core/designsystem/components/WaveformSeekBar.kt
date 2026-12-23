package com.sosauce.chocola.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.sosauce.chocola.core.data.audio.WAVEFORM_SAMPLES
import com.sosauce.chocola.core.data.audio.loadWaveform
import com.sosauce.chocola.core.domain.model.CuteTrack
import kotlinx.coroutines.async

private const val PLACEHOLDER_LEVEL = 0.15f
private const val BAR_FILL_RATIO = 0.6f

@Composable
fun WaveformSeekBar(
    track: CuteTrack,
    progress: () -> Float,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnSeekFinished by rememberUpdatedState(onSeekFinished)
    val playedColor = MaterialTheme.colorScheme.primary
    val unplayedColor = MaterialTheme.colorScheme.secondaryContainer

    var levels by remember { mutableStateOf<FloatArray?>(null) }
    val reveal = remember { Animatable(0f) }

    LaunchedEffect(track.uri, track.durationMillis) {
        val newLevels = async { loadWaveform(context, track) }
        reveal.animateTo(0f, tween(600))
        levels = newLevels.await()
        if (levels != null) reveal.animateTo(1f, tween(600))
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(progress(), 0f..1f)
                setProgress { target ->
                    currentOnSeek(target.coerceIn(0f, 1f))
                    currentOnSeekFinished()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnSeek((offset.x / size.width).coerceIn(0f, 1f))
                    currentOnSeekFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { currentOnSeek((it.x / size.width).coerceIn(0f, 1f)) },
                    onDragEnd = { currentOnSeekFinished() },
                    onDragCancel = { currentOnSeekFinished() },
                    onHorizontalDrag = { change, _ ->
                        currentOnSeek((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                )
            }
    ) {
        val slotWidth = size.width / WAVEFORM_SAMPLES
        val barWidth = slotWidth * BAR_FILL_RATIO
        val maxBarHeight = size.height - barWidth
        val drawBars = { color: Color ->
            for (i in 0 until WAVEFORM_SAMPLES) {
                val level =
                    lerp(PLACEHOLDER_LEVEL, levels?.getOrNull(i) ?: PLACEHOLDER_LEVEL, reveal.value)
                val halfHeight = maxBarHeight * level / 2
                val x = slotWidth * (i + 0.5f)
                drawLine(
                    color = color,
                    start = Offset(x, center.y - halfHeight),
                    end = Offset(x, center.y + halfHeight),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round
                )
            }
        }

        drawBars(unplayedColor)
        clipRect(right = size.width * progress()) { drawBars(playedColor) }
    }
}
