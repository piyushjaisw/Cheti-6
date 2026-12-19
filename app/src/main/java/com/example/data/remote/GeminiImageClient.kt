package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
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
import java.net.UnknownHostException
import java.util.Locale

private const val IMAGE_TAG = "GeminiImageClient"
private const val PRIMARY_IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val FALLBACK_IMAGE_MODEL = "gemini-3.1-flash-lite-image"
private const val PRIMARY_IMAGE_TIMEOUT_MS = 30_000L
private const val FALLBACK_IMAGE_TIMEOUT_MS = 30_000L

enum class ImageStylePreset(
    val key: String,
    val label: String,
    val promptSuffix: String
) {
    REALISTIC(
        key = "realistic",
        label = "Realistic",
        promptSuffix = "photorealistic DSLR photography, natural lighting, sharp focus, rich realistic textures, ultra-detailed"
    ),
    CINEMATIC(
        key = "cinematic",
        label = "Cinematic",
        promptSuffix = "cinematic film still, dramatic moody lighting, shallow depth of field, rich color grading, movie poster quality"
    ),
    ANIME(
        key = "anime",
        label = "Anime",
        promptSuffix = "high-quality Japanese anime illustration, crisp clean line art, expressive vibrant colors, detailed anime scenery"
    ),
    THREE_D(
        key = "3d",
        label = "3D",
        promptSuffix = "polished 3D CGI render, Blender Octane style, soft global illumination, smooth volumetric shading, crisp depth"
    ),
    CARTOON(
        key = "cartoon",
        label = "Cartoon",
        promptSuffix = "charming modern cartoon illustration, bold clean outlines, playful expressive shapes, bright cheerful palette"
    ),
    ARTISTIC(
        key = "artistic",
        label = "Artistic",
        promptSuffix = "fine digital painting, painterly brushstrokes, gallery-worthy artistic composition, evocative color harmony"
    );

    companion object {
        fun fromKey(key: String?): ImageStylePreset =
            entries.firstOrNull { it.key == key } ?: REALISTIC
    }
}

data class ImageEditPreset(
    val id: String,
    val label: String,
    val instruction: String
)

object ImageEditCatalog {
    val presets: List<ImageEditPreset> = listOf(
        ImageEditPreset(
            id = "white_studio",
            label = "White Studio BG",
            instruction = "Keep the main subject exactly intact and replace the background with a clean bright professional white photography studio backdrop with soft natural shadows."
        ),
        ImageEditPreset(
            id = "sunset_beach",
            label = "Sunset Beach BG",
            instruction = "Keep the main subject unchanged and replace the background with a warm golden-hour tropical sunset beach with soft ocean reflections."
        ),
        ImageEditPreset(
            id = "cyberpunk",
            label = "Cyberpunk City",
            instruction = "Transform the background into a futuristic neon-lit cyberpunk city night street with glowing reflections and cinematic rim lighting."
        ),
        ImageEditPreset(
            id = "festive_diwali",
            label = "Festive Diwali",
            instruction = "Replace the background with a royal festive Diwali night scene filled with warm glowing diyas, golden fairy lights, and soft bokeh."
        ),
        ImageEditPreset(
            id = "luxury_office",
            label = "Luxury Office",
            instruction = "Replace the background with a sleek modern luxury office interior with glass windows, warm natural light, and shallow bokeh."
        ),
        ImageEditPreset(
            id = "soft_bokeh",
            label = "Portrait Bokeh",
            instruction = "Enhance the lighting to warm flattering studio portrait quality and softly blur the background with creamy cinematic bokeh."
        )
    )
}

sealed interface ImageGenResult {
    data class Success(val bitmap: Bitmap, val effectivePrompt: String) : ImageGenResult
    data class QuotaExceeded(val message: String) : ImageGenResult
    data class Error(val message: String) : ImageGenResult
}

/**
 * Generates and edits images through Firebase AI Logic (no client-side GEMINI_API_KEY).
 * Primary: `gemini-nano-banana-2.1` (ThinkingLevel.MINIMAL for faster latency).
 * Fallback: `gemini-3.1-flash-lite-image` on transient timeout/503/404/empty-image errors.
 * Note: All Gemini image models require the Firebase Blaze pay-as-you-go plan.
 */
