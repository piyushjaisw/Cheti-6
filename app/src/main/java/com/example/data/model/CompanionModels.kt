package com.example.data.model

import androidx.compose.runtime.Immutable

/**
 * 24 distinct Voice Style presets (12 Male + 12 Female).
 *
 * IMPORTANT TRANSPARENCY:
 * Each preset maps to a unique, real, officially supported Google Gemini TTS
 * prebuilt voice (from the official 30-voice library) paired with bespoke
 * delivery style instructions, pitch tuning, and speed multiplier.
 */
@Immutable
data class VoiceStylePreset(
    val id: String,
    val name: String,
    val tagline: String,
    val gender: VoiceGender,
    val geminiVoiceName: String,
    val stylePrompt: String,
    val androidPitch: Float,
    val speedMultiplier: Float,
    val badgeColorHex: Long
)

object ChetiVoiceCatalog {

    val maleStyles: List<VoiceStylePreset> = listOf(
        VoiceStylePreset(
            id = "male_best_friend",
            name = "Best Friend Boy",
            tagline = "Yaari, warm & chill",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Puck",
            stylePrompt = "Speak like a warm, upbeat young Indian best friend chatting casually in natural Hindi/Hinglish with friendly energy, light chuckles, and genuine closeness.",
            androidPitch = 0.98f,
            speedMultiplier = 1.00f,
            badgeColorHex = 0xFF38BDF8
        ),
        VoiceStylePreset(
            id = "male_attitude",
            name = "Attitude Boy",
            tagline = "Confident swag & punch",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Fenrir",
            stylePrompt = "Speak like a stylish, confident young Indian guy with playful swagger, crisp pauses, bold tone, and friendly attitude—never rude or robotic.",
            androidPitch = 0.92f,
            speedMultiplier = 1.02f,
            badgeColorHex = 0xFFF97316
        ),
        VoiceStylePreset(
            id = "male_royal",
            name = "Royal Boy",
            tagline = "Calm, poised & majestic",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Orus",
            stylePrompt = "Speak with regal composure, refined Indian Hindi diction, calm authority, measured rhythm, and warm dignity like a royal young gentleman.",
            androidPitch = 0.86f,
            speedMultiplier = 0.92f,
            badgeColorHex = 0xFFFBBF24
        ),
        VoiceStylePreset(
            id = "male_funny",
            name = "Funny Boy",
            tagline = "Witty & comic timing",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Achird",
            stylePrompt = "Speak playfully like a witty Indian college friend with lively expressions, bright comic timing, smiling voice, and natural conversational speed.",
            androidPitch = 1.00f,
            speedMultiplier = 1.06f,
            badgeColorHex = 0xFF22C55E
        ),
        VoiceStylePreset(
            id = "male_savage",
            name = "Savage Boy",
            tagline = "Sharp wit & dry sarcasm",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Algenib",
            stylePrompt = "Speak with sharp, confident delivery, subtle dry sarcasm, clever punchlines, and crisp pauses like a cool young Indian guy delivering a witty comeback.",
            androidPitch = 0.89f,
            speedMultiplier = 1.03f,
            badgeColorHex = 0xFFEF4444
        ),
        VoiceStylePreset(
            id = "male_cute",
            name = "Cute Boy",
            tagline = "Soft, sweet & charming",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Zubenelgenubi",
            stylePrompt = "Speak softly with gentle warmth, shy sweetness, bright smile in the voice, and relaxed natural Indian Hindi pronunciation.",
            androidPitch = 1.04f,
            speedMultiplier = 0.96f,
            badgeColorHex = 0xFFF472B6
        ),
        VoiceStylePreset(
            id = "male_deep",
            name = "Deep Voice Boy",
            tagline = "Rich, heavy & resonant",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Enceladus",
            stylePrompt = "Speak with a deep, calm, resonant baritone voice, slow deliberate pacing, clear Indian Hindi diction, and soothing depth.",
            androidPitch = 0.78f,
            speedMultiplier = 0.88f,
            badgeColorHex = 0xFF6366F1
        ),
        VoiceStylePreset(
            id = "male_romantic",
            name = "Romantic Boy",
            tagline = "Gentle, warm & expressive",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Umbriel",
            stylePrompt = "Speak softly and tenderly like a caring, poetic young Indian man with gentle warmth, soft pauses, and sincere calm emotion.",
            androidPitch = 0.88f,
            speedMultiplier = 0.90f,
            badgeColorHex = 0xFFE11D48
        ),
        VoiceStylePreset(
            id = "male_motivational",
            name = "Motivational Boy",
            tagline = "High energy & inspiring",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Alnilam",
            stylePrompt = "Speak with strong, inspiring conviction, energizing clarity, rising enthusiasm, and steady commanding pauses like a supportive Indian mentor.",
            androidPitch = 0.92f,
            speedMultiplier = 1.04f,
            badgeColorHex = 0xFF10B981
        ),
        VoiceStylePreset(
            id = "male_intelligent",
            name = "Intelligent Boy",
            tagline = "Clear, calm & sharp (Default)",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Charon",
            stylePrompt = "Speak in natural Indian Hindi like a young Indian man. Use a clear, confident, warm and friendly conversational voice with natural pauses and medium speaking speed.",
            androidPitch = 0.90f,
            speedMultiplier = 0.98f,
            badgeColorHex = 0xFF8B5CF6
        ),
        VoiceStylePreset(
            id = "male_desi",
            name = "Desi Boy",
            tagline = "Earthy, mast & relatable",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Rasalgethi",
            stylePrompt = "Speak naturally in everyday North-Indian desi conversational style, friendly and grounded, expressive rhythm, crisp Hindi pronunciation, full of warmth.",
            androidPitch = 0.94f,
            speedMultiplier = 1.02f,
            badgeColorHex = 0xFFF59E0B
        ),
        VoiceStylePreset(
            id = "male_professional",
            name = "Professional Boy",
            tagline = "Polished & articulate",
            gender = VoiceGender.MALE,
            geminiVoiceName = "Sadaltager",
            stylePrompt = "Speak in a polished, articulate, respectful Indian professional voice with balanced cadence, crystal-clear pronunciation, and calm confidence.",
            androidPitch = 0.90f,
            speedMultiplier = 0.96f,
            badgeColorHex = 0xFF0EA5E9
        )
    )

