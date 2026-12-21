package com.hammu605.englishtutor.data

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class SpellingWord(
    val word: String,
    val hindi: String,
    val hint: String,
    val example: String
)

data class SpellingRecord(
    val word: String,
    val userAttempt: String,
    val isCorrect: Boolean,
    val attempts: Int = 1,
    val lastPracticedAt: Long = System.currentTimeMillis()
)

/**
 * Persistent storage for Right/Wrong spelling practice lists (stored in SharedPreferences JSON).
 */
class SpellingStore(private val prefs: SharedPreferences) {

    fun loadRecords(): List<SpellingRecord> {
        val raw = prefs.getString("spelling_records_json", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<SpellingRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    SpellingRecord(
                        word = obj.getString("word"),
                        userAttempt = obj.optString("userAttempt", ""),
                        isCorrect = obj.optBoolean("isCorrect", false),
                        attempts = obj.optInt("attempts", 1),
                        lastPracticedAt = obj.optLong("lastPracticedAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRecords(records: List<SpellingRecord>) {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject()
                    .put("word", rec.word)
                    .put("userAttempt", rec.userAttempt)
                    .put("isCorrect", rec.isCorrect)
                    .put("attempts", rec.attempts)
                    .put("lastPracticedAt", rec.lastPracticedAt)
            )
        }
        prefs.edit().putString("spelling_records_json", arr.toString()).apply()
    }

    fun loadCustomWords(): List<SpellingWord> {
        val raw = prefs.getString("spelling_custom_words_json", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<SpellingWord>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val w = obj.optString("word").trim()
                if (w.isNotBlank()) {
                    list.add(
                        SpellingWord(
                            word = w,
                            hindi = obj.optString("hindi", ""),
                            hint = obj.optString("hint", ""),
                            example = obj.optString("example", "")
                        )
                    )
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCustomWords(words: List<SpellingWord>) {
        val arr = JSONArray()
        words.forEach { w ->
            arr.put(
                JSONObject()
                    .put("word", w.word)
                    .put("hindi", w.hindi)
                    .put("hint", w.hint)
                    .put("example", w.example)
            )
        }
        prefs.edit().putString("spelling_custom_words_json", arr.toString()).apply()
    }

    companion object {
        val wordBank = listOf(
            SpellingWord("definitely", "पक्का / निश्चित रूप से", "Ends with -itely, not -ately", "I will definitely call you tomorrow."),
            SpellingWord("separate", "अलग", "Has 'a-r-a' in the middle", "Keep the two files separate."),
            SpellingWord("receive", "प्राप्त करना", "e before i after c", "Did you receive my email?"),
            SpellingWord("believe", "विश्वास करना", "i before e", "Always believe in yourself."),
            SpellingWord("necessary", "जरूरी", "One C, two S's (1 collar, 2 sleeves)", "Water is necessary for life."),
            SpellingWord("tomorrow", "कल (आने वाला)", "One M, two R's", "See you tomorrow morning."),
            SpellingWord("restaurant", "रेस्टोरेंट", "Ends with -aurant", "We ate at a nice restaurant."),
            SpellingWord("schedule", "समय-सारणी", "Starts with sch-", "Check my schedule for Friday."),
            SpellingWord("environment", "पर्यावरण", "Silent N before M", "We should protect our environment."),
            SpellingWord("pronunciation", "उच्चारण", "nun, NOT noun in the middle", "Practice your pronunciation daily."),
            SpellingWord("opportunity", "मौका / अवसर", "Double P, ends with -unity", "This is a great opportunity."),
            SpellingWord("knowledge", "ज्ञान", "Starts with silent K", "Knowledge grows when you share it."),
            SpellingWord("accommodation", "ठहरने की जगह", "Double C and double M", "The hotel offers clean accommodation."),
            SpellingWord("government", "सरकार", "Has N before M", "The government announced new rules."),
            SpellingWord("language", "भाषा", "Ends with -guage", "English is a global language."),
            SpellingWord("business", "व्यापार", "Starts with busi-, not bisi-", "He runs a small business."),
            SpellingWord("calendar", "कैलेंडर", "Ends with -ar, not -er", "Mark the date on your calendar."),
            SpellingWord("colleague", "सहकर्मी", "Double L, ends with -eague", "My colleague helped me today."),
            SpellingWord("embarrass", "शर्मिंदा करना", "Double R and double S", "Don't embarrass yourself over small mistakes."),
            SpellingWord("experience", "अनुभव", "Ends with -ience", "Speaking daily gives you experience."),
            SpellingWord("favourite", "पसंदीदा", "British spelling uses -our", "Cricket is my favourite sport."),
            SpellingWord("foreign", "विदेशी", "e before i here", "Learning a foreign language takes patience."),
            SpellingWord("grammar", "व्याकरण", "Ends with -ar, not -er", "Simple grammar is easy to master."),
            SpellingWord("guarantee", "गारंटी", "Starts with gu-", "Practice is the best guarantee of fluency."),
            SpellingWord("immediately", "तुरंत", "Double M, ends with -ately", "Please reply immediately."),
            SpellingWord("independent", "आत्मनिर्भर", "Ends with -ent", "She is confident and independent."),
            SpellingWord("interrupt", "बीच में टोकना", "Double R in the middle", "You can interrupt me anytime."),
            SpellingWord("maintenance", "रखरखाव", "main + ten + ance", "The server is under maintenance."),
            SpellingWord("medicine", "दवाई", "Ends with -icine", "Take your medicine after lunch."),
            SpellingWord("message", "संदेश", "Double S", "Send me a quick message later."),
            SpellingWord("neighbour", "पड़ोसी", "ei + gh + bour", "Our neighbour is very kind."),
            SpellingWord("opinion", "राय", "Starts with o-p-i-n", "What is your honest opinion?"),
            SpellingWord("patience", "धैर्य", "Ends with -tience", "Good things take patience."),
            SpellingWord("pleasant", "सुखद", "Starts with plea-", "The weather is pleasant today."),
            SpellingWord("recommend", "सिफारिश करना", "One C, double M", "Can you recommend a good movie?"),
            SpellingWord("sentence", "वाक्य", "Ends with -ence", "Speak in a full sentence."),
            SpellingWord("success", "सफलता", "Double C and double S", "Daily habits lead to success."),
            SpellingWord("surprise", "आश्चर्य", "Has R after U", "That was a nice surprise."),
            SpellingWord("understand", "समझना", "under + stand", "I understand what you mean."),
            SpellingWord("vocabulary", "शब्दावली", "Ends with -ary", "Build your vocabulary slowly.")
        )
    }
}
