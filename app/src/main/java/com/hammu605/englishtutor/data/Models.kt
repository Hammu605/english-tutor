package com.hammu605.englishtutor.data

enum class AiProvider(val label: String) {
    OFFLINE("Offline Smart Tutor"),
    GEMINI("Google Gemini"),
    OPENAI("OpenAI"),
    GROQ("Groq (Fast & Free tier)"),
    OPENROUTER("OpenRouter"),
    CUSTOM("Custom OpenAI-Compatible API")
}

enum class VoiceProvider(val label: String, val hint: String) {
    ANDROID_TTS("Android Built-in TTS (Free)", "Offline voice included on phone"),
    FISH_AUDIO("Fish Audio", "https://fish.audio/ — paste API Key & optional Voice ID"),
    ELEVENLABS("ElevenLabs", "Ultra-natural AI voice — paste API Key & Voice ID"),
    OPENAI_TTS("OpenAI TTS", "tts-1 voice (alloy, nova, shimmer, echo, onyx, fable)"),
    CUSTOM_TTS("Custom Voice API", "Any POST endpoint returning MP3 audio")
}

enum class ToneMode(val label: String, val subtitle: String) {
    CASUAL("Casual", "Friendly & relaxed"),
    FORMAL("Formal", "Professional & polite"),
    SEMI_FORMAL("Semi-Formal", "Clear & balanced"),
    TRANSLATE("Translate", "Hindi/Hinglish → English")
}

enum class Difficulty(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

data class SpeakingScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val role: String,
    val difficulty: Difficulty,
    val opener: String,
    val goal: String,
    val emoji: String,
    val sampleReplies: List<String>,
    val tutorTurns: List<String>,
    val isLockedByGems: Boolean = false,
    val gemCost: Int = 0
)

data class GrammarFeedback(
    val correctedText: String,
    val tip: String,
    val hinglishHint: String = "",
    val score: Int = 90
)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val feedback: GrammarFeedback? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class DictationItem(
    val id: Long,
    val original: String,
    val rewritten: String,
    val mode: ToneMode
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class Lesson(
    val id: String,
    val title: String,
    val durationMin: Int,
    val keyPhrases: List<Pair<String, String>>,
    val summary: String,
    val speakingPrompt: String,
    val quiz: QuizQuestion,
    val xpReward: Int = 30
)

data class CourseTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val lessons: List<Lesson>
)

data class WorksheetItem(
    val id: String,
    val title: String,
    val category: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val xpReward: Int = 20,
    val gemReward: Int = 10
)

data class VocabWord(
    val word: String,
    val meaning: String,
    val hindi: String,
    val example: String,
    val category: String
)

data class IdiomItem(
    val phrase: String,
    val meaning: String,
    val hindi: String,
    val example: String
)

data class GemStoreItem(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val cost: Int
)

data class FishVoicePreset(
    val id: String,
    val title: String
)

data class SavedSampleMeta(
    val durationSec: Float,
    val transcript: String,
    val clipPath: String = "",
    val recordedAt: Long = System.currentTimeMillis()
)

data class VoiceProfile(
    val id: String,
    val name: String,
    val sampleCount: Int,
    val features: List<Float>, // averaged acoustic signature
    val gender: String = "male", // "male" or "female"
    val isPrimary: Boolean = false,
    val isAutoNamed: Boolean = false,
    val clipPaths: List<String> = emptyList(),
    val sampleMeta: List<SavedSampleMeta> = emptyList()
)

data class AppSettings(
    val aiProvider: AiProvider = AiProvider.OFFLINE,
    val apiKey: String = "",
    val customAiUrl: String = "",
    val customAiModel: String = "",
    val voiceProvider: VoiceProvider = VoiceProvider.ANDROID_TTS,
    val voiceApiKey: String = "",
    val voiceModel: String = "s3-pro-free",
    val fishBitrateKbps: Int = 128,
    val fishVoiceLang: String = "en",
    val tutorGender: String = "male", // "male" or "female"
    val autoLearnVoices: Boolean = true,
    val voiceId: String = "",
    val voiceName: String = "Default Voice",
    val customVoiceUrl: String = "",
    val alwaysOnMicInCall: Boolean = true,
    val bargeInEnabled: Boolean = true,
    val fastCallReplies: Boolean = true,
    val humanizerEnabled: Boolean = true,
    val micLanguage: String = "en-IN",
    val ignoreNoiseInCall: Boolean = true,
    val askBeforeOtherSpeaker: Boolean = true,
    val showHinglishHints: Boolean = true,
    val voiceSpeed: Float = 1.0f,
    val englishLevel: String = "Intermediate",
    val nativeLanguage: String = "Hindi", // "Hindi" or "Punjabi"
    val userLevel: String = "Not tested"
)