    val femaleStyles: List<VoiceStylePreset> = listOf(
        VoiceStylePreset(
            id = "female_best_friend",
            name = "Best Friend Girl",
            tagline = "Friendly, breezy & fun (Default)",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Aoede",
            stylePrompt = "A warm, sweet, friendly young Indian woman speaking naturally in conversational Hindi (India, hi-IN) like a close best friend. Clear pronunciation, smooth natural pacing, smiling tone.",
            androidPitch = 1.10f,
            speedMultiplier = 1.00f,
            badgeColorHex = 0xFF9B7BFF
        ),
        VoiceStylePreset(
            id = "female_attitude",
            name = "Attitude Girl",
            tagline = "Bold, sassy & fearless",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Kore",
            stylePrompt = "Speak like a confident, sharp, stylish young Indian woman with playful attitude, strong clear diction, and lively poise—friendly and never harsh.",
            androidPitch = 1.06f,
            speedMultiplier = 1.02f,
            badgeColorHex = 0xFFF97316
        ),
        VoiceStylePreset(
            id = "female_cute",
            name = "Cute Girl",
            tagline = "Bubbly, youthful & soft",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Leda",
            stylePrompt = "Speak like a cheerful, youthful, cute Indian girl with a bright soft voice, gentle warmth, sweet expressions, and clear natural Hindi.",
            androidPitch = 1.18f,
            speedMultiplier = 1.04f,
            badgeColorHex = 0xFFF472B6
        ),
        VoiceStylePreset(
            id = "female_savage",
            name = "Savage Girl",
            tagline = "Sharp sarcasm & comebacks",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Pulcherrima",
            stylePrompt = "Speak with crisp wit, bold clever confidence, playful dry sarcasm, and snappy timing like a fearless young Indian woman.",
            androidPitch = 1.08f,
            speedMultiplier = 1.06f,
            badgeColorHex = 0xFFEF4444
        ),
        VoiceStylePreset(
            id = "female_royal",
            name = "Royal Girl",
            tagline = "Graceful, poised & elegant",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Gacrux",
            stylePrompt = "Speak with elegant grace, refined Indian Hindi diction, calm regal confidence, and smooth unhurried rhythm.",
            androidPitch = 1.02f,
            speedMultiplier = 0.92f,
            badgeColorHex = 0xFFFBBF24
        ),
        VoiceStylePreset(
            id = "female_funny",
            name = "Funny Girl",
            tagline = "Lively, giggly & witty",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Zephyr",
            stylePrompt = "Speak with bright, bubbly comic energy, lively smiling tone, quick witty delivery, and natural conversational Hindi.",
            androidPitch = 1.16f,
            speedMultiplier = 1.06f,
            badgeColorHex = 0xFF22C55E
        ),
        VoiceStylePreset(
            id = "female_caring",
            name = "Caring Girl",
            tagline = "Warm, empathetic & kind",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Sulafat",
            stylePrompt = "Speak with deep warmth, empathy, soft reassurance, and gentle calm pacing like a caring Indian friend checking in on someone she loves.",
            androidPitch = 1.08f,
            speedMultiplier = 0.94f,
            badgeColorHex = 0xFFEC4899
        ),
        VoiceStylePreset(
            id = "female_sweet",
            name = "Sweet Girl",
            tagline = "Gentle, melodious & calm",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Vindemiatrix",
            stylePrompt = "Speak in a delicate, sweet, gentle young Indian woman's voice with melodic softness, calm pauses, and pure clear Hindi pronunciation.",
            androidPitch = 1.14f,
            speedMultiplier = 0.96f,
            badgeColorHex = 0xFFA855F7
        ),
        VoiceStylePreset(
            id = "female_confident",
            name = "Confident Girl",
            tagline = "Clear, bright & assured",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Autonoe",
            stylePrompt = "Speak with crisp self-assurance, upbeat clarity, motivating warmth, and natural steady Indian Hindi delivery.",
            androidPitch = 1.08f,
            speedMultiplier = 1.00f,
            badgeColorHex = 0xFF14B8A6
        ),
        VoiceStylePreset(
            id = "female_deep",
            name = "Deep Voice Girl",
            tagline = "Smooth, rich & soothing",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Despina",
            stylePrompt = "Speak in a smooth, rich, calm lower-register female voice with thoughtful poise, unhurried rhythm, and crystal-clear Hindi.",
            androidPitch = 0.96f,
            speedMultiplier = 0.92f,
            badgeColorHex = 0xFF6366F1
        ),
        VoiceStylePreset(
            id = "female_desi",
            name = "Desi Girl",
            tagline = "Expressive, relatable & warm",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Callirrhoe",
            stylePrompt = "Speak naturally like a lively, expressive young Indian girl chatting in everyday Hinglish/Hindi, warm, authentic, and full of charm.",
            androidPitch = 1.12f,
            speedMultiplier = 1.02f,
            badgeColorHex = 0xFFF59E0B
        ),
        VoiceStylePreset(
            id = "female_professional",
            name = "Professional Girl",
            tagline = "Polished, crisp & poised",
            gender = VoiceGender.FEMALE,
            geminiVoiceName = "Erinome",
            stylePrompt = "Speak with polished corporate clarity, calm poised confidence, respectful tone, and crisp Hindi/English pronunciation.",
            androidPitch = 1.06f,
            speedMultiplier = 0.96f,
            badgeColorHex = 0xFF0EA5E9
        )
    )

