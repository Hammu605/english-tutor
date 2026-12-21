package com.hammu605.englishtutor.util.audio

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Dedicated Android SpeechRecognizer controller with generous silence windows
 * and partial-text recovery so user sentences never get cut off mid-thought.
 */
class SpeechRecognizerController(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null
    private var lastPartialCaptured = ""
    private val turnRmsHistory = mutableListOf<Float>()
    private var turnStartMs = 0L
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    @Suppress("DEPRECATION")
    private fun suppressStartBeepTemporarily() {
        try {
            audioManager.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, AudioManager.ADJUST_MUTE, 0)
            audioManager.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_MUTE, 0)
            audioManager.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
            mainHandler.postDelayed({
                try {
                    audioManager.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, AudioManager.ADJUST_UNMUTE, 0)
                    audioManager.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_UNMUTE, 0)
                    audioManager.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0)
                } catch (_: Exception) {}
            }, 480L)
        } catch (_: Exception) {}
    }

    private fun ensureRecognizer(): SpeechRecognizer {
        val existing = recognizer
        if (existing != null) {
            try { existing.cancel() } catch (_: Exception) {}
            return existing
        }
        return SpeechRecognizer.createSpeechRecognizer(context).also { recognizer = it }
    }

    fun start(
        languageCode: String = "en-IN",
        suppressBeep: Boolean = true,
        onListeningChanged: (Boolean) -> Unit,
        onRms: (Float) -> Unit,
        onPartial: (String) -> Unit,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onTurnEnvelope: ((List<Float>, Long) -> Unit)? = null
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition is not available on this device.")
            return
        }
        try {
            lastPartialCaptured = ""
            val rec = ensureRecognizer()
            rec.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onListeningChanged(true)
                    onPartial("")
                    lastPartialCaptured = ""
                    turnRmsHistory.clear()
                    turnStartMs = System.currentTimeMillis()
                }

                override fun onBeginningOfSpeech() {
                    turnStartMs = System.currentTimeMillis()
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val norm = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    if (turnRmsHistory.size < 180) turnRmsHistory.add(norm)
                    onRms(norm)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    onListeningChanged(false)
                    onRms(0f)
                }

                override fun onError(error: Int) {
                    onListeningChanged(false)
                    onRms(0f)
                    val recovered = lastPartialCaptured.trim()
                    lastPartialCaptured = ""
                    onPartial("")
                    if (recovered.length >= 2 && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        onResult(recovered)
                        return
                    }
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_NO_MATCH -> "Couldn't hear speech clearly. Try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                        SpeechRecognizer.ERROR_NETWORK -> "Network error during recognition."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is off."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy, retrying..."
                        SpeechRecognizer.ERROR_CLIENT -> "No speech detected."
                        else -> "Could not recognize speech. Please retry."
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    onListeningChanged(false)
                    onRms(0f)
                    val candidates = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val best = candidates.firstOrNull { it.isNotBlank() }.orEmpty()
                    val partial = lastPartialCaptured.trim()
                    val chosen = when {
                        best.isBlank() -> partial
                        partial.split(" ").size > best.split(" ").size + 1 -> partial
                        else -> best
                    }.trim()
                    lastPartialCaptured = ""
                    onPartial("")
                    if (chosen.isNotBlank()) {
                        val dur = (System.currentTimeMillis() - turnStartMs).coerceAtLeast(0L)
                        onTurnEnvelope?.invoke(turnRmsHistory.toList(), dur)
                        onResult(chosen)
                    } else {
                        onError("No speech detected.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (text.isNotBlank()) {
                        lastPartialCaptured = text
                        onPartial(text)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1150L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 850L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 600L)
            }
            if (suppressBeep) suppressStartBeepTemporarily()
            rec.startListening(intent)
        } catch (e: Exception) {
            onListeningChanged(false)
            onError(e.message ?: "Unable to start microphone.")
        }
    }

    fun stop() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    fun destroy() {
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }
}
