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
            // Fast 180ms startup like AntiGem live call (was 380ms)
            delay(180L)
            val sampleRate = 16000
            val chunkSamples = 640 // 40ms frames for instant barge-in response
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
                fun openRecorder(source: Int): AudioRecord? {
                    val r = AudioRecord(
                        source,
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        maxOf(minBuf * 2, chunkSamples * 4)
                    )
                    return if (r.state == AudioRecord.STATE_INITIALIZED) r else {
                        try { r.release() } catch (_: Exception) {}
                        null
                    }
                }
                recorder = openRecorder(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                    ?: openRecorder(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                    ?: openRecorder(MediaRecorder.AudioSource.MIC)
                if (recorder == null) return@launch

                if (AcousticEchoCanceler.isAvailable()) {
                    aec = AcousticEchoCanceler.create(recorder!!.audioSessionId)?.apply { enabled = true }
                }
                if (NoiseSuppressor.isAvailable()) {
                    ns = NoiseSuppressor.create(recorder!!.audioSessionId)?.apply { enabled = true }
                }
                if (AutomaticGainControl.isAvailable()) {
                    agc = AutomaticGainControl.create(recorder!!.audioSessionId)?.apply { enabled = true }
                }

                recorder!!.startRecording()
                val buf = ShortArray(chunkSamples)
                // Sensitive earpiece threshold so soft speech interrupts the tutor immediately
                val threshold = if (earpieceMode) 0.024f else 0.095f
                var hotFrames = 0
                var zeroFrames = 0
                var prevRms = 0.008f
                var switchedToFallback = false

                while (isActive && isSpeaking()) {
                    val read = recorder!!.read(buf, 0, chunkSamples)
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

                    // Some phones mute VOICE_COMMUNICATION during playback -> fallback to VOICE_RECOGNITION
                    if (rms < 0.0005f) {
                        zeroFrames++
                        if (zeroFrames >= 12 && !switchedToFallback) {
                            switchedToFallback = true
                            try { recorder?.stop(); recorder?.release() } catch (_: Exception) {}
                            recorder = openRecorder(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                                ?: openRecorder(MediaRecorder.AudioSource.MIC)
                            recorder?.startRecording()
                            zeroFrames = 0
                            continue
                        }
                    } else {
                        zeroFrames = 0
                    }

                    val crestFactor = (peakAbs / 32768.0f) / rms.coerceAtLeast(0.003f)
                    onRms((rms / 0.12f).coerceIn(0f, 1f))

                    val isSharpKnock = crestFactor > 8.5f && hotFrames == 0
                    prevRms = rms * 0.65f + prevRms * 0.35f

                    if (rms > threshold && !isSharpKnock) {
                        hotFrames++
                        // 2 frames (~80ms) of sustained speech stops TTS instantly!
                        if (hotFrames >= 2) {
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