class GeminiImageClient {
    private val primaryImageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                thinkingConfig = thinkingConfig {
                    // gemini-nano-banana-2.1 supports MINIMAL, MEDIUM, HIGH (NEVER LOW)
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val fallbackImageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private suspend fun invokeImageModel(
        model: GenerativeModel,
        styledPrompt: String,
        inputBitmap: Bitmap?
    ): Pair<Bitmap?, String> {
        val response = if (inputBitmap != null) {
            model.generateContent(
                content {
                    image(inputBitmap)
                    text(styledPrompt)
                }
            )
        } else {
            model.generateContent(styledPrompt)
        }

        val candidate = response.candidates.firstOrNull()
        val imagePart = candidate?.content?.parts?.filterIsInstance<ImagePart>()?.firstOrNull()
        val blockReason = response.promptFeedback?.blockReason?.name
        val finishReason = candidate?.finishReason?.name
        val diag = listOfNotNull(
            blockReason?.let { "block=$it" },
            finishReason?.let { "finish=$it" }
        ).joinToString(", ")

        return imagePart?.image to diag
    }

    private fun shouldFailoverToLite(e: Exception): Boolean {
        if (e is RequestTimeoutException) return true
        val raw = e.message.orEmpty().lowercase(Locale.ROOT)
        if ("app check" in raw || "billing" in raw || "403" in raw || "401" in raw || "400" in raw) {
            return false
        }
        return e is ServerException && (
            "503" in raw || "504" in raw || "404" in raw ||
                "unavailable" in raw || "overloaded" in raw || "high demand" in raw ||
                "not found" in raw || "unsupported" in raw || "deadline exceeded" in raw
            )
    }

    private fun mapImageException(e: Exception): ImageGenResult {
        val raw = (e.localizedMessage ?: e.message).orEmpty()
        val lower = raw.lowercase(Locale.ROOT)
        return when {
            lower.contains("billing") || lower.contains("blaze") || lower.contains("paid tier") -> {
                ImageGenResult.QuotaExceeded(
                    "Image generation ke liye Firebase project par Blaze (pay-as-you-go) plan chahiye. Firebase Console → Upgrade plan karke dobara try karo."
                )
            }
            e is QuotaExceededException || lower.contains("429") ||
                lower.contains("quota") || lower.contains("resource_exhausted") -> {
                ImageGenResult.QuotaExceeded(
                    "Image API quota ya billing limit hit hui hai (Free Spark plan par image models block hote hain). Firebase Blaze plan aur rate limit check karo.\n(${raw.take(140)})"
                )
            }
            lower.contains("appcheck") || lower.contains("app check") || lower.contains("403") -> {
                ImageGenResult.Error(
                    "App Check verification error (403). AI Studio se app dobara run karo ya Firebase AI Logic setup verify karo.\n(${raw.take(140)})"
                )
            }
            lower.contains("not found") || lower.contains("404") -> {
                ImageGenResult.Error(
                    "Selected image model is project/region mein available nahi mila (404). Details: ${raw.take(140)}"
                )
            }
            lower.contains("safety") || lower.contains("blocked") -> {
                ImageGenResult.Error(
                    "Ye prompt safety rules ki wajah se block hua. Thoda alag description try karo."
                )
            }
            e is UnknownHostException -> {
                ImageGenResult.Error("Internet connection off hai. Online hokar image banao.")
            }
            else -> {
                ImageGenResult.Error(
                    raw.take(220).ifBlank { "Image generate nahi ho payi. Dobara try karo." }
                )
            }
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        style: ImageStylePreset,
        inputBitmap: Bitmap? = null
    ): ImageGenResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext ImageGenResult.Error("Image ke liye pehle ek prompt likho.")
        }

        val styledPrompt = if (inputBitmap != null) {
            "Edit the provided image according to this instruction: $cleanPrompt. Apply style: ${style.promptSuffix}. Keep subject identity and natural proportions consistent unless asked to change them."
        } else {
            "$cleanPrompt. Style: ${style.promptSuffix}."
        }

        var primaryDiag = ""
        try {
            val (bitmap, diag) = withTimeout(PRIMARY_IMAGE_TIMEOUT_MS) {
                invokeImageModel(primaryImageModel, styledPrompt, inputBitmap)
            }
            if (bitmap != null) {
                return@withContext ImageGenResult.Success(bitmap = bitmap, effectivePrompt = cleanPrompt)
            }
            primaryDiag = diag
            Log.w(IMAGE_TAG, "Primary model returned empty ImagePart ($diag); trying fallback $FALLBACK_IMAGE_MODEL")
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(IMAGE_TAG, "Primary image model timed out after ${PRIMARY_IMAGE_TIMEOUT_MS}ms; trying fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(IMAGE_TAG, "Primary image generation failed", e)
            if (!shouldFailoverToLite(e)) {
                return@withContext mapImageException(e)
            }
        }

        // Fast fallback attempt using gemini-3.1-flash-lite-image
        try {
            val (fallbackBitmap, fallbackDiag) = withTimeout(FALLBACK_IMAGE_TIMEOUT_MS) {
                invokeImageModel(fallbackImageModel, styledPrompt, inputBitmap)
            }
            if (fallbackBitmap != null) {
                ImageGenResult.Success(bitmap = fallbackBitmap, effectivePrompt = cleanPrompt)
            } else {
                val info = listOf(primaryDiag, fallbackDiag).filter { it.isNotBlank() }.joinToString(" | ")
                Log.w(IMAGE_TAG, "Fallback model also returned empty ImagePart ($info)")
                ImageGenResult.Error(
                    "Model ne image return nahi ki${if (info.isNotBlank()) " ($info)" else ""}. Prompt ko thoda clear ya safe bana kar dobara try karo."
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(IMAGE_TAG, "Fallback image generation timed out after ${FALLBACK_IMAGE_TIMEOUT_MS}ms", e)
            ImageGenResult.Error(
                "Image generation timeout ho gaya (60s). Internet speed ya prompt check karke dobara try karo."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(IMAGE_TAG, "Fallback image generation failed", e)
            mapImageException(e)
        }
    }

    companion object {
        private val EXCLUDED_QUESTION_PREFIXES = listOf(
            "how to ", "how do ", "how can ", "kaise ", "kya hai ", "what is ",
            "why ", "kyon ", "kyu ", "explain ", "batao kaise", "tutorial ", "tips ",
            "prompt for ", "image prompt", "midjourney prompt", "youtube script",
            "ismein image", "image generate kyon", "image kyon nahi"
        )

        private val ENGLISH_CREATE_REGEX = Regex(
            pattern = """\b(generate|create|make|draw|paint|design|render|sketch|show\s+me)\b.{0,32}\b(image|photo|picture|pic|illustration|artwork|art|wallpaper|logo|poster|avatar|portrait|dp)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val HINDI_CREATE_REGEX = Regex(
            pattern = """\b(image|photo|tasveer|tasvir|pic|picture|wallpaper|poster|logo|avatar|chitra|portrait|drawing|dp)\b.{0,28}\b(banao|bana\s*do|bana\s*de|bana\b|banado|banade|banaiye|create\s*karo|generate\s*karo|draw\s*karo|dikhao|nikalo|chahiye|de\s*do|do)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val HINDI_PREFIX_CREATE_REGEX = Regex(
            pattern = """\b(banao|bana\s*do|bana\s*de|banado|draw|generate|create)\b.{0,28}\b(image|photo|tasveer|tasvir|pic|picture|wallpaper|poster|logo|avatar|chitra|portrait|dp)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val DEVANAGARI_CREATE_REGEX = Regex(
            pattern = """(इमेज|फोटो|तस्वीर|चित्र|वॉलपेपर|पोस्टर|लोगो|डीपी).{0,24}(बनाओ|बना\s*दो|बना\s*दे|बनाइए|जनरेट|चाहिए|दो)""",
            option = RegexOption.IGNORE_CASE
        )

        private val BG_EDIT_REGEX = Regex(
            pattern = """\b(background\s*(change|replace|remove|badlo|hatao)|bg\s*(change|replace|badlo|hatao)|edit\s*(this|my)?\s*(image|photo|pic)|is\s*photo\s*ka\s*background)\b""",
            option = RegexOption.IGNORE_CASE
        )

        /**
         * Returns a cleaned image prompt when the user clearly asks to create/draw/edit an image,
         * or null for ordinary chat questions (including "how to generate an image").
         */
        fun detectImageGenerationIntent(
            rawText: String,
            hasAttachedImage: Boolean = false
        ): String? {
            val trimmed = rawText.trim()
            if (trimmed.length < 4) return null
            val lower = trimmed.lowercase(Locale.ROOT)

            if (EXCLUDED_QUESTION_PREFIXES.any { lower.startsWith(it) || lower.contains("kyon nahi") || lower.contains("kyu nahi") || lower.contains("nahin ho pa") }) {
                return null
            }

            if (lower.startsWith("/image ")) {
                return trimmed.removePrefix("/image ").trim().takeIf { it.isNotEmpty() }
            }

            if (lower.startsWith("draw a ") || lower.startsWith("draw an ") || lower.startsWith("draw ")) {
                return trimmed
            }

            if (hasAttachedImage && BG_EDIT_REGEX.containsMatchIn(trimmed)) {
                return trimmed
            }

            val isImageRequest = ENGLISH_CREATE_REGEX.containsMatchIn(trimmed) ||
                HINDI_CREATE_REGEX.containsMatchIn(trimmed) ||
                HINDI_PREFIX_CREATE_REGEX.containsMatchIn(trimmed) ||
                DEVANAGARI_CREATE_REGEX.containsMatchIn(trimmed)

            return if (isImageRequest) trimmed else null
        }

        fun inferStyleFromPrompt(rawText: String): ImageStylePreset {
            val lower = rawText.lowercase(Locale.ROOT)
            return when {
                lower.contains("anime") || lower.contains("manga") || lower.contains("ghibli") -> ImageStylePreset.ANIME
                lower.contains("3d") || lower.contains("pixar") || lower.contains("blender") -> ImageStylePreset.THREE_D
                lower.contains("cartoon") || lower.contains("comic") -> ImageStylePreset.CARTOON
                lower.contains("cinematic") || lower.contains("movie") -> ImageStylePreset.CINEMATIC
                lower.contains("painting") || lower.contains("watercolor") || lower.contains("oil art") ||
                    lower.contains("sketch") || lower.contains("artistic") -> ImageStylePreset.ARTISTIC
                else -> ImageStylePreset.REALISTIC
            }
        }
    }
}
