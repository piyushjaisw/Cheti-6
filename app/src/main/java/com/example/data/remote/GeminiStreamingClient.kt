package com.example.data.remote

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.model.AppSettings
import com.example.data.model.AttachmentItem
import com.example.data.model.ChatMessage
import com.example.data.model.CompanionSettings
import com.example.data.model.DetectedMood
import com.example.data.model.GeminiModel
import com.example.data.model.GroundingSource
import com.example.data.model.MemoryItem
import com.example.data.model.MessageRole
import com.example.data.util.MoodAndCommandEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "GeminiAiClient"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_BYTES = 20L * 1024L * 1024L
private const val MAX_IMAGE_DIMENSION = 1600

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface GeminiStreamResult {
    data object Completed : GeminiStreamResult
    data object Cancelled : GeminiStreamResult
    data class Error(val message: String) : GeminiStreamResult
}

/**
 * Gemini streaming client backed by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic failover to
 * `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) on transient errors.
 */
class GeminiStreamingClient {

    private val cancelRequested = AtomicBoolean(false)

    private val titleSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise 3 to 5 word chat title matching user language")
        )
    )

    private val suggestionsSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.string(description = "Short follow-up question under 48 characters"),
                description = "Exactly 3 contextual follow-up questions in the user's language"
            )
        )
    )

    private fun thinkingLevelFor(modelName: String): ThinkingLevel =
        if (modelName == GeminiModel.FLASH_LITE_3_5.id) ThinkingLevel.MINIMAL
        else ThinkingLevel.LOW

    private val primaryTitleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiModel.HYDROGEN_4.id,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = titleSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackTitleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiModel.FLASH_LITE_3_5.id,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = titleSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val primarySuggestionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiModel.HYDROGEN_4.id,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = suggestionsSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackSuggestionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GeminiModel.FLASH_LITE_3_5.id,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = suggestionsSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun createChatModel(
        modelName: String,
        temperature: Float,
        systemText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            this.temperature = temperature.coerceIn(0f, 1.5f)
            thinkingConfig = thinkingConfig {
                thinkingLevel = thinkingLevelFor(modelName)
            }
        },
        systemInstruction = content {
            text(systemText)
        }
    )

    fun cancelActiveStream() {
        cancelRequested.set(true)
    }

    suspend fun streamChat(
        settings: AppSettings,
        history: List<ChatMessage>,
        companionSettings: CompanionSettings = CompanionSettings(),
        detectedMood: DetectedMood = DetectedMood.NEUTRAL,
        memories: List<MemoryItem> = emptyList(),
        isLiveVoiceTurn: Boolean = false,
        onChunk: suspend (String) -> Unit,
        @Suppress("UNUSED_PARAMETER") onSources: suspend (List<GroundingSource>) -> Unit
    ): GeminiStreamResult = withContext(Dispatchers.IO) {
        cancelRequested.set(false)
        val systemText = buildSystemInstruction(
            settings = settings,
            companion = companionSettings,
            mood = detectedMood,
            memories = memories,
            isLiveVoiceTurn = isLiveVoiceTurn
        )

        val validContents = history
            .filter { !it.isError && (it.text.isNotBlank() || it.attachments.isNotEmpty()) }
            .mapNotNull { buildContent(it) }

        if (validContents.isEmpty()) {
            return@withContext GeminiStreamResult.Error("Message khaali hai. Kuch likh kar bhejo.")
        }

        val lastMessage = validContents.last()
        val priorHistory = if (validContents.size > 1) validContents.dropLast(1) else emptyList()

        val selectedModelName = settings.model.id
        val primaryModel = createChatModel(selectedModelName, settings.temperature, systemText)
        val fallbackModel = if (selectedModelName != GeminiModel.FLASH_LITE_3_5.id) {
            createChatModel(GeminiModel.FLASH_LITE_3_5.id, settings.temperature, systemText)
        } else {
            null
        }

        try {
            runWithOptionalFallback(
                primary = primaryModel,
                fallback = fallbackModel
            ) { model ->
                var emittedAny = false
                val chat = model.startChat(history = priorHistory)
                chat.sendMessageStream(lastMessage).collect { chunk ->
                    if (cancelRequested.get()) {
                        throw CancellationException("Stream cancelled by user")
                    }
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAny = true
                        onChunk(delta)
                    }
                }
                if (!emittedAny && !cancelRequested.get()) {
                    Log.w(TAG, "Stream completed with empty text chunks.")
                }
            }
            if (cancelRequested.get()) GeminiStreamResult.Cancelled
            else GeminiStreamResult.Completed
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat stream timed out after fallback", e)
            GeminiStreamResult.Error("Jawab aane mein bahut zyada time lag gaya. Dobara try karo.")
        } catch (e: CancellationException) {
            if (cancelRequested.get()) GeminiStreamResult.Cancelled
            else throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat stream failed", e)
            GeminiStreamResult.Error(mapExceptionToHinglish(e))
        }
    }

    suspend fun generateShortTitle(
        userPrompt: String,
        assistantReply: String
    ): String? = withContext(Dispatchers.IO) {
        if (userPrompt.isBlank()) return@withContext null
        val prompt = buildString {
            appendLine("Create a concise, catchy 3 to 5 word chat title matching the user's language (Hindi/Hinglish/English).")
            appendLine("No quotes, no ending punctuation, no markdown.")
            appendLine()
            appendLine("User: ${userPrompt.take(300)}")
            appendLine("Assistant: ${assistantReply.take(400)}")
        }
        try {
            val jsonText = runWithOptionalFallback(
                primary = primaryTitleModel,
                fallback = fallbackTitleModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) return@withContext null
            val raw = JSONObject(jsonText).optString("title", "")
            raw.replace(Regex("[\"'`#*\\n]"), " ").trim().take(52).takeIf { it.length >= 3 }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Log.w(TAG, "Auto title generation timed out", e)
                null
            } else {
                throw e
            }
        } catch (e: Exception) {
            Log.w(TAG, "Auto title generation failed", e)
            null
        }
    }

    suspend fun generateFollowUpSuggestions(
        userPrompt: String,
        assistantReply: String
    ): List<String> = withContext(Dispatchers.IO) {
        if (assistantReply.isBlank()) return@withContext emptyList()
        val prompt = buildString {
            appendLine("Suggest exactly 3 short follow-up questions the user might ask next, in the SAME language as the user (Hinglish/Hindi/English).")
            appendLine("Keep each suggestion under 48 characters.")
            appendLine()
            appendLine("User: ${userPrompt.take(300)}")
            appendLine("Assistant: ${assistantReply.take(600)}")
        }
        try {
            val jsonText = runWithOptionalFallback(
                primary = primarySuggestionsModel,
                fallback = fallbackSuggestionsModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) return@withContext emptyList()
            val arr = JSONObject(jsonText).optJSONArray("suggestions") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotBlank() && size < 3) add(item.take(64))
                }
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Log.w(TAG, "Follow-up suggestions timed out", e)
                emptyList()
            } else {
                throw e
            }
        } catch (e: Exception) {
            Log.w(TAG, "Follow-up suggestions failed", e)
            emptyList()
        }
    }

    private suspend fun <T> runWithOptionalFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel?,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (fallback == null) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(primary) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun buildSystemInstruction(
        settings: AppSettings,
        companion: CompanionSettings,
        mood: DetectedMood,
        memories: List<MemoryItem>,
        isLiveVoiceTurn: Boolean
    ): String {
        val today = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(Date())
        val effectiveAttitude = if (mood.suppressAttitude) 0 else companion.attitudeLevel
        val effectiveRoast = if (mood.suppressAttitude) 0 else companion.roastLevel

        return buildString {
            appendLine(
                "You are CHETI AI, a friendly, sharp, natural Personal AI Companion (similar to ChatGPT/Claude with natural voice warmth)."
            )
            appendLine("Transparency & Safety: You are clearly an AI — never falsely claim to be human. Never invent facts, URLs, or citations. Never demean, threaten, harass, or harm anyone. Prioritize the user's real wellbeing above humor.")
            appendLine("Today's date: $today.")
            appendLine("User's name: ${settings.userName}.")
            appendLine("Language rule: ${settings.replyLanguage.instruction}")

            if (isLiveVoiceTurn) {
                appendLine("Live Voice Mode: Keep replies crisp, natural, conversational, and spoken-friendly (2–4 short sentences max, avoid heavy Markdown tables or long code blocks unless asked).")
            } else {
                appendLine(
                    "Formatting: Use clean Markdown (headings, bold, italic, bullet lists, numbered lists, tables, blockquotes, inline code, and fenced code blocks with language labels)."
                )
            }

            appendLine()
            appendLine(MoodAndCommandEngine.moodInstructionFor(mood))

            if (!mood.suppressAttitude) {
                appendLine()
                appendLine("Personality Mode: ${companion.personalityMode.label}")
                appendLine(companion.personalityMode.instructions)
                appendLine("Attitude Level: $effectiveAttitude% (" + when {
                    effectiveAttitude == 0 -> "Completely normal & humble"
                    effectiveAttitude <= 25 -> "Light playful confidence"
                    effectiveAttitude <= 50 -> "Friendly swagger & light teasing"
                    effectiveAttitude <= 75 -> "Bold witty & lightly savage"
                    else -> "Full dramatic attitude & playful confidence (always still helpful and accurate!)"
                } + ").")
                appendLine("Roast Level: $effectiveRoast% (" + when {
                    effectiveRoast == 0 -> "No roasting"
                    effectiveRoast <= 35 -> "Rare light friendly tease"
                    effectiveRoast <= 70 -> "Fun witty banter when invited"
                    else -> "Playful friendly roast — NEVER target real insecurities, health, family, trauma, or sensitive topics."
                } + ").")
            }

            if (companion.memoryEnabled && !companion.privateMode && memories.isNotEmpty()) {
                appendLine()
                appendLine("User-approved personal memories (use subtly & naturally when relevant):")
                memories.take(25).forEach { mem ->
                    appendLine("- ${mem.label}: ${mem.value}")
                }
            }

            if (companion.activeExpert.systemPrompt.isNotBlank()) {
                appendLine()
                appendLine("Active AI Expert (${companion.activeExpert.label}):")
                appendLine(companion.activeExpert.systemPrompt)
            }
            if (settings.persona.systemPrompt.isNotBlank()) {
                appendLine()
                appendLine("Task role (${settings.persona.label}):")
                appendLine(settings.persona.systemPrompt)
            }
            if (settings.customSystemPrompt.isNotBlank()) {
                appendLine()
                appendLine("Custom instructions from user:")
                appendLine(settings.customSystemPrompt.trim())
            }
        }.trim()
    }

    /**
     * One-shot Gemini text generator for Creator Studio, Live Translator,
     * and Personal Learning Mode (uses Firebase AI Logic with automatic failover).
     */
    suspend fun generateSuperToolText(
        prompt: String,
        systemInstruction: String,
        temperature: Float = 0.7f
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val primary = createChatModel(GeminiModel.HYDROGEN_4.id, temperature, systemInstruction)
            val text = try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    primary.generateContent(prompt).text.orEmpty().trim()
                }
            } catch (e: Exception) {
                if (e is CancellationException && e !is TimeoutCancellationException) throw e
                val fallback = createChatModel(GeminiModel.FLASH_LITE_3_5.id, temperature, systemInstruction)
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    fallback.generateContent(prompt).text.orEmpty().trim()
                }
            }
            if (text.isBlank()) Result.failure(IllegalStateException("Khaali jawab mila. Dobara try karo."))
            else Result.success(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapExceptionToHinglish(e)))
        }
    }

    private fun buildContent(message: ChatMessage): Content? {
        val role = if (message.role == MessageRole.USER) "user" else "model"
        var hasPart = false
        val built = content(role) {
            message.attachments.forEach { attachment ->
                if (attachment.isImage) {
                    decodeScaledBitmap(attachment)?.let { bitmap ->
                        image(bitmap)
                        hasPart = true
                    }
                } else if (attachment.textContent.isNotBlank()) {
                    text(
                        buildString {
                            appendLine("--- Attached File: ${attachment.name} ---")
                            appendLine(attachment.textContent)
                            appendLine("--- End of File ---")
                        }
                    )
                    hasPart = true
                }
            }
            if (message.text.isNotBlank()) {
                text(message.text)
                hasPart = true
            } else if (hasPart) {
                text("Is attachment ko explain karo.")
            }
        }
        return if (hasPart) built else null
    }

    private fun decodeScaledBitmap(attachment: AttachmentItem): Bitmap? {
        val path = attachment.localPreviewUri ?: return null
        return runCatching {
            val file = File(path)
            if (!file.exists() || file.length() > MAX_IMAGE_BYTES) return null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > MAX_IMAGE_DIMENSION) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun mapExceptionToHinglish(e: Exception): String {
        val msg = e.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            e is QuotaExceededException || "429" in lower || "quota" in lower || "rate limit" in lower ->
                "Free limit poori ho gayi hai. Thodi der ruk kar dobara try karo ya 3.5 Lite model chuno."
            e is RequestTimeoutException || "timeout" in lower || "deadline" in lower ->
                "Jawab aane mein bahut zyada time lag gaya. Dobara try karo."
            "app check" in lower || "403" in lower ->
                "App verification fail ho gayi (Error 403 / App Check). App restart karke dobara try karo."
            "404" in lower || "not found" in lower ->
                "Yeh model abhi available nahi hai. Top bar ya Settings se 4 Hydrogen ya 3.5 Lite try karo."
            "400" in lower ->
                "Request mein kuch problem thi (Error 400). ${msg.take(120)}"
            e is UnknownHostException || "unable to resolve host" in lower || "network" in lower ->
                "Internet connection nahi mil raha hai. Wi-Fi ya mobile data check karo."
            "503" in lower || "overloaded" in lower || "unavailable" in lower ->
                "Gemini servers abhi busy hain. Kuch seconds baad dobara bhejo."
            else ->
                "Kuch gadbad ho gayi: ${msg.ifBlank { "Dobara try karo." }.take(140)}"
        }
    }
}
