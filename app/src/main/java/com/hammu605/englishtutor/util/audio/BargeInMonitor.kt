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
                val threshold = if (earpieceMode) 0.068f else 0.145f
                var hotFrames = 0
                var prevRms = 0.01f

                while (isActive && isSpeaking()) {
                    val read = recorder.read(buf, 0, chunkSamples)
                    if (read <= 0) continue
                    var sq = 0.0
                    var peakAbs = 0
                    for (i in 0 until read) {
                        val s = buf[i].toInt()
                        val absS = if (s < 0) -s else s
                        if (absS > peakAbs) peakAbs = absS
                        sq += s.toDouble() * s.toDouble()
                    }
                    val rms = (sqrt(sq / read) / 32768.0).toFloat()
                    val crestFactor = (peakAbs / 32768.0f) / rms.coerceAtLeast(0.005f)
                    onRms((rms / 0.16f).coerceIn(0f, 1f))

                    // Reject sharp knocks / table taps / clatter (high crest factor or sudden huge jump)
                    val isSharpKnock = crestFactor > 5.2f || (rms > prevRms * 5.0f && hotFrames == 0)
                    prevRms = rms * 0.6f + prevRms * 0.4f

                    if (rms > threshold && !isSharpKnock) {
                        hotFrames++
                        // Require ~320ms of sustained voice-like audio before interrupting AI
                        if (hotFrames >= 4) {
                            withContext(Dispatchers.Main) {
                                if (isSpeaking()) onInterrupt()
                            }
                            break
                        }
                    } else if (hotFrames > 0) {
                        hotFrames = (hotFrames - 1).coerceAtLeast(0)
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
