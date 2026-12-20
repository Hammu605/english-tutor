package com.hammu605.englishtutor.util.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Full-duplex barge-in detector (Gemini Live style).
 * Uses VOICE_COMMUNICATION + hardware AcousticEchoCanceler so the user can interrupt mid-sentence.
 */
class BargeInMonitor(private val scope: CoroutineScope) {
    private var job: Job? = null

    @SuppressLint("MissingPermission")
    fun start(
        earpieceMode: Boolean,
        isSpeaking: () -> Boolean,
        onRms: (Float) -> Unit,
        onArmedChanged: (Boolean) -> Unit,
        onInterrupt: () -> Unit
    ) {
        stop(onArmedChanged)
        onArmedChanged(true)
        job = scope.launch(Dispatchers.IO) {
            delay(380L)
            val sampleRate = 16000
            val chunkSamples = 1280
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                onArmedChanged(false)
                return@launch
            }

            var recorder: AudioRecord? = null
            var aec: AcousticEchoCanceler? = null
            var ns: NoiseSuppressor? = null
            var agc: AutomaticGainControl? = null
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBuf * 2, chunkSamples * 4)
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) return@launch

                if (AcousticEchoCanceler.isAvailable()) {
                    aec = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true }
                }
                if (NoiseSuppressor.isAvailable()) {
                    ns = NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
                }
                if (AutomaticGainControl.isAvailable()) {
                    agc = AutomaticGainControl.create(recorder.audioSessionId)?.apply { enabled = true }
                }

                recorder.startRecording()
                val buf = ShortArray(chunkSamples)
                val threshold = if (earpieceMode) 0.048f else 0.11f
                var hotFrames = 0

                while (isActive && isSpeaking()) {
                    val read = recorder.read(buf, 0, chunkSamples)
                    if (read <= 0) continue
                    var sq = 0.0
                    for (i in 0 until read) {
                        val s = buf[i].toDouble()
                        sq += s * s
                    }
                    val rms = (sqrt(sq / read) / 32768.0).toFloat()
                    onRms((rms / 0.15f).coerceIn(0f, 1f))

                    if (rms > threshold) {
                        hotFrames++
                        if (hotFrames >= 3) {
                            withContext(Dispatchers.Main) {
                                if (isSpeaking()) onInterrupt()
                            }
                            break
                        }
                    } else if (hotFrames > 0) {
                        hotFrames--
                    }
                }
            } catch (_: Exception) {
            } finally {
                try {
                    aec?.release()
                    ns?.release()
                    agc?.release()
                    recorder?.stop()
                    recorder?.release()
                } catch (_: Exception) {
                }
                onArmedChanged(false)
            }
        }
    }

    fun stop(onArmedChanged: ((Boolean) -> Unit)? = null) {
        job?.cancel()
        job = null
        onArmedChanged?.invoke(false)
    }
}
