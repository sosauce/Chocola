package com.sosauce.chocola.core.data.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.sosauce.chocola.core.domain.model.CuteTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

const val WAVEFORM_SAMPLES = 100
private const val FRAMES_PER_SAMPLE = 3
private const val MAX_DECODE_ATTEMPTS = 50
private const val CODEC_TIMEOUT_US = 10_000L

suspend fun loadWaveform(context: Context, track: CuteTrack): FloatArray? =
    withContext(Dispatchers.IO) {
        val cacheFile = File(
            File(context.cacheDir, "waveforms"),
            "${track.uri.toString().hashCode()}_${track.mediaId}"
        )
        if (cacheFile.exists()) {
            return@withContext runCatching { readWaveform(cacheFile) }.getOrNull()
        }
        runCatching { sampleWaveform(context, track.uri) }
            .getOrNull()
            ?.also { waveform ->
                cacheFile.parentFile?.mkdirs()
                cacheFile.writeBytes(
                    ByteBuffer.allocate(waveform.size * Float.SIZE_BYTES)
                        .apply { asFloatBuffer().put(waveform) }
                        .array()
                )
            }
    }

private fun readWaveform(file: File): FloatArray {
    val buffer = ByteBuffer.wrap(file.readBytes()).asFloatBuffer()
    return FloatArray(buffer.remaining()).also { buffer.get(it) }
}

private suspend fun sampleWaveform(context: Context, uri: Uri): FloatArray? {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(context, uri, null)
        val trackIndex = (0 until extractor.trackCount).first {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)
                ?.startsWith("audio/") == true
        }
        val format = extractor.getTrackFormat(trackIndex)
        val durationUs = format.getLong(MediaFormat.KEY_DURATION)
        extractor.selectTrack(trackIndex)

        val codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
        try {
            codec.configure(format, null, null, 0)
            codec.start()
            val levels = FloatArray(WAVEFORM_SAMPLES)
            for (i in levels.indices) {
                currentCoroutineContext().ensureActive()
                extractor.seekTo(
                    durationUs * i / WAVEFORM_SAMPLES,
                    MediaExtractor.SEEK_TO_CLOSEST_SYNC
                )
                codec.flush()
                levels[i] = decodeLevel(extractor, codec)
            }
            val loudest = levels.max()
            return if (loudest > 0f) FloatArray(levels.size) { levels[it] / loudest } else null
        } finally {
            codec.release()
        }
    } finally {
        extractor.release()
    }
}

private fun decodeLevel(extractor: MediaExtractor, codec: MediaCodec): Float {
    val info = MediaCodec.BufferInfo()
    var sumOfSquares = 0.0
    var sampleCount = 0
    var frames = 0
    var inputDone = false
    var attempts = 0

    while (frames < FRAMES_PER_SAMPLE && attempts++ < MAX_DECODE_ATTEMPTS) {
        if (!inputDone) {
            val inIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
            if (inIndex >= 0) {
                val size = extractor.readSampleData(codec.getInputBuffer(inIndex)!!, 0)
                if (size < 0) {
                    codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    inputDone = true
                } else {
                    codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                    extractor.advance()
                }
            }
        }

        val outIndex = codec.dequeueOutputBuffer(info, CODEC_TIMEOUT_US)
        if (outIndex < 0) continue

        if (info.size > 0) {
            val output = codec.getOutputBuffer(outIndex)!!.order(ByteOrder.nativeOrder())
            val isFloat = codec.outputFormat.run {
                containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                        getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
            }
            if (isFloat) {
                val samples = output.asFloatBuffer()
                while (samples.hasRemaining()) {
                    val sample = samples.get()
                    sumOfSquares += sample * sample
                }
                sampleCount += samples.limit()
            } else {
                val samples = output.asShortBuffer()
                while (samples.hasRemaining()) {
                    val sample = samples.get() / Short.MAX_VALUE.toFloat()
                    sumOfSquares += sample * sample
                }
                sampleCount += samples.limit()
            }
            frames++
        }
        codec.releaseOutputBuffer(outIndex, false)
        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
    }

    return if (sampleCount > 0) sqrt(sumOfSquares / sampleCount).toFloat() else 0f
}
