package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.model.GeminiVoice
import com.example.data.model.VoiceGender
import com.example.data.model.VoiceStylePreset
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

sealed class GeminiTtsResult {
    data class Success(val audioFile: File, val mimeType: String) : GeminiTtsResult()
    data class Error(val message: String, val isQuotaOrTransient: Boolean = true) : GeminiTtsResult()
}

/**
 * Primary Hindi Female Voice Engine using Firebase AI Logic (`Firebase.ai`)
 * with the official free-tier Gemini TTS model (`gemini-3.1-flash-tts-preview`).
 *
 * No API key is hardcoded or requested — security is handled automatically by
 * Firebase App Check attestation.
 */
class GeminiTtsClient(private val appContext: Context) {

    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    @OptIn(PublicPreviewAPI::class)
    private fun getOrCreateModel(voiceName: String, languageCode: String): GenerativeModel {
        val safeLang = languageCode.ifBlank { DEFAULT_LANGUAGE_CODE }
        val safeVoice = voiceName.ifBlank { GeminiVoice.AOEDE.voiceName }
        val cacheKey = "$safeVoice|$safeLang"
        return modelCache.getOrPut(cacheKey) {
            Firebase.ai.generativeModel(
                modelName = TTS_MODEL_ID,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(
                        voice = Voice(safeVoice),
                        languageCode = safeLang
                    )
                }
            )
        }
    }

    suspend fun synthesizeStyleToFile(
        text: String,
        stylePreset: VoiceStylePreset,
        languageCode: String = DEFAULT_LANGUAGE_CODE
    ): GeminiTtsResult = synthesizeInternal(
        text = text,
        voiceName = stylePreset.geminiVoiceName,
        stylePrompt = stylePreset.stylePrompt,
        gender = stylePreset.gender,
        languageCode = languageCode
    )

    suspend fun synthesizeToFile(
        text: String,
        voice: GeminiVoice = GeminiVoice.AOEDE,
        gender: VoiceGender = voice.category,
        languageCode: String = DEFAULT_LANGUAGE_CODE
    ): GeminiTtsResult = synthesizeInternal(
        text = text,
        voiceName = voice.voiceName,
        stylePrompt = null,
        gender = gender,
        languageCode = languageCode
    )

    private suspend fun synthesizeInternal(
        text: String,
        voiceName: String,
        stylePrompt: String?,
        gender: VoiceGender,
        languageCode: String
    ): GeminiTtsResult {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return GeminiTtsResult.Error("Padhne ke liye text khaali hai.", isQuotaOrTransient = false)
        }

        val prompt = buildHindiVoicePrompt(
            transcript = cleanText,
            gender = gender,
            customStylePrompt = stylePrompt
        )

        return try {
            val response = withTimeout(TTS_TIMEOUT_MS) {
                val model = getOrCreateModel(voiceName, languageCode)
                model.generateContent(prompt)
            }

            val audioPart = response.inlineDataParts.firstOrNull { part ->
                part.mimeType.startsWith("audio/", ignoreCase = true)
            } ?: response.inlineDataParts.firstOrNull()

            if (audioPart == null || audioPart.inlineData.isEmpty()) {
                return GeminiTtsResult.Error(
                    message = "Gemini TTS se audio data nahi mila.",
                    isQuotaOrTransient = true
                )
            }

            val outputFile = withContext(Dispatchers.IO) {
                writePlayableAudioFile(
                    rawBytes = audioPart.inlineData,
                    rawMimeType = audioPart.mimeType
                )
            }
            GeminiTtsResult.Success(audioFile = outputFile, mimeType = audioPart.mimeType)
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Gemini TTS timed out after ${TTS_TIMEOUT_MS}ms")
            GeminiTtsResult.Error(
                message = "Gemini TTS response mein zyada time lag gaya.",
                isQuotaOrTransient = true
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuotaExceededException) {
            Log.w(TAG, "Gemini TTS quota reached")
            GeminiTtsResult.Error(
                message = "Gemini TTS ki free limit poori ho gayi hai.",
                isQuotaOrTransient = true
            )
        } catch (e: RequestTimeoutException) {
            Log.w(TAG, "Gemini TTS request timeout")
            GeminiTtsResult.Error(
                message = "Internet slow hone ki wajah se Gemini TTS ruk gaya.",
                isQuotaOrTransient = true
            )
        } catch (e: IOException) {
            Log.w(TAG, "Gemini TTS network I/O error: ${e.javaClass.simpleName}")
            GeminiTtsResult.Error(
                message = "Internet connection check karo.",
                isQuotaOrTransient = true
            )
        } catch (e: Exception) {
            val lower = e.message.orEmpty().lowercase()
            Log.e(TAG, "Gemini TTS error: ${e.javaClass.simpleName}")
            val userMsg = when {
                "429" in lower || "quota" in lower || "resource exhausted" in lower ||
                    "resource_exhausted" in lower || "rate limit" in lower ->
                    "Gemini TTS ki free limit poori ho gayi hai."
                "app check" in lower || "403" in lower || "permission" in lower ->
                    "Gemini TTS permission abhi ready nahi hai."
                "network" in lower || "unable to resolve" in lower || "connect" in lower ->
                    "Internet connection check karo."
                "404" in lower || "not found" in lower ->
                    "Gemini TTS model abhi available nahi hai."
                else -> "Gemini TTS se awaaz banane mein problem aayi."
            }
            GeminiTtsResult.Error(message = userMsg, isQuotaOrTransient = true)
        }
    }

    private fun buildHindiVoicePrompt(
        transcript: String,
        gender: VoiceGender,
        customStylePrompt: String? = null
    ): String {
        // Delimited prompt format for gemini-3.1-flash-tts-preview so style
        // directives guide delivery without being spoken out loud.
        val profile = if (!customStylePrompt.isNullOrBlank()) {
            "Audio Profile: $customStylePrompt Clear Indian Hindi/Hinglish/English pronunciation (hi-IN), natural pauses, completely human-like and never robotic."
        } else if (gender == VoiceGender.MALE) {
            "Audio Profile: Speak in natural Indian Hindi like a young Indian man. " +
                "Use a clear, confident, warm and friendly conversational voice with natural " +
                "pauses and medium speaking speed. Clear Hindi (India, hi-IN) pronunciation, " +
                "completely human-like and never robotic."
        } else {
            "Audio Profile: A warm, sweet, friendly young Indian woman speaking naturally " +
                "in conversational Hindi (India, hi-IN). Clear Indian Hindi pronunciation, " +
                "smooth natural pacing, warm friendly tone, human-like and never robotic."
        }
        val tag = if (gender == VoiceGender.MALE) "[confident, warm, natural] " else "[warm, friendly, natural] "
        return buildString {
            appendLine(profile)
            appendLine()
            appendLine("#### TRANSCRIPT")
            append(tag)
            append(transcript)
        }
    }

    private fun writePlayableAudioFile(rawBytes: ByteArray, rawMimeType: String): File {
        val cacheDir = File(appContext.cacheDir, CACHE_FOLDER_NAME).apply {
            if (!exists()) mkdirs()
        }
        val normalizedMime = rawMimeType.lowercase()
        val extension = resolveFileExtension(normalizedMime)
        val file = File(cacheDir, "tts_${UUID.randomUUID()}.$extension")

        val bytesToWrite = if (isRawPcmMime(normalizedMime) && !hasRiffHeader(rawBytes)) {
            val sampleRate = parseIntParam(normalizedMime, "rate") ?: DEFAULT_PCM_SAMPLE_RATE
            val channels = parseIntParam(normalizedMime, "channels") ?: DEFAULT_PCM_CHANNELS
            wrapPcm16AsWav(
                pcmBytes = rawBytes,
                sampleRate = sampleRate,
                channels = channels,
                bitsPerSample = DEFAULT_PCM_BITS_PER_SAMPLE
            )
        } else {
            rawBytes
        }

        file.writeBytes(bytesToWrite)
        return file
    }

    private fun isRawPcmMime(mimeLower: String): Boolean {
        return mimeLower.contains("pcm") ||
            mimeLower.contains("l16") ||
            mimeLower.isBlank()
    }

    private fun hasRiffHeader(bytes: ByteArray): Boolean {
        return bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
    }

    private fun resolveFileExtension(mimeLower: String): String {
        return when {
            mimeLower.contains("mpeg") || mimeLower.contains("mp3") -> "mp3"
            mimeLower.contains("ogg") || mimeLower.contains("opus") -> "ogg"
            mimeLower.contains("mp4") || mimeLower.contains("m4a") || mimeLower.contains("aac") -> "m4a"
            else -> "wav"
        }
    }

    private fun parseIntParam(mimeLower: String, key: String): Int? {
        val regex = Regex("""\b$key\s*=\s*(\d+)""")
        return regex.find(mimeLower)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    /**
     * Prepends a standard 44-byte RIFF/WAVE header so Android MediaPlayer
     * can play raw 16-bit mono 24kHz PCM audio from Gemini TTS with true
     * Pause, Resume, Stop, and PlaybackParams speed control.
     */
    private fun wrapPcm16AsWav(
        pcmBytes: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        val dataSize = pcmBytes.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // Subchunk1Size for PCM
            putShort(1) // AudioFormat 1 = PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        return ByteArrayOutputStream(44 + dataSize).use { out ->
            out.write(header)
            out.write(pcmBytes)
            out.toByteArray()
        }
    }

    fun clearCachedAudio() {
        runCatching {
            val cacheDir = File(appContext.cacheDir, CACHE_FOLDER_NAME)
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    companion object {
        private const val TAG = "GeminiTtsClient"
        const val TTS_MODEL_ID = "gemini-3.1-flash-tts-preview"
        const val DEFAULT_LANGUAGE_CODE = "hi-IN"
        private const val TTS_TIMEOUT_MS = 22_000L
        private const val DEFAULT_PCM_SAMPLE_RATE = 24_000
        private const val DEFAULT_PCM_CHANNELS = 1
        private const val DEFAULT_PCM_BITS_PER_SAMPLE = 16
        const val CACHE_FOLDER_NAME = "cheti_tts"
    }
}
