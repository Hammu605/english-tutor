package com.hammu605.englishtutor.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

/**
 * Focused Google Gemini (AI Studio) REST client with low-latency thinking control.
 */
object GeminiClient {

    val DEFAULT_MODELS = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.5-flash",
        "gemini-3.8-flash",
        "gemini-3.0-flash-lite"
    )

    private fun buildThinkingConfig(model: String): JSONObject? {
        val lower = model.lowercase()
        return when {
            lower.contains("gemini-3") || lower.contains("gemini-4") ->
                JSONObject().put("thinkingLevel", "MINIMAL")
            lower.contains("gemini-2.5") ->
                JSONObject().put("thinkingBudget", 0).put("includeThoughts", false)
            else -> null
        }
    }

    suspend fun generate(
        model: String,
        apiKey: String,
        prompt: String,
        fastMode: Boolean,
        maxOutputTokens: Int,
        readTimeoutMs: Int = 12000
    ): Pair<String?, String?> = withContext(Dispatchers.IO) {
        val safeModel = model.trim().ifBlank { DEFAULT_MODELS.first() }
        val thinking = if (fastMode) buildThinkingConfig(safeModel) else null
        val (code, text, err) = callOnce(safeModel, apiKey, prompt, maxOutputTokens, thinking, readTimeoutMs)
        if (code in 200..299 && !text.isNullOrBlank()) {
            text to null
        } else if ((code == 400 || code == -1) && thinking != null) {
            val (code2, text2, err2) = callOnce(safeModel, apiKey, prompt, maxOutputTokens, null, maxOf(readTimeoutMs, 15000))
            if (code2 in 200..299 && !text2.isNullOrBlank()) text2 to null else null to (err2 ?: err)
        } else {
            null to err
        }
    }

    private fun callOnce(
        model: String,
        apiKey: String,
        prompt: String,
        maxOutputTokens: Int,
        thinkingConfig: JSONObject?,
        readTimeoutMs: Int
    ): Triple<Int, String?, String?> {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${apiKey.trim()}")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = readTimeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            val genConfig = JSONObject()
                .put("maxOutputTokens", maxOutputTokens)
                .put("temperature", 0.7)
            if (thinkingConfig != null) genConfig.put("thinkingConfig", thinkingConfig)

            val body = JSONObject()
                .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
                .put("generationConfig", genConfig)

            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            val code = conn.responseCode
            if (code in 200..299) {
                val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                val parts = JSONObject(resp).getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                var answer: String? = null
                for (i in 0 until parts.length()) {
                    val p = parts.optJSONObject(i) ?: continue
                    if (!p.optBoolean("thought", false)) {
                        val t = p.optString("text")
                        if (t.isNotBlank()) {
                            answer = t
                            break
                        }
                    }
                }
                Triple(code, answer ?: parts.getJSONObject(0).optString("text"), null)
            } else {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(220)
                Triple(code, null, "Gemini HTTP $code: ${err.ifBlank { conn.responseMessage ?: "Error" }}")
            }
        } catch (_: SocketTimeoutException) {
            Triple(-1, null, "Timed out after ${readTimeoutMs / 1000}s — try gemini-3.5-flash-lite")
        } catch (e: Exception) {
            Triple(-2, null, "Network error: ${e.message ?: "Unable to connect"}")
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    suspend fun listModels(apiKey: String): Result<List<String>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter API key first."))
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models?key=${apiKey.trim()}")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 15000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                val arr = JSONObject(resp).optJSONArray("models")
                val models = mutableListOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("name").removePrefix("models/")
                        val methods = obj.optJSONArray("supportedGenerationMethods")?.toString().orEmpty()
                        if (name.contains("gemini", ignoreCase = true) && methods.contains("generateContent")) {
                            models.add(name)
                        }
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
