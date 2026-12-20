package com.hammu605.englishtutor.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.hammu605.englishtutor.data.AppSettings
import com.hammu605.englishtutor.data.FishVoicePreset
import com.hammu605.englishtutor.data.VoiceProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.sqrt

class SpeechHelper(private val context: Context) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var ttsReady = false
    private var pendingDoneCallback: (() -> Unit)? = null
    private var bargeInJob: Job? = null
    private var lastPartialCaptured = ""
    private var lastListeningActive = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking

    private val _isBargeInArmed = MutableStateFlow(false)
    val isBargeInArmed: StateFlow<Boolean> = _isBargeInArmed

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
                        stopBargeInMonitor()
                        _isSpeaking.value = false
                        val cb = pendingDoneCallback
                        pendingDoneCallback = null
                        if (cb != null) scope.launch { cb() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        stopBargeInMonitor()
                        _isSpeaking.value = false
                        pendingDoneCallback = null
                    }
                })
                ttsReady = true
            }
        }
    }

    private fun buildAudioAttributes(earpieceMode: Boolean): AudioAttributes {
        return AudioAttributes.Builder()
            .setUsage(
                if (earpieceMode) AudioAttributes.USAGE_VOICE_COMMUNICATION
                else AudioAttributes.USAGE_MEDIA
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    fun speak(
        text: String,
        speed: Float = 1.0f,
        earpieceMode: Boolean = false,
        onDone: (() -> Unit)? = null
    ) {
        if (!ttsReady || text.isBlank()) {
            onDone?.invoke()
            return
        }
        stopSpeaking()
        pendingDoneCallback = onDone
        tts?.setAudioAttributes(buildAudioAttributes(earpieceMode))
        tts?.setSpeechRate(speed.coerceIn(0.6f, 1.5f))
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tutor_${System.currentTimeMillis()}")
    }

    fun speak(
        text: String,
        settings: AppSettings,
        earpieceMode: Boolean = false,
        onError: ((String) -> Unit)? = null,
        onDone: (() -> Unit)? = null
    ) {
        if (text.isBlank()) {
            onDone?.invoke()
            return
        }
        val provider = settings.voiceProvider
        val key = settings.voiceApiKey.ifBlank {
            if (provider == VoiceProvider.OPENAI_TTS) settings.apiKey else ""
        }
        if (provider == VoiceProvider.ANDROID_TTS || key.isBlank()) {
            speak(text, settings.voiceSpeed, earpieceMode, onDone)
            return
        }
        stopSpeaking()
        _isSpeaking.value = true
        scope.launch {
            val (audioFile, errMsg) = fetchCloudVoice(text, settings, key)
            if (audioFile != null && audioFile.exists() && audioFile.length() > 100L) {
                playAudioFile(audioFile, earpieceMode, onDone)
            } else {
                if (errMsg != null) onError?.invoke(errMsg)
                speak(text, settings.voiceSpeed, earpieceMode, onDone)
            }
        }
    }

    fun testVoice(
        settings: AppSettings,
        onResult: (Boolean, String) -> Unit
    ) {
        val sample = "Hello! Your voice tutor is connected and ready to practice English with you."
        val key = settings.voiceApiKey.ifBlank {
            if (settings.voiceProvider == VoiceProvider.OPENAI_TTS) settings.apiKey else ""
        }
        if (settings.voiceProvider == VoiceProvider.ANDROID_TTS) {
            speak(sample, settings.voiceSpeed)
            onResult(true, "Playing Android built-in TTS.")
            return
        }
        if (key.isBlank()) {
            onResult(false, "Please enter an API key first.")
            return
        }
        scope.launch {
            val (audioFile, errMsg) = fetchCloudVoice(sample, settings, key)
            if (audioFile != null && audioFile.exists() && audioFile.length() > 100L) {
                playAudioFile(audioFile, earpieceMode = false, onDone = null)
                val modelLabel = if (settings.voiceProvider == VoiceProvider.FISH_AUDIO)
                    " (${settings.voiceModel.ifBlank { "s3-pro-free" }})" else ""
                onResult(true, "Success! Playing ${settings.voiceProvider.label}$modelLabel audio.")
            } else {
                onResult(false, errMsg ?: "Voice API failed with unknown error.")
            }
        }
    }

    suspend fun fetchFishAudioVoices(apiKey: String): Result<List<FishVoicePreset>> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter Fish Audio API key first."))
            }
            try {
                val url = URL("https://api.fish.audio/model?page_size=20&sort_by=score")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 15000
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    val body = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                    val items = JSONObject(body).optJSONArray("items")
                    val list = mutableListOf<FishVoicePreset>()
                    if (items != null) {
                        for (i in 0 until items.length()) {
                            val obj = items.optJSONObject(i) ?: continue
                            val id = obj.optString("_id").ifBlank { obj.optString("id") }
                            val title = obj.optString("title", "Voice ${i + 1}")
                            if (id.isNotBlank()) list.add(FishVoicePreset(id, title))
                        }
                    }
                    Result.success(list)
                } else {
                    val errText = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(180)
                    Result.failure(Exception("HTTP $code: ${errText.ifBlank { "Could not load voices" }}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private suspend fun fetchCloudVoice(
        text: String,
        settings: AppSettings,
        apiKey: String
    ): Pair<File?, String?> = withContext(Dispatchers.IO) {
        try {
            val outFile = File(context.cacheDir, "tutor_tts_${System.currentTimeMillis()}.mp3")
            val (endpoint, bodyJson, headers) = when (settings.voiceProvider) {
                VoiceProvider.FISH_AUDIO -> {
                    val modelName = settings.voiceModel.trim().ifBlank { "s3-pro-free" }
                    val body = JSONObject().apply {
                        put("text", text)
                        put("format", "mp3")
                        put("mp3_bitrate", 96) // lower bitrate = faster streaming in live calls
                        if (settings.voiceId.isNotBlank()) put("reference_id", settings.voiceId.trim())
                    }
                    Triple(
                        "https://api.fish.audio/v1/tts",
                        body,
                        mapOf(
                            "Authorization" to "Bearer ${apiKey.trim()}",
                            "model" to modelName
                        )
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
                    if (url.isBlank()) return@withContext null to "Custom Voice URL is empty."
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
                VoiceProvider.ANDROID_TTS -> return@withContext null to null
            }

            var conn: HttpURLConnection? = null
            try {
                conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 20000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    headers.forEach { (k, v) -> setRequestProperty(k, v) }
                }
                OutputStreamWriter(conn.outputStream).use { it.write(bodyJson.toString()) }
                val code = conn.responseCode
                if (code in 200..299) {
                    conn.inputStream.use { input ->
                        FileOutputStream(outFile).use { output -> input.copyTo(output) }
                    }
                    if (outFile.length() > 100L) outFile to null
                    else null to "Received empty audio response from server."
                } else {
                    val errBody = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(200)
                    null to "API Error HTTP $code: ${errBody.ifBlank { conn.responseMessage ?: "Request rejected" }}"
                }
            } finally {
                try { conn?.disconnect() } catch (_: Exception) {}
            }
        } catch (e: Exception) {
            null to "Network error: ${e.message ?: "Unable to connect"}"
        }
    }

    private fun playAudioFile(
        file: File,
        earpieceMode: Boolean,
        onDone: (() -> Unit)?
    ) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(buildAudioAttributes(earpieceMode))
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stopBargeInMonitor()
                    _isSpeaking.value = false
                    file.delete()
                    if (onDone != null) scope.launch { onDone() }
                }
                setOnErrorListener { _, _, _ ->
                    stopBargeInMonitor()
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
        stopBargeInMonitor()
        pendingDoneCallback = null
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

    /**
     * Full-duplex barge-in detector (Gemini Live style).
     * Listens using VOICE_COMMUNICATION + hardware AcousticEchoCanceler while AI speaks,
     * and interrupts playback instantly when the user starts talking.
     */
    @SuppressLint("MissingPermission")
    fun startBargeInMonitor(
        earpieceMode: Boolean,
        onInterrupt: () -> Unit
    ) {
        stopBargeInMonitor()
        _isBargeInArmed.value = true
        bargeInJob = scope.launch(Dispatchers.IO) {
            // Brief settle delay so initial speaker pop doesn't trigger self-interrupt
            delay(380L)
            val sampleRate = 16000
            val chunkSamples = 1280 // 80ms
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@launch

            var recorder: AudioRecord? = null
            var aec: AcousticEchoCanceler? = null
            var ns: NoiseSuppressor? = null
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

                recorder.startRecording()
                val buf = ShortArray(chunkSamples)
                // Tighter threshold in earpiece mode (virtually no bleed); slightly higher on speaker
                val threshold = if (earpieceMode) 0.048f else 0.11f
                var hotFrames = 0

                while (isActive && _isSpeaking.value) {
                    val read = recorder.read(buf, 0, chunkSamples)
                    if (read <= 0) continue
                    var sq = 0.0
                    for (i in 0 until read) {
                        val s = buf[i].toDouble()
                        sq += s * s
                    }
                    val rms = (sqrt(sq / read) / 32768.0).toFloat()
                    _rmsLevel.value = (rms / 0.15f).coerceIn(0f, 1f)

                    if (rms > threshold) {
                        hotFrames++
                        if (hotFrames >= 3) { // ~240ms of real human voice
                            withContext(Dispatchers.Main) {
                                if (_isSpeaking.value) {
                                    stopSpeaking()
                                    onInterrupt()
                                }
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
                    recorder?.stop()
                    recorder?.release()
                } catch (_: Exception) {
                }
                _isBargeInArmed.value = false
            }
        }
    }

    fun stopBargeInMonitor() {
        bargeInJob?.cancel()
        bargeInJob = null
        _isBargeInArmed.value = false
    }

    fun startListening(
        languageCode: String = "en-IN",
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopBargeInMonitor()
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition is not available on this device.")
            return
        }
        try {
            lastPartialCaptured = ""
            lastListeningActive = true
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _partialText.value = ""
                    lastPartialCaptured = ""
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
                    val recovered = lastPartialCaptured.trim()
                    lastPartialCaptured = ""
                    _partialText.value = ""
                    // If user already spoke real words before Android threw NO_MATCH/TIMEOUT, keep them!
                    if (recovered.length >= 2 && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        lastListeningActive = false
                        onResult(recovered)
                        return
                    }
                    lastListeningActive = false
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
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    lastListeningActive = false
                    val candidates = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val best = candidates.firstOrNull { it.isNotBlank() }.orEmpty()
                    val partial = lastPartialCaptured.trim()
                    // Prefer the fuller transcript if Android truncated the final candidate
                    val chosen = when {
                        best.isBlank() -> partial
                        partial.split(" ").size > best.split(" ").size + 1 -> partial
                        else -> best
                    }.trim()
                    lastPartialCaptured = ""
                    _partialText.value = ""
                    if (chosen.isNotBlank()) onResult(chosen)
                    else onError("No speech detected.")
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (text.isNotBlank()) {
                        lastPartialCaptured = text
                        _partialText.value = text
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
                // Generous silence windows so the mic never cuts off mid-sentence
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1700L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1000L)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            lastListeningActive = false
            onError(e.message ?: "Unable to start microphone.")
        }
    }

    fun stopListening() {
        lastListeningActive = false
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun release() {
        try {
            stopBargeInMonitor()
            speechRecognizer?.destroy()
            stopSpeaking()
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }
}
