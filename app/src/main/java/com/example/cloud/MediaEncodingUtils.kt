package com.example.cloud

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class PreparedVideoUpload(
    val thumbnailBase64: String?,
    val videoBase64: String?,
    val sizeBytes: Long,
    val exceededInlineLimit: Boolean
)

object MediaEncodingUtils {

    private const val MAX_INLINE_VIDEO_BYTES = 520 * 1024L

    suspend fun encodeAvatarBase64(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: error("Could not read selected image.")

        val side = minOf(bitmap.width, bitmap.height)
        val xOffset = (bitmap.width - side) / 2
        val yOffset = (bitmap.height - side) / 2
        val square = Bitmap.createBitmap(bitmap, xOffset, yOffset, side, side)
        if (square !== bitmap) bitmap.recycle()

        val scaled = Bitmap.createScaledBitmap(square, 160, 160, true)
        if (scaled !== square) square.recycle()

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
        scaled.recycle()

        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        require(encoded.length <= 90_000) { "Avatar image is too large." }
        encoded
    }

    suspend fun prepareShortVideo(context: Context, uri: Uri): PreparedVideoUpload = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read selected video file.")

        val retriever = MediaMetadataRetriever()
        var thumbnailBase64: String? = null
        try {
            retriever.setDataSource(context, uri)
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            if (frame != null) {
                val targetWidth = 320
                val targetHeight = ((frame.height.toFloat() / frame.width.coerceAtLeast(1)) * targetWidth)
                    .toInt()
                    .coerceIn(180, 580)
                val scaled = Bitmap.createScaledBitmap(frame, targetWidth, targetHeight, true)
                if (scaled !== frame) frame.recycle()
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
                scaled.recycle()
                val encodedThumb = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (encodedThumb.length <= 120_000) {
                    thumbnailBase64 = encodedThumb
                }
            }
        } catch (_: Exception) {
            // Thumbnail extraction is best-effort
        } finally {
            runCatching { retriever.release() }
        }

        val sizeBytes = rawBytes.size.toLong()
        if (sizeBytes <= MAX_INLINE_VIDEO_BYTES) {
            val encodedVideo = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
            PreparedVideoUpload(
                thumbnailBase64 = thumbnailBase64,
                videoBase64 = if (encodedVideo.length <= 750_000) encodedVideo else null,
                sizeBytes = sizeBytes,
                exceededInlineLimit = encodedVideo.length > 750_000
            )
        } else {
            PreparedVideoUpload(
                thumbnailBase64 = thumbnailBase64,
                videoBase64 = null,
                sizeBytes = sizeBytes,
                exceededInlineLimit = true
            )
        }
    }

    fun decodeBitmapOrNull(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun writeBase64VideoToCache(context: Context, shortId: String, videoBase64: String): Uri? {
        return runCatching {
            val dir = File(context.cacheDir, "shorts_cache").apply { mkdirs() }
            val file = File(dir, "short_${shortId}.mp4")
            if (!file.exists()) {
                val bytes = Base64.decode(videoBase64, Base64.DEFAULT)
                FileOutputStream(file).use { it.write(bytes) }
            }
            Uri.fromFile(file)
        }.getOrNull()
    }
}
