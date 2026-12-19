package com.hammu605.englishtutor.util

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.hammu605.englishtutor.data.AppSettings
import com.hammu605.englishtutor.data.VoiceProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class SpeechHelper(private val context: Context) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var ttsReady = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
                ttsReady = true
            }
        }
    }

    fun speak(text: String, speed: Float = 1.0f) {
        if (!ttsReady || text.isBlank()) return
        stopSpeaking()
        tts?.setSpeechRate(speed.coerceIn(0.6f, 1.5f))
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tutor_${System.currentTimeMillis()}")
    }

    fun speak(text: String, settings: AppSettings) {
        if (text.isBlank()) return
        val provider = settings.voiceProvider
        val key = settings.voiceApiKey.ifBlank {
            if (provider == VoiceProvider.OPENAI_TTS) settings.apiKey else ""
        }
        if (provider == VoiceProvider.ANDROID_TTS || key.isBlank()) {
            speak(text, settings.voiceSpeed)
            return
        }
        stopSpeaking()
        _isSpeaking.value = true
        scope.launch {
            val audioFile = fetchCloudVoice(text, settings, key)
            if (audioFile != null && audioFile.exists() && audioFile.length() > 100L) {
                playAudioFile(audioFile)
            } else {
                // Smooth fallback to Android TTS if cloud voice fails
                speak(text, settings.voiceSpeed)
            }
        }
    }

    private suspend fun fetchCloudVoice(
        text: String,
        settings: AppSettings,
        apiKey: String
    ): File? = withContext(Dispatchers.IO) {
        try {
            val outFile = File(context.cacheDir, "tutor_tts_${System.currentTimeMillis()}.mp3")
            val (endpoint, bodyJson, headers) = when (settings.voiceProvider) {
                VoiceProvider.FISH_AUDIO -> {
                    val body = JSONObject().apply {
                        put("text", text)
                        put("format", "mp3")
                        put("mp3_bitrate", 128)
                        if (settings.voiceId.isNotBlank()) put("reference_id", settings.voiceId.trim())
                    }
                    Triple(
                        "https://api.fish.audio/v1/tts",
                        body,
                        mapOf("Authorization" to "Bearer ${apiKey.trim()}")
                    )
                }
                VoiceProvider.ELEVENLABS -> {
                    val voiceId = settings.voiceId.trim().ifBlank { "EXAVITQu4vr4xnSDxMaL" }
                    val body = JSONObject().apply {
                        put("text", text)
                        put("model_id", "eleven_multilingual_v2")
                    }
                    Triple(
                        "https://api.elevenlabs.io/v1/text-to-speech/$voiceId",
                        body,
                        mapOf("xi-api-key" to apiKey.trim(), "Accept" to "audio/mpeg")
                    )
                }
                VoiceProvider.OPENAI_TTS -> {
                    val voice = settings.voiceId.trim().ifBlank { "alloy" }
                    val body = JSONObject().apply {
                        put("model", "tts-1")
                        put("voice", voice)
                        put("input", text)
                        put("speed", settings.voiceSpeed.coerceIn(0.5f, 1.5f))
                    }
                    Triple(
                        "https://api.openai.com/v1/audio/speech",
                        body,
                        mapOf("Authorization" to "Bearer ${apiKey.trim()}")
                    )
                }
                VoiceProvider.CUSTOM_TTS -> {
                    val url = settings.customVoiceUrl.trim()
                    if (url.isBlank()) return@withContext null
                    val body = JSONObject().apply {
                        put("text", text)
                        put("input", text)
                        put("format", "mp3")
                        if (settings.voiceId.isNotBlank()) put("voice", settings.voiceId.trim())
                    }
                    Triple(
                        url,
                        body,
                        mapOf("Authorization" to "Bearer ${apiKey.trim()}")
                    )
                }
                VoiceProvider.ANDROID_TTS -> return@withContext null
            }

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            OutputStreamWriter(conn.outputStream).use { it.write(bodyJson.toString()) }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                }
                outFile
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun playAudioFile(file: File) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _isSpeaking.value = false
                    file.delete()
                }
                setOnErrorListener { _, _, _ ->
                    _isSpeaking.value = false
                    file.delete()
                    true
                }
                prepare()
                start()
            }
        } catch (_: Exception) {
            _isSpeaking.value = false
            file.delete()
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
            mediaPlayer = null
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun startListening(
        languageCode: String = "en-IN",
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition is not available on this device.")
            return
        }
        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _partialText.value = ""
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_NO_MATCH -> "Couldn't hear speech clearly. Try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                        SpeechRecognizer.ERROR_NETWORK -> "Network error during recognition."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is off."
                        else -> "Could not recognize speech. Please retry."
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    _partialText.value = ""
                    if (text.isNotBlank()) onResult(text)
                    else onError("No speech detected.")
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    _partialText.value = text
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            onError(e.message ?: "Unable to start microphone.")
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
            stopSpeaking()
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }
}