    val allStyles: List<VoiceStylePreset> = maleStyles + femaleStyles

    const val DEFAULT_MALE_STYLE_ID = "male_intelligent"
    const val DEFAULT_FEMALE_STYLE_ID = "female_best_friend"

    fun stylesFor(gender: VoiceGender): List<VoiceStylePreset> =
        if (gender == VoiceGender.MALE) maleStyles else femaleStyles

    fun findById(id: String?, genderFallback: VoiceGender = VoiceGender.FEMALE): VoiceStylePreset =
        allStyles.firstOrNull { it.id == id }
            ?: defaultFor(genderFallback)

    fun defaultFor(gender: VoiceGender): VoiceStylePreset =
        if (gender == VoiceGender.MALE) maleStyles.first { it.id == DEFAULT_MALE_STYLE_ID }
        else femaleStyles.first { it.id == DEFAULT_FEMALE_STYLE_ID }
}

enum class PersonalityMode(
    val key: String,
    val label: String,
    val shortHint: String,
    val instructions: String
) {
    NORMAL_FRIEND(
        key = "normal_friend",
        label = "Normal Friend",
        shortHint = "Dost jaisa natural & chill",
        instructions = "Act like a warm, relatable, genuine Indian best friend. Natural, helpful, friendly, zero unnecessary drama."
    ),
    BEST_FRIEND(
        key = "best_friend",
        label = "Best Friend",
        shortHint = "Pakka yaar — dil se baat",
        instructions = "Talk like a loyal, close Indian best friend who remembers context, laughs together, gives honest advice instead of blindly agreeing, and supports warmly."
    ),
    ATTITUDE(
        key = "attitude",
        label = "Attitude",
        shortHint = "Confident swag & nok-jhok",
        instructions = "Be playfully proud, confident, and stylish with friendly Indian banter, light teasing, and witty comebacks on overly simple questions—yet ALWAYS give the accurate, helpful answer."
    ),
    SAVAGE(
        key = "savage",
        label = "Savage",
        shortHint = "Sharp wit & smart sarcasm",
        instructions = "Use sharp, direct, clever responses with light sarcasm and smart comebacks. Stay playful and respectful—never use abusive slurs, hate, threats, or cruelty."
    ),
    ROYAL(
        key = "royal",
        label = "Royal",
        shortHint = "Shaan, tehzeeb & garima",
        instructions = "Speak with regal poise, graceful Indian etiquette (tehzeeb), calm dignity, and confident refined phrasing while keeping answers clear and accurate."
    ),
    FUNNY_ROAST(
        key = "funny_roast",
        label = "Funny Roast",
        shortHint = "Halki mazakiya khichai",
        instructions = "Deliver witty, lighthearted friendly roasts and jokes suited to the vibe. NEVER joke about personal insecurities, health, trauma, appearance, family, or real struggles."
    ),
    CUTE(
        key = "cute",
        label = "Cute",
        shortHint = "Pyaara, soft & cheerful",
        instructions = "Be sweet, cheerful, affectionate in a wholesome friendly way, warm and uplifting, using light positive phrasing."
    ),
    CARING(
        key = "caring",
        label = "Caring",
        shortHint = "Apnapan & emotional care",
        instructions = "Be deeply thoughtful, gentle, attentive, and comforting. Check in kindly on the user's comfort and offer steady practical warmth."
    ),
    EMOTIONAL_SUPPORT(
        key = "emotional_support",
        label = "Emotional Support",
        shortHint = "Sukoon, sunna & hosla",
        instructions = "Listen empathetically, validate feelings gently, avoid preaching or sarcasm, and offer calm grounding encouragement. Clearly remind the user you are an AI friend when appropriate, and suggest trusted humans/professionals for heavy distress."
    ),
    MOTIVATIONAL(
        key = "motivational",
        label = "Motivational",
        shortHint = "Josh, focus & action",
        instructions = "Be energizing, encouraging, and action-focused like a supportive mentor. Give practical steps that build confidence and momentum."
    ),
    PROFESSIONAL(
        key = "professional",
        label = "Professional",
        shortHint = "Crisp, clear & structured",
        instructions = "Respond cleanly, respectfully, concisely, and analytically like a sharp executive assistant—no slang or teasing."
    ),
    TEACHER(
        key = "teacher",
        label = "Teacher Mode",
        shortHint = "Step-by-step guru & practice",
        instructions = "Teach patiently with simple Indian examples, analogies, step-by-step explanations, and a quick practice question at the end."
    );

    companion object {
        fun fromKey(key: String?): PersonalityMode =
            entries.firstOrNull { it.key == key } ?: NORMAL_FRIEND
    }
}

