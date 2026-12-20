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
        val active = rmsValues.filter { it > 0.08f }
        if (active.size < 4 || durationMs < 700L || wordCount < 2) return null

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

    fun cosineSimilarity(a: List<Float>, b: List<Float>): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0f
        var nA = 0f
        var nB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            nA += a[i] * a[i]
            nB += b[i] * b[i]
        }
        val denom = sqrt(nA) * sqrt(nB)
        return if (denom <= 1e-6f) 0f else (dot / denom).coerceIn(0f, 1f)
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

    /**
     * Extracts a spoken name from English or Hinglish introductions.
     * Examples: "My name is Harman", "I am Priya", "Main Rahul hoon", "Yeh Aman hai".
     */
    fun extractNameFromSpeech(text: String): String? {
        val cleaned = text.trim()
        val patterns = listOf(
            Regex("\\bmy name is\\s+([A-Za-z]{2,18})", RegexOption.IGNORE_CASE),
            Regex("\\bi(?:'m| am)\\s+([A-Za-z]{2,18})", RegexOption.IGNORE_CASE),
            Regex("\\bthis is\\s+([A-Za-z]{2,18})", RegexOption.IGNORE_CASE),
            Regex("\\bcall me\\s+([A-Za-z]{2,18})", RegexOption.IGNORE_CASE),
            Regex("\\bmera naam\\s+([A-Za-z]{2,18})\\b", RegexOption.IGNORE_CASE),
            Regex("\\bmain\\s+([A-Za-z]{2,18})\\s+(?:hoon|hun|bol)\\b", RegexOption.IGNORE_CASE),
            Regex("\\byeh\\s+([A-Za-z]{2,18})\\s+(?:hai|ki)\\b", RegexOption.IGNORE_CASE)
        )
        val stopWords = setOf(
            "fine", "good", "okay", "ok", "tired", "busy", "happy", "here", "ready",
            "going", "doing", "sorry", "back", "late", "not", "just", "very", "the", "a"
        )
        for (rx in patterns) {
            val match = rx.find(cleaned) ?: continue
            val candidate = match.groupValues[1].trim()
            if (candidate.lowercase() !in stopWords) {
                return candidate.replaceFirstChar { it.uppercaseChar() }
            }
        }
        return null
    }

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
