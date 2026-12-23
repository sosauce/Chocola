package com.sosauce.chocola.core.data.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.sosauce.chocola.core.domain.model.CuteTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.sqrt

const val WAVEFORM_SAMPLES = 100
private const val WORKERS = 4
private const val FRAMES_PER_SAMPLE = 2
private const val SAMPLE_STEP = 5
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
        val waveform = try {
            sampleWaveform(context, track.uri)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        waveform?.also { runCatching { writeWaveform(cacheFile, it) } }
    }

private fun readWaveform(file: File): FloatArray {
    val buffer = ByteBuffer.wrap(file.readBytes()).asFloatBuffer()
    return FloatArray(buffer.remaining()).also { buffer.get(it) }
}

private fun writeWaveform(file: File, waveform: FloatArray) {
    file.parentFile?.mkdirs()
    file.writeBytes(
        ByteBuffer.allocate(waveform.size * Float.SIZE_BYTES)
            .apply { asFloatBuffer().put(waveform) }
            .array()
    )
}

private suspend fun sampleWaveform(context: Context, uri: Uri): FloatArray? {
    val levels = FloatArray(WAVEFORM_SAMPLES)

    coroutineScope {
        repeat(WORKERS) { worker ->
            launch {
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

                    val codec = MediaCodec.createDecoderByType(
                        format.getString(MediaFormat.KEY_MIME)!!
                    )
                    try {
                        codec.configure(format, null, null, 0)
                        codec.start()
                        for (i in worker until WAVEFORM_SAMPLES step WORKERS) {
                            ensureActive()
                            extractor.seekTo(
                                durationUs * i / WAVEFORM_SAMPLES,
                                MediaExtractor.SEEK_TO_CLOSEST_SYNC
                            )
                            codec.flush()
                            levels[i] = decodeLevel(extractor, codec)
                        }
                    } finally {
                        codec.release()
                    }
                } finally {
                    extractor.release()
                }
            }
        }
    }

    val loudest = levels.max()
    return if (loudest > 0f) FloatArray(levels.size) { levels[it] / loudest } else null
}

private fun decodeLevel(extractor: MediaExtractor, codec: MediaCodec): Float {
    val info = MediaCodec.BufferInfo()
    var sumOfSquares = 0.0
    var sampleCount = 0
    var frames = 0
    var inputDone = false
    var attempts = 0

    while (frames < FRAMES_PER_SAMPLE && attempts++ < MAX_DECODE_ATTEMPTS) {
        // fill every free input buffer without waiting
        while (!inputDone) {
            val inIndex = codec.dequeueInputBuffer(0)
            if (inIndex < 0) break
            val size = extractor.readSampleData(codec.getInputBuffer(inIndex)!!, 0)
            if (size < 0) {
                codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                inputDone = true
            } else {
                codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                extractor.advance()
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
                for (j in 0 until samples.limit() step SAMPLE_STEP) {
                    val sample = samples.get(j)
                    sumOfSquares += sample * sample
                    sampleCount++
                }
            } else {
                val samples = output.asShortBuffer()
                for (j in 0 until samples.limit() step SAMPLE_STEP) {
                    val sample = samples.get(j) / Short.MAX_VALUE.toFloat()
                    sumOfSquares += sample * sample
                    sampleCount++
                }
            }
            frames++
        }
        codec.releaseOutputBuffer(outIndex, false)
        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
    }

    return if (sampleCount > 0) sqrt(sumOfSquares / sampleCount).toFloat() else 0f
}