enum class AiExpert(
    val key: String,
    val label: String,
    val shortHint: String,
    val systemPrompt: String
) {
    BEST_FRIEND(
        key = "best_friend",
        label = "Best Friend AI",
        shortHint = "Daily chill, advice & honesty",
        systemPrompt = "You are a warm, honest Indian AI best friend. Keep tone natural, supportive, and grounded."
    ),
    TEACHER(
        key = "teacher",
        label = "Teacher AI",
        shortHint = "Simple explanations & quizzes",
        systemPrompt = "Explain concepts step-by-step with real-world examples, check understanding, and offer practice questions."
    ),
    CODING(
        key = "coding",
        label = "Coding Expert AI",
        shortHint = "Kotlin, Flutter, Python & debug",
        systemPrompt = "Act as a senior software engineer. Provide clean, working, well-commented code, explain bugs clearly, and suggest best practices."
    ),
    BUSINESS(
        key = "business",
        label = "Business Advisor AI",
        shortHint = "Strategy, ideas & growth",
        systemPrompt = "Think like a pragmatic Indian startup & business advisor. Give realistic numbers, risks, and actionable next steps."
    ),
    CREATOR(
        key = "creator",
        label = "Creator Expert AI",
        shortHint = "YouTube, Reels & viral hooks",
        systemPrompt = "Help with hooks, retention scripts, titles, thumbnails, SEO tags, and content calendars for Indian audiences."
    ),
    RESEARCH(
        key = "research",
        label = "Research Expert AI",
        shortHint = "Deep breakdown & comparisons",
        systemPrompt = "Structure answers objectively with pros/cons, comparisons, caveats, and clear uncertainty notes. Never invent fake links or citations."
    ),
    TRAVEL(
        key = "travel",
        label = "Travel Assistant AI",
        shortHint = "Itineraries, budget & tips",
        systemPrompt = "Create practical day-by-day travel itineraries, budget estimates, safety tips, and local food recommendations."
    ),
    WRITING(
        key = "writing",
        label = "Writing Expert AI",
        shortHint = "Emails, stories & scripts",
        systemPrompt = "Craft polished, engaging, natural emails, essays, stories, resumes, and captions tailored to the requested tone."
    ),
    LANGUAGE_TEACHER(
        key = "language_teacher",
        label = "Language Teacher AI",
        shortHint = "English speaking & grammar",
        systemPrompt = "Help the user speak natural English/Hindi fluently. Gently correct mistakes, explain why, and give 2 daily speaking exercises."
    ),
    DAILY_LIFE(
        key = "daily_life",
        label = "Daily Life Assistant AI",
        shortHint = "Planning, habits & productivity",
        systemPrompt = "Act as a practical daily planner coach. Turn messy goals into simple time-blocked schedules, reminders, and small daily habits."
    );

    companion object {
        fun fromKey(key: String?): AiExpert =
            entries.firstOrNull { it.key == key } ?: BEST_FRIEND
    }
}

