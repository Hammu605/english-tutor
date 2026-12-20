package com.hammu605.englishtutor.util.tts

import com.hammu605.englishtutor.data.AppSettings
import com.hammu605.englishtutor.data.VoiceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Focused client for ElevenLabs, OpenAI TTS, and Custom POST TTS endpoints.
 */
object CloudTtsClient {

    suspend fun synthesize(
        text: String,
        settings: AppSettings,
        apiKey: String,
        outFile: File
    ): Pair<File?, String?> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val (endpoint, bodyJson, headers) = when (settings.voiceProvider) {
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
                    Triple(url, body, mapOf("Authorization" to "Bearer ${apiKey.trim()}"))
                }
                else -> return@withContext null to null
            }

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
                else null to "Received empty audio response."
            } else {
                val errBody = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(200)
                null to "TTS HTTP $code: ${errBody.ifBlank { conn.responseMessage ?: "Rejected" }}"
            }
        } catch (e: Exception) {
            null to "Network error: ${e.message ?: "Unable to connect"}"
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }
}
