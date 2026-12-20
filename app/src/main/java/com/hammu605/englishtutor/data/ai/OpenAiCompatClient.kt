package com.hammu605.englishtutor.data.ai

import com.hammu605.englishtutor.data.AiProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Focused OpenAI-compatible client covering OpenAI, Groq, OpenRouter, and Custom endpoints.
 */
object OpenAiCompatClient {

    fun defaultModels(provider: AiProvider): List<String> = when (provider) {
        AiProvider.OPENAI -> listOf("gpt-4o-mini", "gpt-4.1-mini", "gpt-4o")
        AiProvider.GROQ -> listOf("llama-3.1-8b-instant", "llama-3.3-70b-versatile", "gemma2-9b-it")
        AiProvider.OPENROUTER -> listOf("google/gemini-3.5-flash-lite", "openai/gpt-4o-mini", "meta-llama/llama-3.3-70b-instruct")
        else -> emptyList()
    }

    private fun endpointFor(provider: AiProvider, customUrl: String): String = when (provider) {
        AiProvider.OPENAI -> "https://api.openai.com/v1/chat/completions"
        AiProvider.GROQ -> "https://api.groq.com/openai/v1/chat/completions"
        AiProvider.OPENROUTER -> "https://openrouter.ai/api/v1/chat/completions"
        else -> customUrl.trim()
    }

    suspend fun generate(
        provider: AiProvider,
        apiKey: String,
        customUrl: String,
        model: String,
        prompt: String,
        maxOutputTokens: Int,
        readTimeoutMs: Int = 12000
    ): Pair<String?, String?> = withContext(Dispatchers.IO) {
        val endpoint = endpointFor(provider, customUrl)
        if (endpoint.isBlank()) return@withContext null to "Custom endpoint URL is empty."
        val safeModel = model.trim().ifBlank { defaultModels(provider).firstOrNull() ?: "gpt-4o-mini" }
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = readTimeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            }
            val body = JSONObject()
                .put("model", safeModel)
                .put("max_tokens", maxOutputTokens)
                .put("temperature", 0.7)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            val code = conn.responseCode
            if (code in 200..299) {
                val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                val text = JSONObject(resp).getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                text to null
            } else {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(200)
                null to "${provider.label} HTTP $code: ${err.ifBlank { conn.responseMessage ?: "Error" }}"
            }
        } catch (e: Exception) {
            null to "Network error: ${e.message ?: "Unable to connect"}"
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    suspend fun listModels(
        provider: AiProvider,
        apiKey: String,
        customUrl: String
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter API key first."))
        val urlStr = when (provider) {
            AiProvider.OPENAI -> "https://api.openai.com/v1/models"
            AiProvider.GROQ -> "https://api.groq.com/openai/v1/models"
            AiProvider.OPENROUTER -> "https://openrouter.ai/api/v1/models"
            AiProvider.CUSTOM -> {
                val base = customUrl.trim().substringBefore("/chat/completions").trimEnd('/')
                if (base.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter endpoint URL first."))
                "$base/models"
            }
            else -> return@withContext Result.success(emptyList())
        }
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 15000
                setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                val arr = JSONObject(resp).optJSONArray("data")
                val models = mutableListOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val id = arr.optJSONObject(i)?.optString("id").orEmpty()
                        if (id.isNotBlank()) models.add(id)
                    }
                }
                Result.success(models.take(30))
            } else {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(180)
                Result.failure(Exception("HTTP $code: ${err.ifBlank { conn.responseMessage ?: "Failed" }}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }
}