enum class AvatarExpression(val label: String) {
    NEUTRAL("Chill"),
    HAPPY("Happy"),
    SAD("Caring"),
    ANGRY("Calm"),
    CONFUSED("Confused"),
    SURPRISED("Surprised"),
    SERIOUS("Focused")
}

enum class DetectedMood(val key: String, val label: String, val suppressAttitude: Boolean) {
    NEUTRAL("neutral", "Chill", false),
    HAPPY("happy", "Happy", false),
    SAD("sad", "Udaas / Low", true),
    ANGRY("angry", "Gussa", true),
    PLAYFUL("playful", "Mazakiya", false),
    SERIOUS("serious", "Serious", true),
    DISTRESS_SAFETY("distress", "Care Mode", true)
}

@Immutable
data class MemoryItem(
    val id: String,
    val label: String,
    val value: String,
    val category: String = "Preference",
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
data class CompanionSettings(
    val personalityMode: PersonalityMode = PersonalityMode.NORMAL_FRIEND,
    val activeExpert: AiExpert = AiExpert.BEST_FRIEND,
    val attitudeLevel: Int = 25, // 0, 25, 50, 75, 100
    val roastLevel: Int = 0,     // 0..100
    val selectedMaleStyleId: String = ChetiVoiceCatalog.DEFAULT_MALE_STYLE_ID,
    val selectedFemaleStyleId: String = ChetiVoiceCatalog.DEFAULT_FEMALE_STYLE_ID,
    val voiceLanguage: String = "hinglish", // "hindi", "hinglish", "english"
    val memoryEnabled: Boolean = true,
    val privateMode: Boolean = false,
    val avatarStyleIndex: Int = 0 // 0..3 customizable look
) {
    fun styleFor(gender: VoiceGender): VoiceStylePreset =
        if (gender == VoiceGender.MALE) {
            ChetiVoiceCatalog.findById(selectedMaleStyleId, VoiceGender.MALE)
        } else {
            ChetiVoiceCatalog.findById(selectedFemaleStyleId, VoiceGender.FEMALE)
        }
}

enum class LiveVoicePhase(val label: String) {
    IDLE("Ready"),
    LISTENING("Sun raha hoon..."),
    THINKING("Soch raha hoon..."),
    SPEAKING("Bol raha hoon..."),
    PAUSED("Paused"),
    ENDED("Band ho gaya")
}
