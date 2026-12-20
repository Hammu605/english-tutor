package com.hammu605.englishtutor.data

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists chat messages and rolling conversation summaries per scenario
 * so conversations survive tab switches, Settings navigation, and app restarts.
 */
class ChatMemoryStore(private val prefs: SharedPreferences) {

    private val maxSavedPerScenario = 40

    fun loadMessages(scenarioId: String): List<ChatMessage> {
        val raw = prefs.getString("chat_msgs_$scenarioId", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ChatMessage>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val fbObj = obj.optJSONObject("feedback")
                val fb = fbObj?.let {
                    GrammarFeedback(
                        correctedText = it.optString("correctedText", ""),
                        tip = it.optString("tip", ""),
                        hinglishHint = it.optString("hinglishHint", ""),
                        score = it.optInt("score", 90)
                    )
                }
                list.add(
                    ChatMessage(
                        id = obj.getLong("id"),
                        isUser = obj.getBoolean("isUser"),
                        text = obj.getString("text"),
                        feedback = fb,
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveMessages(scenarioId: String, messages: List<ChatMessage>) {
        val trimmed = if (messages.size > maxSavedPerScenario) {
            messages.takeLast(maxSavedPerScenario)
        } else {
            messages
        }
        val arr = JSONArray()
        trimmed.forEach { msg ->
            val obj = JSONObject()
                .put("id", msg.id)
                .put("isUser", msg.isUser)
                .put("text", msg.text)
                .put("timestamp", msg.timestamp)
            msg.feedback?.let { fb ->
                obj.put(
                    "feedback",
                    JSONObject()
                        .put("correctedText", fb.correctedText)
                        .put("tip", fb.tip)
                        .put("hinglishHint", fb.hinglishHint)
                        .put("score", fb.score)
                )
            }
            arr.put(obj)
        }
        prefs.edit().putString("chat_msgs_$scenarioId", arr.toString()).apply()
    }

    fun clearScenario(scenarioId: String) {
        prefs.edit()
            .remove("chat_msgs_$scenarioId")
            .remove("chat_summary_$scenarioId")
            .apply()
    }

    fun loadSummary(scenarioId: String): String =
        prefs.getString("chat_summary_$scenarioId", "") ?: ""

    fun updateRollingSummary(scenarioId: String, messages: List<ChatMessage>) {
        if (messages.size < 6) return
        val topics = messages
            .filter { it.isUser }
            .takeLast(6)
            .joinToString(" | ") { it.text.take(45).replace("\n", " ") }
        prefs.edit().putString("chat_summary_$scenarioId", topics).apply()
    }
}
