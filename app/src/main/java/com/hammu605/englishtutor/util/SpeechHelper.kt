package com.hammu605.englishtutor.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.hammu605.englishtutor.data.AppSettings
import com.hammu605.englishtutor.data.FishVoicePreset
import com.hammu605.englishtutor.data.VoiceProvider
import com.hammu605.englishtutor.util.audio.BargeInMonitor
import com.hammu605.englishtutor.util.audio.SpeechRecognizerController
import com.hammu605.englishtutor.util.tts.CloudTtsClient
import com.hammu605.englishtutor.util.tts.FishAudioClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * Clean coordinator uniting TTS playback, Fish Audio / Cloud TTS,
 * SpeechRecognizerController, and BargeInMonitor.
 */
class SpeechHelper(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val recognizer = SpeechRecognizerController(context)
    private val bargeIn = BargeInMonitor(scope)

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var ttsReady = false
    private var pendingDoneCallback: (() -> Unit)? = null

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
                tts?.language = Locale("en", "IN")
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

    private fun buildAudioAttributes(earpieceMode: Boolean): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(if (earpieceMode) AudioAttributes.USAGE_VOICE_COMMUNICATION else AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

    private fun detectLocaleForText(text: String, fallbackTag: String): Locale {
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        val hasGurmukhi = text.any { it in '\u0A00'..'\u0A7F' }
        return when {
            hasDevanagari -> Locale("hi", "IN")
            hasGurmukhi -> Locale("pa", "IN")
            fallbackTag.equals("en-US", ignoreCase = true) -> Locale.US
            else -> Locale("en", "IN")
        }
    }

    private fun applyBestVoiceForLocale(target: Locale) {
        val engine = tts ?: return
        try {
            engine.language = target
            val voices = engine.voices ?: return
            val match = voices.firstOrNull {
                it.locale.language == target.language &&
                    it.locale.country.equals(target.country, ignoreCase = true) &&
                    !it.isNetworkConnectionRequired
            } ?: voices.firstOrNull {
                it.locale.language == target.language &&
                    it.locale.country.equals(target.country, ignoreCase = true)
            } ?: voices.firstOrNull {
                it.locale.language == target.language
            }
            if (match != null) engine.voice = match
        } catch (_: Exception) {
        }
    }

    fun speak(
        text: String,
        speed: Float = 1.0f,
        earpieceMode: Boolean = false,
        languageTag: String = "en-IN",
        onDone: (() -> Unit)? = null
    ) {
        if (!ttsReady || text.isBlank()) {
            onDone?.invoke()
            return
        }
        stopSpeaking()
        pendingDoneCallback = onDone
        val locale = detectLocaleForText(text, languageTag)
        applyBestVoiceForLocale(locale)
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
            speak(text, settings.voiceSpeed, earpieceMode, settings.micLanguage, onDone)
            return
        }
        stopSpeaking()
        _isSpeaking.value = true
        scope.launch {
            val outFile = File(context.cacheDir, "tutor_tts_${System.currentTimeMillis()}.mp3")
            val (audioFile, errMsg) = if (provider == VoiceProvider.FISH_AUDIO) {
                // Valid Fish Audio MP3 bitrates: 64, 128, 192 kbps
                val bitrate = if (earpieceMode) 64 else FishAudioClient.normalizeBitrate(settings.fishBitrateKbps)
                FishAudioClient.synthesize(
                    text = text,
                    apiKey = key,
                    model = settings.voiceModel,
                    voiceId = settings.voiceId,
                    outFile = outFile,
                    bitrateKbps = bitrate
                )
            } else {
                CloudTtsClient.synthesize(text, settings, key, outFile)
            }
            if (audioFile != null && audioFile.exists() && audioFile.length() > 100L) {
                playAudioFile(audioFile, earpieceMode, onDone)
            } else {
                if (errMsg != null) onError?.invoke(errMsg)
                speak(text, settings.voiceSpeed, earpieceMode, settings.micLanguage, onDone)
            }
        }
    }

    fun testVoice(settings: AppSettings, onResult: (Boolean, String) -> Unit) {
        val sample = if (settings.micLanguage.startsWith("hi", ignoreCase = true)) {
            "नमस्ते! आपका वॉइस ट्यूटर तैयार है। चलिए आज इंग्लिश प्रैक्टिस शुरू करते हैं।"
        } else {
            "Hello! Your voice tutor is connected and ready to practice Indian English with you."
        }
        val key = settings.voiceApiKey.ifBlank {
            if (settings.voiceProvider == VoiceProvider.OPENAI_TTS) settings.apiKey else ""
        }
        if (settings.voiceProvider == VoiceProvider.ANDROID_TTS) {
            speak(sample, settings.voiceSpeed, false, settings.micLanguage)
            onResult(true, "Playing Android TTS (${settings.micLanguage}).")
            return
        }
        if (key.isBlank()) {
            onResult(false, "Enter API key first.")
            return
        }
        scope.launch {
            val outFile = File(context.cacheDir, "tutor_test_${System.currentTimeMillis()}.mp3")
            val (audioFile, errMsg) = if (settings.voiceProvider == VoiceProvider.FISH_AUDIO) {
                FishAudioClient.synthesize(
                    text = sample,
                    apiKey = key,
                    model = settings.voiceModel,
                    voiceId = settings.voiceId,
                    outFile = outFile,
                    bitrateKbps = FishAudioClient.normalizeBitrate(settings.fishBitrateKbps)
                )
            } else {
                CloudTtsClient.synthesize(sample, settings, key, outFile)
            }
            if (audioFile != null && audioFile.exists() && audioFile.length() > 100L) {
                playAudioFile(audioFile, earpieceMode = false, onDone = null)
                val info = if (settings.voiceProvider == VoiceProvider.FISH_AUDIO) {
                    " • ${settings.voiceModel.ifBlank { "s3-pro-free" }} @ ${FishAudioClient.normalizeBitrate(settings.fishBitrateKbps)}kbps"
                } else ""
                onResult(true, "Playing ${settings.voiceProvider.label}$info")
            } else {
                _isSpeaking.value = false
                onResult(false, errMsg ?: "Voice API failed.")
            }
        }
    }

    suspend fun fetchFishAudioVoices(
        apiKey: String,
        languageFilter: String = "en"
    ): Result<List<FishVoicePreset>> = FishAudioClient.fetchVoices(apiKey, languageFilter)

    private fun playAudioFile(file: File, earpieceMode: Boolean, onDone: (() -> Unit)?) {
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

    fun startBargeInMonitor(earpieceMode: Boolean, onInterrupt: () -> Unit) {
        bargeIn.start(
            earpieceMode = earpieceMode,
            isSpeaking = { _isSpeaking.value },
            onRms = { _rmsLevel.value = it },
            onArmedChanged = { _isBargeInArmed.value = it },
            onInterrupt = {
                stopSpeaking()
                onInterrupt()
            }
        )
    }

    fun stopBargeInMonitor() {
        bargeIn.stop { _isBargeInArmed.value = it }
    }

    fun startListening(
        languageCode: String = "en-IN",
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onTurnEnvelope: ((List<Float>, Long) -> Unit)? = null
    ) {
        stopBargeInMonitor()
        stopSpeaking()
        recognizer.start(
            languageCode = languageCode,
            onListeningChanged = { _isListening.value = it },
            onRms = { _rmsLevel.value = it },
            onPartial = { _partialText.value = it },
            onResult = onResult,
            onError = onError,
            onTurnEnvelope = onTurnEnvelope
        )
    }

    fun stopListening() {
        recognizer.stop()
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun release() {
        stopBargeInMonitor()
        recognizer.destroy()
        stopSpeaking()
        try { tts?.shutdown() } catch (_: Exception) {}
    }
}
