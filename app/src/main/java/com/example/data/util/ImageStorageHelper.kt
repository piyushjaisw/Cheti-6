package com.example.data.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.data.model.AttachmentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val IMG_STORE_TAG = "ImageStorageHelper"

/**
 * Local storage helper for AI-generated images and Gallery exports.
 * Uses scoped MediaStore storage on Android 10+ (zero storage permissions needed).
 * Keeps generated PNGs inside `filesDir/attachments/` so existing chat deletion
 * cleans them up automatically and Firestore never stores large binary payloads.
 */
object ImageStorageHelper {

    suspend fun saveGeneratedBitmapToAppStorage(
        context: Context,
        bitmap: Bitmap,
        promptHint: String
    ): Result<AttachmentItem> = withContext(Dispatchers.IO) {
        runCatching {
            val id = UUID.randomUUID().toString()
            val dir = File(context.filesDir, "attachments").apply { mkdirs() }
            val dest = File(dir, "gen_$id.png")
            FileOutputStream(dest).use { out ->
                val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                if (!ok) error("Bitmap compress fail ho gaya.")
            }
            val safeName = promptHint
                .replace(Regex("[^a-zA-Z0-9 _-]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .take(36)
                .ifBlank { "cheti_ai_image" }
                .plus(".png")

            AttachmentItem(
                id = id,
                name = safeName,
                mimeType = "image/png",
                sizeBytes = dest.length(),
                isImage = true,
                localPreviewUri = dest.absolutePath
            )
        }
    }

    suspend fun loadScaledBitmapFromPathOrUri(
        context: Context,
        pathOrUri: String,
        maxSidePx: Int = 1024
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val isContentUri = pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (isContentUri) {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
            } else {
                BitmapFactory.decodeFile(pathOrUri, boundsOpts)
            }

            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while (
                (boundsOpts.outWidth / sampleSize) > maxSidePx ||
                (boundsOpts.outHeight / sampleSize) > maxSidePx
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            if (isContentUri) {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            } else {
                BitmapFactory.decodeFile(pathOrUri, decodeOpts)
            }
        }.onFailure { err ->
            Log.e(IMG_STORE_TAG, "Failed to decode bitmap: $pathOrUri", err)
        }.getOrNull()
    }

    suspend fun copyPickedImageToAppCache(
        context: Context,
        uri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = loadScaledBitmapFromPathOrUri(context, uri.toString(), maxSidePx = 1280)
                ?: error("Image read nahi ho payi.")
            val dir = File(context.cacheDir, "image_edits").apply { mkdirs() }
            val dest = File(dir, "input_${System.currentTimeMillis()}.jpg")
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            dest.absolutePath
        }
    }

    suspend fun saveImageToGallery(
        context: Context,
        localFilePath: String,
        displayName: String = "CHETI_AI_${System.currentTimeMillis()}.png"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(localFilePath)
            if (!source.exists()) error("Image file nahi mili.")

            val fileName = displayName.ifBlank { "CHETI_AI_${System.currentTimeMillis()}.png" }
                .let { if (it.endsWith(".png", true) || it.endsWith(".jpg", true)) it else "$it.png" }

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/CHETI AI"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val insertedUri = resolver.insert(collection, values)
                    ?: error("Gallery mein save nahi ho paya.")
                resolver.openOutputStream(insertedUri)?.use { out ->
                    source.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Output stream open nahi hua.")

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(insertedUri, values, null, null)
                "Gallery → Pictures/CHETI AI mein save ho gayi!"
            } else {
                val appPics = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: File(context.filesDir, "saved_images")
                val targetDir = File(appPics, "CHETI AI").apply { mkdirs() }
                val target = File(targetDir, fileName)
                source.copyTo(target, overwrite = true)
                "Image save ho gayi: ${target.name}"
            }
        }
    }
}
