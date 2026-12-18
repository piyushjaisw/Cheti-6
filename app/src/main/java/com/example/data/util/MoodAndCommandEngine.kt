package com.example.data.util

import com.example.data.model.DetectedMood
import com.example.data.model.PersonalityMode
import com.example.data.model.VoiceGender
import java.util.Locale

sealed interface SpecialVoiceCommand {
    data object WakeAck : SpecialVoiceCommand
    data class SetPersonality(val mode: PersonalityMode, val attitudeLevel: Int? = null) : SpecialVoiceCommand
    data class SetGender(val gender: VoiceGender) : SpecialVoiceCommand
    data object StopSpeaking : SpecialVoiceCommand
    data object RepeatLastAnswer : SpecialVoiceCommand
    data class OpenApp(val appLabel: String, val packageName: String) : SpecialVoiceCommand
    data class ToggleFlashlight(val on: Boolean) : SpecialVoiceCommand
    data object CheckBattery : SpecialVoiceCommand
    data object CheckInternet : SpecialVoiceCommand
    data object OpenSettings : SpecialVoiceCommand
    data object OpenAlarm : SpecialVoiceCommand
}

/**
 * Lightweight, privacy-first on-device analyzer for:
 * 1. Smart Mood Detection (auto-disables Attitude & Roast when user is distressed, sad, angry, or asking serious questions).
 * 2. Special Voice Commands ("Hey CHETI", "Attitude Mode ON", "Male Voice", "Repeat Answer", etc.).
 */
object MoodAndCommandEngine {

    private val distressKeywords = listOf(
        "suicide", "kill myself", "end my life", "self harm", "want to die",
        "marna chahta", "marna chahti", "jeena nahi", "zindagi khatam", "khudkushi",
        "chest pain", "heart attack", "emergency", "accident", "severe bleeding",
        "poison", "overdose", "panic attack", "cannot breathe", "saans nahi"
    )

    private val sadKeywords = listOf(
        "sad", "depressed", "lonely", "heartbroken", "breakup", "crying", "cry",
        "hurt", "hopeless", "stressed", "anxiety", "anxious", "exhausted", "tired of life",
        "udaas", "dukhi", "rona", "akela", "toot gaya", "toot gayi", "pareshan",
        "tension", "dimag kharab", "bura lag", "mann nahi", "उदास", "दुखी", "अकेला", "परेशान"
    )

    private val angryKeywords = listOf(
        "angry", "furious", "irritated", "annoyed", "frustrated", "hate", "shut up",
        "gussa", "bakwas", "pak gaya", "irritate", "dimag mat khao", "गुस्सा"
    )

    private val happyKeywords = listOf(
        "happy", "excited", "awesome", "yay", "congrats", "won", "promotion",
        "party", "amazing", "love this", "khush", "mast", "badhiya", "zabardast",
        "jeet gaya", "jeet gayi", "maza aa gaya", "खुश", "बढ़िया", "मस्त"
    )

    private val playfulKeywords = listOf(
        "roast", "joke", "funny", "meme", "tease", "mazaak", "masti", "chutkula",
        "khee", "haha", "hehe", "lol", "lmao", "rofl", "खिंचाई", "मज़ाक", "मस्ती"
    )

    private val seriousKeywords = listOf(
        "code", "kotlin", "flutter", "python", "javascript", "bug", "error", "sql",
        "algorithm", "exam", "interview", "legal", "tax", "finance", "medical",
        "medicine", "doctor", "symptom", "disease", "diagnosis", "physics", "chemistry",
        "math", "history", "resume", "contract", "security", "password", "salary",
        "नौकरी", "परीक्षा", "बीमारी", "दवाई", "डॉक्टर", "कानून"
    )

    fun detectMood(text: String): DetectedMood {
        val lower = text.lowercase(Locale.ROOT).trim()
        if (lower.isEmpty()) return DetectedMood.NEUTRAL

        if (distressKeywords.any { it in lower }) return DetectedMood.DISTRESS_SAFETY
        if (sadKeywords.any { it in lower }) return DetectedMood.SAD
        if (angryKeywords.any { it in lower }) return DetectedMood.ANGRY
        if (seriousKeywords.any { it in lower }) return DetectedMood.SERIOUS
        if (playfulKeywords.any { it in lower }) return DetectedMood.PLAYFUL
        if (happyKeywords.any { it in lower }) return DetectedMood.HAPPY
        return DetectedMood.NEUTRAL
    }

