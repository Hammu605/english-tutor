package com.hammu605.englishtutor.util.tts

import com.hammu605.englishtutor.data.FishVoicePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Focused client for Fish Audio TTS & Voice Library API.
 * Valid MP3 bitrates on Fish Audio: 64, 128, 192 kbps.
 */
object FishAudioClient {

    val SUPPORTED_BITRATES = listOf(64, 128, 192)
    val DEFAULT_MODELS = listOf("s3-pro-free", "s2.1-pro-free", "s3-pro", "s2-pro", "s1")

    fun normalizeBitrate(bitrate: Int): Int = when {
        bitrate <= 64 -> 64
        bitrate <= 128 -> 128
        else -> 192
    }

    suspend fun synthesize(
        text: String,
        apiKey: String,
        model: String,
        voiceId: String,
        outFile: File,
        bitrateKbps: Int = 64
    ): Pair<File?, String?> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val safeModel = model.trim().ifBlank { "s3-pro-free" }
            val safeBitrate = normalizeBitrate(bitrateKbps)
            val body = JSONObject().apply {
                put("text", text)
                put("format", "mp3")
                put("mp3_bitrate", safeBitrate)
                put("normalize", true)
                put("latency", "balanced")
                if (voiceId.isNotBlank()) put("reference_id", voiceId.trim())
            }
            conn = (URL("https://api.fish.audio/v1/tts").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                setRequestProperty("model", safeModel)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            val code = conn.responseCode
            if (code in 200..299) {
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                }
                if (outFile.length() > 100L) outFile to null
                else null to "Received empty audio from Fish Audio."
            } else {
                val errBody = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(200)
                null to "Fish Audio HTTP $code: ${errBody.ifBlank { conn.responseMessage ?: "Rejected" }}"
            }
        } catch (e: Exception) {
            null to "Fish Audio error: ${e.message ?: "Unable to connect"}"
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    /**
     * Fetches public voices filtered by language ("en", "hi", or "" for all).
     */
    suspend fun fetchVoices(
        apiKey: String,
        languageFilter: String = "en"
    ): Result<List<FishVoicePreset>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter Fish Audio API key first."))
        }
        var conn: HttpURLConnection? = null
        try {
            val langParam = if (languageFilter.isNotBlank()) {
                "&language=${URLEncoder.encode(languageFilter.trim(), "UTF-8")}"
            } else ""
            val url = URL("https://api.fish.audio/model?page_size=24&sort_by=score$langParam")
            conn = (url.openConnection() as HttpURLConnection).apply {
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
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }
}
