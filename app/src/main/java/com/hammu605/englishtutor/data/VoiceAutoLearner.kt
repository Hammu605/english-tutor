package com.hammu605.englishtutor.data

import kotlin.math.sqrt

/**
 * Auto-learns speaker profiles silently from live call turns (up to 7 samples per person)
 * without forcing manual "Record 0/6" taps. Also extracts names when the user introduces
 * themselves and infers voice gender from Fish Audio voice titles.
 */
object VoiceAutoLearner {

    const val MAX_AUTO_SAMPLES = 7

    sealed class TurnMatch {
        data class Known(val profile: VoiceProfile, val isUpdated: Boolean) : TurnMatch()
        data class NewSpeaker(val profile: VoiceProfile) : TurnMatch()
        object Skipped : TurnMatch()
    }

    /**
     * Builds a normalized 6-feature signature from live SpeechRecognizer RMS samples + cadence.
     * Zero microphone conflict with SpeechRecognizer!
     */
    fun extractTurnSignature(
        rmsValues: List<Float>,
        durationMs: Long,
        wordCount: Int
    ): List<Float>? {
        val active = rmsValues.filter { it > 0.12f }
        // Only save clear, longer human speech lines (not quick noises or 1-word "hi")
        if (active.size < 6 || durationMs < 1400L || wordCount < 4) return null

        val avgRms = active.average().toFloat().coerceIn(0f, 1f)
        val variance = active.map { (it - avgRms) * (it - avgRms) }.average().toFloat()
        val stdRms = sqrt(variance).coerceIn(0f, 1f)
        val peak = active.maxOrNull() ?: avgRms
        val peakRatio = (avgRms / peak.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
        val wordsPerSec = (wordCount.toFloat() / (durationMs / 1000f)).coerceIn(0.2f, 6f) / 6f
        val activeRatio = (active.size.toFloat() / rmsValues.size.coerceAtLeast(1)).coerceIn(0f, 1f)
        val dynamicRange = ((peak - (active.minOrNull() ?: 0f))).coerceIn(0f, 1f)

        return listOf(avgRms, stdRms, peakRatio, wordsPerSec, activeRatio, dynamicRange)
    }

    /**
     * Weighted L1 similarity (unlike cosine similarity, this preserves scale/energy differences
     * so a softer/faster female voice does not falsely match a louder/slower male voice).
     */
    fun voiceSimilarity(a: List<Float>, b: List<Float>): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var absDiffSum = 0f
        var maxDiff = 0f
        for (i in a.indices) {
            val d = kotlin.math.abs(a[i] - b[i])
            absDiffSum += d
            if (d > maxDiff) maxDiff = d
        }
        if (maxDiff > 0.30f) return 0f
        val meanDiff = absDiffSum / a.size
        return (1f - meanDiff * 1.4f).coerceIn(0f, 1f)
    }

    /**
     * Detects speaker gender from self-referential Hindi/Hinglish/English grammar cues.
     */
    fun inferGenderFromSpeech(text: String): String? {
        val lower = text.lowercase()
        val femaleCues = listOf(
            "bol rahi", "kar rahi", "ja rahi", "aa rahi", "soch rahi", "seekh rahi",
            "samajh gayi", "thak gayi", "main ladki", "i am a girl", "i'm a girl",
            "i am female", "i'm female", "female", "woman", "lady", "ladki", "kudi",
            "लड़की", "महिला", "ਔਰਤ", "ਕੁੜੀ"
        )
        val maleCues = listOf(
            "bol raha", "kar raha", "ja raha", "aa raha", "soch raha", "seekh raha",
            "samajh gaya", "thak gaya", "main ladka", "i am a boy", "i'm a boy",
            "i am male", "i'm male", "male", "man", "ladka", "munda",
            "लड़का", "पुरुष", "ਮੁੰਡਾ", "ਆਦਮੀ"
        )
        return when {
            femaleCues.any { lower.contains(it) } -> "female"
            maleCues.any { lower.contains(it) } -> "male"
            else -> null
        }
    }

    fun mergeSample(profile: VoiceProfile, newSample: List<Float>): VoiceProfile {
        if (profile.sampleCount >= MAX_AUTO_SAMPLES || profile.features.size != newSample.size) {
            return profile
        }
        val n = profile.sampleCount.coerceAtLeast(1)
        val updated = profile.features.indices.map { i ->
            ((profile.features[i] * n) + newSample[i]) / (n + 1)
        }
        return profile.copy(
            sampleCount = n + 1,
            features = updated
        )
    }

    private val nameQuestionHints = listOf(
        "your name", "who am i speaking", "who's speaking", "who is this",
        "may i ask who", "what should i call you", "tell me your name",
        "naam kya", "tumhara naam", "aapka naam", "kiski aawaz", "kon bol", "kaun bol",
        "नाम क्या", "आपका नाम", "तुम्हारा नाम", "किसकी आवाज़", "कौन बोल", "male or female", "मेल या फीमेल"
    )

    private val stopWords = setOf(
        "fine", "good", "okay", "ok", "yes", "yeah", "yep", "no", "nope", "hey", "hi", "hello",
        "tired", "busy", "happy", "here", "ready", "going", "doing", "sorry", "back", "late",
        "not", "just", "very", "the", "a", "an", "thanks", "thank", "please", "what", "how",
        "why", "when", "where", "who", "haan", "nahi", "theek", "thik", "accha", "acha", "mera", "main",
        "kaise", "kaisi", "kya", "haal", "chal", "batao", "suno", "bhai", "yaar", "dost",
        "morning", "evening", "night", "namaste", "sat", "sri", "akal", "ho", "hain", "hoon",
        "male", "female", "boy", "girl", "man", "woman", "ladka", "ladki", "purush", "mahila", "munda", "kudi",
        "and", "or", "but", "aur", "with", "from", "this", "that", "calling", "speaking",
        "actually", "really", "too", "also", "name", "is", "am", "are", "my", "me", "im", "i",
        "और", "ਤੇ", "ਅਤੇ", "मैं", "मेरा", "ਹਾਂ", "ਮੈਂ", "ਮੇਰਾ", "speaking", "ji", "sir", "maam", "bro"
    )

