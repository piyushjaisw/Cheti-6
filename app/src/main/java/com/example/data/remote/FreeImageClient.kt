package com.example.data.remote

import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import kotlin.random.Random

private const val FREE_IMG_TAG = "FreeImageClient"
private const val FREE_IMG_TIMEOUT_MS = 35_000L
private const val FREE_IMG_MAX_BYTES = 12 * 1024 * 1024 // 12 MB safety cap

/**
 * Zero-key, free text-to-image client backed by Pollinations AI (`image.pollinations.ai`).
 * No API key and no Firebase Blaze billing required.
 * Downloads real image bytes, verifies HTTP 200 + Content-Type + Bitmap decoding,
 * and fails visibly with honest error messages on network/rate-limit failures.
 */
class FreeImageClient {

    suspend fun generateImage(
        prompt: String,
        style: ImageStylePreset = ImageStylePreset.REALISTIC
    ): ImageGenResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext ImageGenResult.Error("Image ke liye pehle ek prompt likho.")
        }

        val styledPrompt = "$cleanPrompt, ${style.promptSuffix}"
        val encoded = URLEncoder.encode(styledPrompt, "UTF-8").replace("+", "%20")
        val seed = Random.nextInt(1000, 999_999)

        // Try flux first for best quality, then turbo for lower latency / failover
        val attempts = listOf("flux", "turbo")
        var lastError = "Free image service se response nahi mila. Dobara try karo."

        for (model in attempts) {
            currentCoroutineContext().ensureActive()
            val urlStr = "https://image.pollinations.ai/prompt/$encoded" +
                "?width=1024&height=1024&model=$model&nologo=true&seed=$seed"

            try {
                val bitmap = withTimeout(FREE_IMG_TIMEOUT_MS) {
                    downloadAndDecodeBitmap(urlStr)
                }
                if (bitmap != null) {
                    return@withContext ImageGenResult.Success(
                        bitmap = bitmap,
                        effectivePrompt = cleanPrompt
                    )
                }
                lastError = "Image decode nahi ho payi ($model). Thodi der baad dobara try karo."
            } catch (e: TimeoutCancellationException) {
                Log.w(FREE_IMG_TAG, "Free image attempt ($model) timed out", e)
                lastError = "Image generation timeout ho gaya. Internet speed check karke dobara try karo."
            } catch (e: CancellationException) {
                throw e
            } catch (e: UnknownHostException) {
                Log.e(FREE_IMG_TAG, "Offline during free image generation", e)
                return@withContext ImageGenResult.Error(
                    "Internet connection off hai. Online hokar image banao."
                )
            } catch (e: FreeImageHttpException) {
                Log.w(FREE_IMG_TAG, "Free image HTTP ${e.code} ($model): ${e.message}")
                if (e.code == 429) {
                    return@withContext ImageGenResult.QuotaExceeded(
                        "Free image API thoda busy hai (rate limit 429). Kuch seconds ruk kar dobara try karo."
                    )
                }
                lastError = "Free image API error (HTTP ${e.code}). Thodi der baad dobara try karo."
            } catch (e: Exception) {
                Log.e(FREE_IMG_TAG, "Free image attempt ($model) failed", e)
                lastError = e.localizedMessage?.take(160)
                    ?: "Free image service temporary unavailable hai."
            }
        }

        ImageGenResult.Error(lastError)
    }

    private fun downloadAndDecodeBitmap(urlString: String): android.graphics.Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "CHETI-AI-Android/1.0")
                setRequestProperty("Accept", "image/*")
            }

            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw FreeImageHttpException(code, "Unexpected HTTP $code")
            }

            val contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.isNotEmpty() && !contentType.startsWith("image/")) {
                throw FreeImageHttpException(code, "Non-image response: $contentType")
            }

            val bytes = conn.inputStream.use { input ->
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > FREE_IMG_MAX_BYTES) {
                        error("Image size limit exceeded.")
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            }

            if (bytes.size < 256) return null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } finally {
            conn?.disconnect()
        }
    }

    private class FreeImageHttpException(val code: Int, message: String) : Exception(message)
}
