package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Real-time microphone RMS analyzer using AudioRecord.
 * Audio is analyzed strictly in memory and never recorded or uploaded.
 */
class AudioCaptureEngine {
    private var audioRecord: AudioRecord? = null
    private var readJob: Job? = null

    @Volatile
    private var latestDbfs: Double = -55.0

    @Volatile
    var isRunning: Boolean = false
        private set

    fun currentDbfs(): Double = latestDbfs

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope): Result<Unit> {
        stop()
        val sampleRate = 44100
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
        if (minBuf <= 0) {
            return Result.failure(IllegalStateException("AudioRecord buffer unavailable"))
        }
        val bufferSize = max(minBuf * 2, 4096)

        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                encoding,
                bufferSize
            )
        }.getOrElse { err ->
            return Result.failure(err)
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { record.release() }
            return Result.failure(IllegalStateException("Microphone not initialized"))
        }

        return runCatching {
            record.startRecording()
            audioRecord = record
            isRunning = true
            readJob = scope.launch(Dispatchers.IO) {
                val pcmBuffer = ShortArray(2048)
                while (isActive && isRunning) {
                    val read = try {
                        record.read(pcmBuffer, 0, pcmBuffer.size)
                    } catch (_: Throwable) {
                        break
                    }
                    if (read > 0) {
                        var sumSquares = 0.0
                        for (i in 0 until read) {
                            val normalized = pcmBuffer[i] / 32768.0
                            sumSquares += normalized * normalized
                        }
                        val rms = sqrt(sumSquares / read)
                        latestDbfs = 20.0 * log10(max(rms, 1e-6))
                    }
                }
            }
        }.onFailure {
            runCatching { record.release() }
            audioRecord = null
            isRunning = false
        }
    }

    fun stop() {
        isRunning = false
        readJob?.cancel()
        readJob = null
        val rec = audioRecord
        audioRecord = null
        if (rec != null) {
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
    }
}