    fun tutorAskedForName(tutorMessage: String): Boolean {
        val lower = tutorMessage.lowercase()
        return nameQuestionHints.any { lower.contains(it) }
    }

    /**
     * Extracts a name from flexible natural replies:
     * - Full intro: "My name is Harman", "I'm Priya", "Mera naam Rahul hai", "Main Aman bol raha hoon"
     * - Short reply right after tutor asked (allowBareReply = true): "Harman", "Harman Singh", "ਹਰਮਨ", "हरमन"
     */
    fun extractNameFromSpeech(text: String, allowBareReply: Boolean = false): String? {
        val cleaned = text.trim()
            .replace(Regex("[.,!?;:\"'`()]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return null

        val patterns = listOf(
            Regex("\\bmy name(?:'s| is)\\s+([\\p{L}]{2,20})(?:\\s+([\\p{L}]{2,20}))?", RegexOption.IGNORE_CASE),
            Regex("\\bname is\\s+([\\p{L}]{2,20})(?:\\s+([\\p{L}]{2,20}))?", RegexOption.IGNORE_CASE),
            Regex("\\bi(?:'m| am)\\s+([\\p{L}]{2,20})(?:\\s+([\\p{L}]{2,20}))?", RegexOption.IGNORE_CASE),
            Regex("\\bthis is\\s+([\\p{L}]{2,20})(?:\\s+([\\p{L}]{2,20}))?", RegexOption.IGNORE_CASE),
            Regex("\\bit(?:'s| is)\\s+([\\p{L}]{2,20})(?:\\s+([\\p{L}]{2,20}))?", RegexOption.IGNORE_CASE),
            Regex("\\bcall me\\s+([\\p{L}]{2,20})(?:\\s+([\\p{L}]{2,20}))?", RegexOption.IGNORE_CASE),
            Regex("\\bmera naam\\s+([\\p{L}]{2,20})(?:\\s+([\\p{L}]{2,20}))?", RegexOption.IGNORE_CASE),
            Regex("\\bmere ko\\s+([\\p{L}]{2,20})\\b", RegexOption.IGNORE_CASE),
            Regex("\\bmain\\s+([\\p{L}]{2,20})\\s+(?:hoon|hun|hu|bol|se)\\b", RegexOption.IGNORE_CASE),
            Regex("\\b([\\p{L}]{2,20})\\s+(?:bol raha|bol rahi|speaking)\\b", RegexOption.IGNORE_CASE),
            Regex("\\byeh\\s+([\\p{L}]{2,20})\\s+(?:hai|ki|ka)\\b", RegexOption.IGNORE_CASE),
            Regex("मेरा नाम\\s+([\\p{L}\\p{M}]{2,20})", RegexOption.IGNORE_CASE),
            Regex("मैं\\s+([\\p{L}\\p{M}]{2,20})\\s+(?:हूँ|हूं|बोल)", RegexOption.IGNORE_CASE),
            Regex("ਮੇਰਾ ਨਾਮ\\s+([\\p{L}\\p{M}]{2,20})", RegexOption.IGNORE_CASE),
            Regex("ਮੈਂ\\s+([\\p{L}\\p{M}]{2,20})\\s+(?:ਹਾਂ|ਬੋਲ)", RegexOption.IGNORE_CASE)
        )

        for (rx in patterns) {
            val match = rx.find(cleaned) ?: continue
            val first = match.groupValues.getOrNull(1)?.trim().orEmpty()
            if (first.length >= 2 && first.lowercase() !in stopWords) {
                val second = match.groupValues.getOrNull(2)?.trim().orEmpty()
                val secondLower = second.lowercase()
                val keepSecond = second.length >= 2 &&
                    secondLower !in stopWords &&
                    secondLower !in setOf(
                        "hai", "hoon", "hun", "hu", "here", "speaking", "sir", "ji", "bro",
                        "and", "or", "but", "aur", "from", "with", "to", "in", "at", "for", "of"
                    )
                val raw = if (keepSecond) "$first $second" else first
                return formatName(raw)
            }
        }

        if (allowBareReply) {
            val words = cleaned.split(" ").filter { it.length >= 2 && it.lowercase() !in stopWords }
            if (words.size in 1..2 && cleaned.split(" ").size <= 3) {
                return formatName(words.joinToString(" "))
            }
        }
        return null
    }

    private fun formatName(raw: String): String =
        raw.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercaseChar() } }
            .take(28)

    /**
     * Best-effort gender guess from a Fish Audio voice title.
     */
    fun inferGenderFromVoiceTitle(title: String): String? {
        val t = title.lowercase()
        return when {
            listOf("female", "woman", "girl", "lady", "she", "sister", "mom", "mother", "priya", "neha", "ananya", "sara", "emma", "rachel", "bella").any { t.contains(it) } -> "female"
            listOf("male", "man", "boy", "guy", "narrator", "adam", "john", "rahul", "arjun", "rohit", "vikram", "alex", "david").any { t.contains(it) } -> "male"
            else -> null
        }
    }
}
