package com.sosauce.chocola.core.data.audio

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import androidx.media3.extractor.metadata.id3.InternalFrame
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment
import java.nio.ByteBuffer
import kotlin.math.min
import kotlin.math.pow

@UnstableApi
class ReplayGainProcessor : BaseAudioProcessor() {

    @Volatile
    var enabled = false

    @Volatile
    private var trackGain = 1f

    fun onTrackFormat(format: Format) {
        trackGain = format.replayGain() ?: 1f
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat =
        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioFormat.NOT_SET
        }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val gain = if (enabled) trackGain else 1f
        val output = replaceOutputBuffer(inputBuffer.remaining())
        when {
            gain == 1f -> output.put(inputBuffer)
            inputAudioFormat.encoding == C.ENCODING_PCM_16BIT -> while (inputBuffer.hasRemaining()) {
                val sample = (inputBuffer.getShort() * gain).coerceIn(-32768f, 32767f)
                output.putShort(sample.toInt().toShort())
            }

            else -> while (inputBuffer.hasRemaining()) {
                output.putFloat((inputBuffer.getFloat() * gain).coerceIn(-1f, 1f))
            }
        }
        output.flip()
    }
}

@UnstableApi
class ReplayGainRenderersFactory(
    context: Context,
    private val processor: ReplayGainProcessor
) : DefaultRenderersFactory(context) {

    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean
    ): AudioSink {
        val sink = DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
            .setAudioProcessors(arrayOf(processor))
            .build()

        return object : ForwardingAudioSink(sink) {
            override fun configure(audioSinkConfig: AudioSink.AudioSinkConfig) {
                processor.onTrackFormat(audioSinkConfig.format)
                super.configure(audioSinkConfig)
            }
        }
    }
}

@UnstableApi
private fun Format.replayGain(): Float? {
    val tags = buildMap {
        val metadata = metadata ?: return null
        for (i in 0 until metadata.length()) {
            when (val entry = metadata[i]) {
                is VorbisComment -> put(entry.key.lowercase(), entry.value)
                is InternalFrame -> put(entry.description.lowercase(), entry.text)
                is TextInformationFrame -> if (entry.id == "TXXX") {
                    entry.description?.let {
                        put(
                            it.lowercase(),
                            entry.values.firstOrNull().orEmpty()
                        )
                    }
                }
            }
        }
    }

    val gainDb = tags["replaygain_track_gain"]?.toDecibels()
        ?: tags["r128_track_gain"]?.trim()?.toIntOrNull()?.let { it / 256f + R128_TO_REPLAYGAIN_DB }
        ?: return null
    val gain = 10f.pow(gainDb / 20f)
    val peak = tags["replaygain_track_peak"]?.trim()?.replace(',', '.')?.toFloatOrNull()

    return if (peak != null && peak > 0f) min(gain, 1f / peak) else gain
}

private fun String.toDecibels(): Float? =
    lowercase().replace(',', '.').removeSuffix("db").trim().toFloatOrNull()

private const val R128_TO_REPLAYGAIN_DB = 5f
