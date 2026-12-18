package com.example.data.model

import androidx.compose.runtime.Immutable

enum class VoiceGender(
    val key: String,
    val label: String,
    val shortLabel: String,
    val androidPitch: Float
) {
    FEMALE(
        key = "female",
        label = "Female (महिला)",
        shortLabel = "Female",
        androidPitch = 1.10f
    ),
    MALE(
        key = "male",
        label = "Male (पुरुष)",
        shortLabel = "Male",
        androidPitch = 0.90f
    );

    companion object {
        fun fromKey(key: String?): VoiceGender =
            entries.firstOrNull { it.key == key } ?: FEMALE
    }
}

enum class VoiceEngine(
    val key: String,
    val label: String,
    val subtitle: String
) {
    GEMINI_AUTO_BACKUP(
        key = "gemini_auto",
        label = "Gemini + Backup",
        subtitle = "Gemini TTS primary, fail hone par Android TTS"
    ),
    GEMINI_ONLY(
        key = "gemini",
        label = "Gemini TTS",
        subtitle = "Sirf Google Gemini natural voice"
    ),
    ANDROID_NATIVE(
        key = "android",
        label = "Android TTS",
        subtitle = "Offline device Hindi voice"
    );

    companion object {
        fun fromKey(key: String?): VoiceEngine =
            entries.firstOrNull { it.key == key } ?: GEMINI_AUTO_BACKUP
    }
}

enum class GeminiVoice(
    val voiceName: String,
    val label: String,
    val description: String,
    val category: VoiceGender
) {
    // Female Hindi voice options
    AOEDE(
        voiceName = "Aoede",
        label = "Aoede",
        description = "Sweet & breezy (Default)",
        category = VoiceGender.FEMALE
    ),
    LEDA(
        voiceName = "Leda",
        label = "Leda",
        description = "Youthful & soft",
        category = VoiceGender.FEMALE
    ),
    SULAFAT(
        voiceName = "Sulafat",
        label = "Sulafat",
        description = "Warm & friendly",
        category = VoiceGender.FEMALE
    ),
    VINDEMIATRIX(
        voiceName = "Vindemiatrix",
        label = "Vindemiatrix",
        description = "Gentle & clear",
        category = VoiceGender.FEMALE
    ),

    // Male Hindi voice options
    CHARON(
        voiceName = "Charon",
        label = "Charon",
        description = "Confident & calm (Default)",
        category = VoiceGender.MALE
    ),
    PUCK(
        voiceName = "Puck",
        label = "Puck",
        description = "Upbeat & friendly",
        category = VoiceGender.MALE
    ),
    FENRIR(
        voiceName = "Fenrir",
        label = "Fenrir",
        description = "Energetic & bold",
        category = VoiceGender.MALE
    ),
    KORE(
        voiceName = "Kore",
        label = "Kore",
        description = "Firm & strong tone",
        category = VoiceGender.MALE
    );

    companion object {
        fun fromName(name: String?, fallback: GeminiVoice = AOEDE): GeminiVoice =
            entries.firstOrNull { it.voiceName.equals(name, ignoreCase = true) } ?: fallback

        fun forGender(gender: VoiceGender): List<GeminiVoice> =
            entries.filter { it.category == gender }

        fun defaultFor(gender: VoiceGender): GeminiVoice =
            if (gender == VoiceGender.MALE) CHARON else AOEDE
    }
}

enum class VoiceSpeed(
    val key: String,
    val label: String,
    val geminiPlaybackRate: Float,
    val androidSpeechRate: Float
) {
    SLOW(
        key = "slow",
        label = "Slow",
        geminiPlaybackRate = 0.86f,
        androidSpeechRate = 0.38f
    ),
    NORMAL(
        key = "normal",
        label = "Normal",
        geminiPlaybackRate = 1.0f,
        androidSpeechRate = 0.46f
    ),
    FAST(
        key = "fast",
        label = "Fast",
        geminiPlaybackRate = 1.18f,
        androidSpeechRate = 0.62f
    );

    companion object {
        fun fromKey(key: String?): VoiceSpeed =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class VoicePlaybackStatus {
    IDLE,
    LOADING,
    PLAYING,
    PAUSED,
    ERROR
}

enum class ActiveTtsEngine {
    NONE,
    GEMINI,
    ANDROID
}

@Immutable
data class VoiceSettings(
    val engine: VoiceEngine = VoiceEngine.GEMINI_AUTO_BACKUP,
    val gender: VoiceGender = VoiceGender.FEMALE,
    val femaleVoice: GeminiVoice = GeminiVoice.AOEDE,
    val maleVoice: GeminiVoice = GeminiVoice.CHARON,
    val languageCode: String = "hi-IN",
    val speed: VoiceSpeed = VoiceSpeed.NORMAL,
    val volumePercent: Int = 120, // 50..200 (100 = Normal, 101..200 = Loudness Boost)
    val autoSpeak: Boolean = false,
    val backupTtsEnabled: Boolean = true
) {
    val activeVoice: GeminiVoice
        get() = if (gender == VoiceGender.MALE) maleVoice else femaleVoice

    val geminiVoice: GeminiVoice
        get() = activeVoice

    val androidPitch: Float
        get() = gender.androidPitch
}

@Immutable
data class VoicePlaybackState(
    val status: VoicePlaybackStatus = VoicePlaybackStatus.IDLE,
    val messageId: String? = null,
    val activeEngine: ActiveTtsEngine = ActiveTtsEngine.NONE,
    val activeVoiceName: String = "",
    val activeGender: VoiceGender = VoiceGender.FEMALE,
    val currentChunkIndex: Int = 0,
    val totalChunks: Int = 0,
    val statusMessage: String? = null,
    val usedBackup: Boolean = false
)

@Immutable
data class AndroidVoiceInfo(
    val initialized: Boolean = false,
    val available: Boolean = false,
    val hindiAvailable: Boolean = false,
    val preferredGenderAvailable: Boolean = false,
    val gender: VoiceGender = VoiceGender.FEMALE,
    val selectedVoiceName: String = "Checking...",
    val statusLabel: String = "Device voice check ho rahi hai..."
)
