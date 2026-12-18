package com.example.data.model

import androidx.compose.runtime.Immutable

enum class GeminiModel(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val description: String
) {
    HYDROGEN_4(
        id = "gemini-4-hydrogen",
        displayName = "Gemini 4 Hydrogen",
        shortLabel = "4 Hydrogen",
        description = "Tez aur intelligent (default)"
    ),
    FLASH_LITE_3_5(
        id = "gemini-3.5-flash-lite",
        displayName = "Gemini 3.5 Flash Lite",
        shortLabel = "3.5 Lite",
        description = "Sabse fast aur lightweight"
    ),
    FLASH_3_8(
        id = "gemini-3.8-flash",
        displayName = "Gemini 3.8 Flash",
        shortLabel = "3.8 Flash",
        description = "Balanced general-use model"
    ),
    ARGON_4(
        id = "gemini-4-argon",
        displayName = "Gemini 4 Argon",
        shortLabel = "4 Argon",
        description = "Complex reasoning (Blaze plan)"
    );

    companion object {
        fun fromId(id: String?): GeminiModel =
            entries.firstOrNull { it.id == id } ?: HYDROGEN_4
    }
}

enum class ReplyLanguage(
    val key: String,
    val label: String,
    val instruction: String
) {
    AUTO(
        key = "auto",
        label = "Auto",
        instruction = "Reply in the same language the user writes in (Hindi, Hinglish, or English)."
    ),
    HINDI(
        key = "hindi",
        label = "Hindi",
        instruction = "Always reply in clear, natural Hindi written in Devanagari script."
    ),
    HINGLISH(
        key = "hinglish",
        label = "Hinglish",
        instruction = "Always reply in friendly Hinglish (Hindi written in English/Roman letters)."
    ),
    ENGLISH(
        key = "english",
        label = "English",
        instruction = "Always reply in clear, natural English."
    );

    companion object {
        fun fromKey(key: String?): ReplyLanguage =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class ChetiAccentTheme(
    val key: String,
    val label: String,
    val startHex: Long,
    val endHex: Long
) {
    PURPLE("purple", "Neon Purple", 0xFF9B7BFF, 0xFF6D4CE6),
    OCEAN("ocean", "Ocean Cyan", 0xFF38BDF8, 0xFF0284C7),
    EMERALD("emerald", "Emerald", 0xFF34D399, 0xFF059669),
    SUNSET("sunset", "Sunset", 0xFFFB923C, 0xFFE11D48),
    ROSE("rose", "Rose Neon", 0xFFF472B6, 0xFF9333EA);

    companion object {
        fun fromKey(key: String?): ChetiAccentTheme =
            entries.firstOrNull { it.key == key } ?: PURPLE
    }
}

enum class ChatPersona(
    val key: String,
    val label: String,
    val shortHint: String,
    val systemPrompt: String
) {
    GENERAL(
        key = "general",
        label = "General",
        shortHint = "All-rounder dost",
        systemPrompt = ""
    ),
    CODER(
        key = "coder",
        label = "Coder",
        shortHint = "Clean code & debugging",
        systemPrompt = "Act as a senior software engineer. Write clean, production-ready, well-commented code. Explain bugs clearly and suggest best practices."
    ),
    TEACHER(
        key = "teacher",
        label = "Teacher",
        shortHint = "Simple step-by-step",
        systemPrompt = "Act as a patient, friendly teacher. Break complex topics into simple step-by-step explanations using everyday Indian examples and analogies."
    ),
    WRITER(
        key = "writer",
        label = "Writer",
        shortHint = "Emails, scripts & copy",
        systemPrompt = "Act as a sharp creative writer and editor. Craft clear, engaging, well-structured writing suited to the exact tone and audience requested."
    ),
    BUSINESS(
        key = "business",
        label = "Business",
        shortHint = "Strategy & growth",
        systemPrompt = "Act as a practical business advisor with strong awareness of the Indian market. Give actionable plans, numbers, risks, and clear next steps."
    );

    companion object {
        fun fromKey(key: String?): ChatPersona =
            entries.firstOrNull { it.key == key } ?: GENERAL
    }
}

@Immutable
data class AppSettings(
    val userName: String = "Dost",
    val model: GeminiModel = GeminiModel.HYDROGEN_4,
    val replyLanguage: ReplyLanguage = ReplyLanguage.AUTO,
    val temperature: Float = 0.7f,
    val customSystemPrompt: String = "",
    val darkTheme: Boolean = true,
    val accentTheme: ChetiAccentTheme = ChetiAccentTheme.PURPLE,
    val persona: ChatPersona = ChatPersona.GENERAL,
    val messageFontSizeSp: Float = 15f,
    val speechRate: Float = 1.0f
)

@Immutable
data class AttachmentItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isImage: Boolean,
    val base64Data: String = "",
    val textContent: String = "",
    val localPreviewUri: String? = null
)

@Immutable
data class GroundingSource(
    val title: String,
    val uri: String
)

enum class MessageRole(val key: String) {
    USER("user"),
    MODEL("model");

    companion object {
        fun fromKey(key: String): MessageRole =
            if (key == "user") USER else MODEL
    }
}

@Immutable
data class ChatMessage(
    val id: String,
    val chatId: String,
    val role: MessageRole,
    val text: String,
    val attachments: List<AttachmentItem> = emptyList(),
    val sources: List<GroundingSource> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)

@Immutable
data class ChatSession(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean = false
)
