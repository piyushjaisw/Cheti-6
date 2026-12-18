package com.example.data.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.AttachmentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

sealed interface AttachmentLoadResult {
    data class Success(val item: AttachmentItem) : AttachmentLoadResult
    data class Error(val message: String) : AttachmentLoadResult
}

object AttachmentHelper {
    private const val MAX_FILE_BYTES = 8L * 1024L * 1024L // 8 MB limit
    private val SUPPORTED_TEXT_EXTENSIONS = setOf(
        "txt", "md", "csv", "json", "html", "css", "js", "py"
    )

    suspend fun loadFromUri(
        context: Context,
        uri: Uri,
        forceImage: Boolean = false
    ): AttachmentLoadResult = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val meta = queryMeta(context, uri)
            val fileName = meta.first ?: if (forceImage) "image_${System.currentTimeMillis()}.jpg" else "file_${System.currentTimeMillis()}"
            val knownSize = meta.second

            if (knownSize > MAX_FILE_BYTES) {
                return@withContext AttachmentLoadResult.Error("File 8 MB se badi nahi honi chahiye.")
            }

            val detectedMime = resolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val isImage = forceImage || detectedMime.startsWith("image/") ||
                ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

            if (!isImage && ext !in SUPPORTED_TEXT_EXTENSIONS) {
                return@withContext AttachmentLoadResult.Error(
                    "Sirf images ya txt, md, csv, json, html, css, js, py files supported hain."
                )
            }

            val bytes = resolver.openInputStream(uri)?.use { stream ->
                val out = ArrayList<ByteArray>()
                var total = 0L
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_FILE_BYTES) {
                        return@withContext AttachmentLoadResult.Error(
                            "File 8 MB se badi nahi honi chahiye."
                        )
                    }
                    out.add(buf.copyOf(read))
                }
                val combined = ByteArray(total.toInt())
                var offset = 0
                out.forEach { chunk ->
                    chunk.copyInto(combined, offset)
                    offset += chunk.size
                }
                combined
            } ?: return@withContext AttachmentLoadResult.Error("File read nahi ho payi.")

            val id = UUID.randomUUID().toString()
            if (isImage) {
                val safeExt = when {
                    detectedMime.contains("png") -> "png"
                    detectedMime.contains("webp") -> "webp"
                    detectedMime.contains("gif") -> "gif"
                    ext in setOf("jpg", "jpeg", "png", "webp", "gif") -> ext
                    else -> "jpg"
                }
                val mime = detectedMime.takeIf { it.startsWith("image/") } ?: when (safeExt) {
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    else -> "image/jpeg"
                }
                val dir = File(context.filesDir, "attachments").apply { mkdirs() }
                val dest = File(dir, "$id.$safeExt")
                dest.writeBytes(bytes)
                AttachmentLoadResult.Success(
                    AttachmentItem(
                        id = id,
                        name = fileName,
                        mimeType = mime,
                        sizeBytes = bytes.size.toLong(),
                        isImage = true,
                        localPreviewUri = dest.absolutePath
                    )
                )
            } else {
                val text = bytes.toString(Charsets.UTF_8)
                AttachmentLoadResult.Success(
                    AttachmentItem(
                        id = id,
                        name = fileName,
                        mimeType = detectedMime.ifBlank { "text/plain" },
                        sizeBytes = bytes.size.toLong(),
                        isImage = false,
                        textContent = text
                    )
                )
            }
        } catch (e: Exception) {
            AttachmentLoadResult.Error("File load nahi ho payi. Dobara try karo.")
        }
    }

    private fun queryMeta(context: Context, uri: Uri): Pair<String?, Long> {
        var name: String? = null
        var size = -1L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${(bytes / 1024.0).toInt()} KB"
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