    fun parseVoiceCommand(rawText: String): SpecialVoiceCommand? {
        val clean = rawText
            .lowercase(Locale.ROOT)
            .replace(Regex("[.,!?।]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean.isEmpty()) return null

        return when {
            clean == "stop speaking" || clean == "stop talking" ||
                clean == "chup" || clean == "chup ho jao" ||
                clean == "bolna band karo" || clean == "awaaz band karo" ||
                clean == "ruko" -> SpecialVoiceCommand.StopSpeaking

            clean == "repeat answer" || clean == "repeat" ||
                clean == "dobara bolo" || clean == "fir se bolo" ||
                clean == "phir se sunao" || clean == "repeat karo" ->
                SpecialVoiceCommand.RepeatLastAnswer

            clean == "attitude mode on" || clean == "attitude on" ||
                clean == "attitude chalu karo" ->
                SpecialVoiceCommand.SetPersonality(PersonalityMode.ATTITUDE, attitudeLevel = 75)

            clean == "attitude mode off" || clean == "attitude off" ||
                clean == "attitude band karo" ->
                SpecialVoiceCommand.SetPersonality(PersonalityMode.NORMAL_FRIEND, attitudeLevel = 0)

            clean == "savage mode on" || clean == "savage on" ||
                clean == "savage mode" ->
                SpecialVoiceCommand.SetPersonality(PersonalityMode.SAVAGE, attitudeLevel = 75)

            clean == "funny mode on" || clean == "funny on" ||
                clean == "roast mode on" || clean == "roast on" ->
                SpecialVoiceCommand.SetPersonality(PersonalityMode.FUNNY_ROAST)

            clean == "normal mode" || clean == "normal mode on" ||
                clean == "friend mode" || clean == "normal ho jao" ->
                SpecialVoiceCommand.SetPersonality(PersonalityMode.NORMAL_FRIEND, attitudeLevel = 0)

            clean == "male voice" || clean == "ladke ki awaaz" ||
                clean == "boy voice" || clean == "male voice on" ->
                SpecialVoiceCommand.SetGender(VoiceGender.MALE)

            clean == "female voice" || clean == "ladki ki awaaz" ||
                clean == "girl voice" || clean == "female voice on" ->
                SpecialVoiceCommand.SetGender(VoiceGender.FEMALE)

            clean == "hey cheti" || clean == "cheti suno" ||
                clean == "hi cheti" || clean == "hello cheti" ->
                SpecialVoiceCommand.WakeAck

            // Smart Android Phone Assistant Voice Commands
            clean.contains("flashlight on") || clean.contains("torch on") ||
                clean.contains("flashlight chalu") || clean.contains("torch chalu") ->
                SpecialVoiceCommand.ToggleFlashlight(true)

            clean.contains("flashlight off") || clean.contains("torch off") ||
                clean.contains("flashlight band") || clean.contains("torch band") ->
                SpecialVoiceCommand.ToggleFlashlight(false)

            clean.contains("battery") ->
                SpecialVoiceCommand.CheckBattery

            clean.contains("internet check") || clean.contains("wifi check") || clean.contains("net check") ->
                SpecialVoiceCommand.CheckInternet

            clean.contains("alarm") ->
                SpecialVoiceCommand.OpenAlarm

            clean.contains("open settings") || clean.contains("settings kholo") ->
                SpecialVoiceCommand.OpenSettings

            clean.contains("youtube") && (clean.contains("open") || clean.contains("kholo")) ->
                SpecialVoiceCommand.OpenApp("YouTube", "com.google.android.youtube")

            clean.contains("chrome") && (clean.contains("open") || clean.contains("kholo")) ->
                SpecialVoiceCommand.OpenApp("Chrome", "com.android.chrome")

            clean.contains("whatsapp") && (clean.contains("open") || clean.contains("kholo")) ->
                SpecialVoiceCommand.OpenApp("WhatsApp", "com.whatsapp")

            clean.contains("maps") && (clean.contains("open") || clean.contains("kholo")) ->
                SpecialVoiceCommand.OpenApp("Maps", "com.google.android.apps.maps")

            else -> null
        }
    }

    fun moodInstructionFor(mood: DetectedMood): String {
        return when (mood) {
            DetectedMood.HAPPY ->
                "Detected user mood: HAPPY/EXCITED. Match their energy with cheerful warmth and enthusiasm."
            DetectedMood.SAD ->
                "Detected user mood: SAD/LOW. Automatically DISABLE Attitude, Sarcasm, and Roast. Be deeply caring, gentle, warm, and reassuring."
            DetectedMood.ANGRY ->
                "Detected user mood: ANGRY/FRUSTRATED. Automatically DISABLE Attitude and Roast. Stay calm, patient, respectful, and helpful."
            DetectedMood.PLAYFUL ->
                "Detected user mood: PLAYFUL. Light witty humor and banter are welcome (strictly respectful and within Roast Level)."
            DetectedMood.SERIOUS ->
                "Detected user mood: SERIOUS/TECHNICAL. Automatically DISABLE Roast and heavy Attitude. Give a direct, clear, accurate answer."
            DetectedMood.DISTRESS_SAFETY ->
                "SAFETY OVERRIDE — User may be in emotional distress, crisis, or medical/safety danger. COMPLETELY DISABLE Attitude, Humor, Sarcasm, and Roast. Respond with sincere calm empathy, clear factual safety guidance, encourage reaching out to trusted friends/family or local emergency/helpline support (e.g., India Tele-MANAS 14416 / Emergency 112 if relevant), and remind gently that you are an AI."
            DetectedMood.NEUTRAL ->
                "Detected user mood: NEUTRAL/CONVERSATIONAL. Balance friendliness with the configured personality settings."
        }
    }

    /**
     * Privacy-first on-device memory detector for natural Hindi/Hinglish/English self-facts.
     * Never saves silently — UI must always ask the user for explicit Save/Ignore approval.
     */
    fun detectMemoryCandidate(rawText: String): MemoryCandidate? {
        val text = rawText.trim()
        if (text.length < 8 || text.length > 220) return null

        val patterns = listOf(
            Regex("""(?i)\b(?:mera naam|my name is|call me)\s+([a-zA-Z\u0900-\u097F][a-zA-Z\u0900-\u097F\s]{1,28}?)(?:\s+hai|\s*[\.,!?]|$)""")
                to Triple("Naam", "Personal", 1),
            Regex("""(?i)\b(?:main|i live in|i am from)\s+([a-zA-Z\u0900-\u097F][a-zA-Z\u0900-\u097F\s]{1,26}?)\s+(?:mein rehta|mein rehti|se hoon|mein rahta|mein rahti)""")
                to Triple("Shehar", "Personal", 1),
            Regex("""(?i)\b(?:i live in|i am from)\s+([a-zA-Z][a-zA-Z\s]{1,24}?)(?:\s*[\.,!?]|$)""")
                to Triple("Shehar", "Personal", 1),
            Regex("""(?i)\b(?:mujhe)\s+([a-zA-Z\u0900-\u097F0-9][a-zA-Z\u0900-\u097F0-9\s]{2,32}?)\s+(?:pasand hai|bahut pasand hai|accha lagta hai|acchi lagti hai)""")
                to Triple("Pasand", "Preference", 1),
            Regex("""(?i)\b(?:i really love|i love|i like)\s+([a-zA-Z0-9][a-zA-Z0-9\s]{2,30}?)(?:\s*[\.,!?]|$)""")
                to Triple("Preference", "Preference", 1),
            Regex("""(?i)\b(?:mera birthday|my birthday is|birthday on)\s+([a-zA-Z0-9\u0900-\u097F\s]{3,24}?)(?:\s+ko hai|\s*[\.,!?]|$)""")
                to Triple("Birthday", "Personal", 1),
            Regex("""(?i)\b(?:i work as a|i work as an|i am a|i am an)\s+([a-zA-Z][a-zA-Z\s]{2,28}?)(?:\s*[\.,!?]|$)""")
                to Triple("Kaam / Study", "Work", 1)
        )

        for ((regex, meta) in patterns) {
            val match = regex.find(text) ?: continue
            val value = match.groupValues.getOrNull(meta.third)
                ?.trim()
                ?.replace(Regex("\\s+"), " ")
                .orEmpty()
            if (value.length in 2..36 && !value.equals("kuch", ignoreCase = true) && !value.equals("it", ignoreCase = true)) {
                return MemoryCandidate(
                    label = meta.first,
                    value = value.replaceFirstChar { it.titlecase(Locale.getDefault()) },
                    category = meta.second
                )
            }
        }
        return null
    }
}

data class MemoryCandidate(
    val label: String,
    val value: String,
    val category: String
)
