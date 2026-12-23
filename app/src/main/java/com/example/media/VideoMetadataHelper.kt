package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.model.VideoMetadataInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "VideoMetadataHelper"

data class ExtractedVideoBundle(
    val title: String,
    val metadata: VideoMetadataInfo,
    val thumbnailPath: String?,
)

object VideoMetadataHelper {

    suspend fun extractMetadataAndThumbnail(
        context: Context,
        uri: Uri,
        projectId: String,
    ): ExtractedVideoBundle = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(context, uri)
            ?.substringBeforeLast('.')
            ?.takeIf { it.isNotBlank() }
            ?: "Studio Cut"

        val fileSize = resolveFileSize(context, uri)
        val mimeType = context.contentResolver.getType(uri) ?: "video/mp4"

        var durationMs = 0L
        var width = 1920
        var height = 1080
        var bitrateBps = 0L
        var rotation = 0
        var thumbPath: String? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 1920
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 1080
            bitrateBps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toLongOrNull() ?: 0L
            rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0

            val frameTimeUs = if (durationMs > 1000L) 500_000L else 0L
            val frame = retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
            if (frame != null) {
                val scaled = scaleBitmapMax(frame, 640)
                val thumbDir = File(context.filesDir, "thumbnails").apply { mkdirs() }
                val outFile = File(thumbDir, "$projectId.jpg")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                }
                if (scaled !== frame) frame.recycle()
                thumbPath = outFile.absolutePath
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed extracting metadata for $uri", e)
        } finally {
            runCatching { retriever.release() }
        }

        ExtractedVideoBundle(
            title = displayName,
            metadata = VideoMetadataInfo(
                durationMs = durationMs,
                width = width,
                height = height,
                bitrateBps = bitrateBps,
                rotationDegrees = rotation,
                mimeType = mimeType,
                fileSizeBytes = fileSize,
            ),
            thumbnailPath = thumbPath,
        )
    }

    suspend fun extractTimelineFrames(
        context: Context,
        uri: Uri,
        durationMs: Long,
        count: Int = 10,
        maxDimension: Int = 160,
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        if (durationMs <= 0L || count <= 0) return@withContext emptyList()
        val frames = mutableListOf<Bitmap>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val safeDurationUs = max(durationMs, 100L) * 1000L
            for (i in 0 until count) {
                val fraction = if (count == 1) 0f else i.toFloat() / (count - 1).toFloat()
                val timeUs = (safeDurationUs * fraction).toLong().coerceAtMost((durationMs - 50L).coerceAtLeast(0L) * 1000L)
                val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(timeUs)
                if (raw != null) {
                    val scaled = scaleBitmapMax(raw, maxDimension)
                    if (scaled !== raw) raw.recycle()
                    frames.add(scaled)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed extracting timeline frames", e)
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    /**
     * Copies a picked video URI to app-internal storage only when needed for persistent access
     * across app restarts if persistable URI permissions aren't granted by the Photo Picker.
     */
    suspend fun ensureAccessibleCopy(
        context: Context,
        sourceUri: Uri,
        projectId: String,
    ): Uri = withContext(Dispatchers.IO) {
        // First try to take persistable read permission (works for SAF/some Photo Picker URIs).
        val persisted = runCatching {
            context.contentResolver.takePersistableUriPermission(
                sourceUri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            true
        }.getOrDefault(false)
        if (persisted) return@withContext sourceUri

        // Copy locally so projects stay playable & exportable even after app restarts.
        return@withContext runCatching {
            val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
            val ext = when (context.contentResolver.getType(sourceUri)) {
                "video/webm" -> "webm"
                "video/quicktime" -> "mov"
                "video/x-matroska" -> "mkv"
                else -> "mp4"
            }
            val destFile = File(mediaDir, "$projectId.$ext")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            if (destFile.exists() && destFile.length() > 0L) Uri.fromFile(destFile) else sourceUri
        }.getOrElse {
            Log.w(TAG, "Fallback to original URI after copy failed", it)
            sourceUri
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    }.getOrNull()

    private fun resolveFileSize(context: Context, uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) cursor.getLong(idx) else 0L
                } else 0L
            } ?: 0L
    }.getOrDefault(0L)

    fun scaleBitmapMax(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = max(w, h)
        if (longest <= maxDim || longest <= 0) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }
}
