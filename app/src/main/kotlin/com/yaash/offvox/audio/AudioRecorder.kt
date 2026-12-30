package com.yaash.offvox.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Captures 16 kHz mono PCM16 audio via [AudioRecord] and converts frames to
 * normalized float32 samples in [-1.0, 1.0] for TinyASR.
 *
 * Audio stays strictly in transient memory and is never persisted or transmitted.
 */
class AudioRecorder(
    private val sampleRateHz: Int = SAMPLE_RATE_HZ,
    private val chunkSamples: Int = DEFAULT_CHUNK_SAMPLES,
    private val onAudioChunk: (samples: FloatArray, count: Int, rmsLevel: Float) -> Unit,
    private val onError: (String) -> Unit
) {
    private val isRecording = AtomicBoolean(false)
    private var workerThread: Thread? = null
    private var audioRecord: AudioRecord? = null

    fun isActive(): Boolean = isRecording.get()

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (!isRecording.compareAndSet(false, true)) return true

        val minBufBytes = AudioRecord.getMinBufferSize(
            sampleRateHz,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufBytes == AudioRecord.ERROR || minBufBytes == AudioRecord.ERROR_BAD_VALUE) {
            isRecording.set(false)
            onError("Microphone does not support 16 kHz mono capture")
            return false
        }

        val bufferSizeBytes = maxOf(minBufBytes * 2, chunkSamples * 2 * 4)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRateHz,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSizeBytes
            )
        } catch (e: SecurityException) {
            isRecording.set(false)
            onError("Microphone permission denied")
            return false
        } catch (e: Exception) {
            isRecording.set(false)
            onError("Failed to initialize microphone: ${e.message}")
            return false
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            isRecording.set(false)
            onError("Microphone failed to initialize")
            return false
        }

        try {
            recorder.startRecording()
        } catch (e: Exception) {
            recorder.release()
            isRecording.set(false)
            onError("Failed to start microphone: ${e.message}")
            return false
        }

        audioRecord = recorder
        val thread = Thread({
            val pcm16 = ShortArray(chunkSamples)
            val floatBuf = FloatArray(chunkSamples)
            try {
                while (isRecording.get()) {
                    val read = recorder.read(pcm16, 0, pcm16.size)
                    if (read > 0) {
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val v = pcm16[i] / 32768.0f
                            floatBuf[i] = v
                            sumSq += (v * v)
                        }
                        val rms = sqrt(sumSq / read).toFloat().coerceIn(0f, 1f)
                        onAudioChunk(floatBuf.copyOf(read), read, rms)
                    } else if (read < 0) {
                        if (isRecording.get()) {
                            onError("Audio read error ($read)")
                        }
                        break
                    }
                }
            } finally {
                runCatching {
                    if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        recorder.stop()
                    }
                }
                runCatching { recorder.release() }
                if (audioRecord === recorder) {
                    audioRecord = null
                }
            }
        }, "OffVoxAudioCapture")
        thread.priority = Thread.MAX_PRIORITY - 1
        workerThread = thread
        thread.start()
        return true
    }

    fun stop() {
        isRecording.set(false)
        val rec = audioRecord
        if (rec != null) {
            runCatching {
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
            }
        }
        workerThread?.let { t ->
            if (t !== Thread.currentThread()) {
                runCatching { t.join(500) }
            }
        }
        workerThread = null
    }

    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        // 160 ms frames (2,560 samples) balance responsiveness and low overhead
        const val DEFAULT_CHUNK_SAMPLES = 2_560
    }
}
