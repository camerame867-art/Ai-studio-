package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.model.ExportCodec
import com.example.data.model.ExportOptions
import com.example.data.model.ExportRecord
import com.example.data.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TAG = "VideoExporter"

sealed interface ExportProgressEvent {
    data class Running(val percent: Int) : ExportProgressEvent
    data class Completed(val record: ExportRecord) : ExportProgressEvent
    data class Failed(val message: String) : ExportProgressEvent
}

@UnstableApi
class VideoExporter(private val context: Context) {

    private var activeTransformer: Transformer? = null

    fun cancelActiveExport() {
        runCatching { activeTransformer?.cancel() }
        activeTransformer = null
    }

    fun exportProject(
        project: VideoProject,
        options: ExportOptions,
        exportTag: String? = null,
    ): Flow<ExportProgressEvent> = callbackFlow {
        val exportId = UUID.randomUUID().toString()
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = project.title
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(24)
            .ifBlank { "cutmind" }
        val suffix = exportTag?.replace(Regex("[^a-zA-Z0-9_-]"), "_")?.take(12)
            ?: options.resolution.shortBadge
        val outFile = File(
            exportDir,
            "${safeName}_${suffix}_${System.currentTimeMillis() % 100000}.mp4"
        )

        val state = project.editState
        val srcDuration = project.metadata.durationMs.coerceAtLeast(1000L)
        val trimStart = state.trimStartMs.coerceIn(0L, srcDuration)
        val trimEnd = if (state.trimEndMs in (trimStart + 100L)..srcDuration) state.trimEndMs else srcDuration

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(project.sourceUri))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(trimStart)
                    .setEndPositionMs(trimEnd)
                    .build()
            )
            .build()

        val videoEffects = Media3EffectFactory.buildEffects(
            context = context,
            editState = state,
            metadata = project.metadata,
            includeOverlays = true,
            targetHeight = options.resolution.targetHeight,
            includeWatermark = options.includeWatermark,
            bypassAll = false,
        ).toMutableList()

        val audioProcessors = mutableListOf<androidx.media3.common.audio.AudioProcessor>()
        val speed = state.playbackSpeed
        if (abs(speed - 1f) > 0.02f) {
            videoEffects.add(SpeedChangeEffect(speed))
            val sonic = SonicAudioProcessor().apply { setSpeed(speed) }
            audioProcessors.add(sonic)
        }
        if (!state.audio.muted && abs(state.audio.volume - 1f) > 0.02f) {
            audioProcessors.add(GainAudioProcessor(state.audio.volume))
        }

        val editedItem = EditedMediaItem.Builder(mediaItem)
            .setRemoveAudio(state.audio.muted || state.audio.volume <= 0.01f)
            .setEffects(Effects(audioProcessors, videoEffects))
            .build()

        val (outW, outH) = Media3EffectFactory.computeExportDimensions(
            project.metadata,
            state.transform,
            options.resolution.targetHeight,
        )
        val expectedDurationMs = ((trimEnd - trimStart) / speed).toLong().coerceAtLeast(100L)

        // Calibrated target bitrate for 480p / 720p / 1080p / 1440p 2K / 2160p 4K UHD!
        val baseBitrate = when {
            outH >= 2000 -> 28_000_000
            outH >= 1400 -> 16_000_000
            outH >= 1000 -> 10_000_000
            outH >= 700 -> 6_000_000
            else -> 3_000_000
        }
        val codecEfficiency = if (options.codec == ExportCodec.HEVC) 0.72f else 1.0f
        val targetBitrate = (baseBitrate * options.quality.bitrateFactor * codecEfficiency)
            .roundToInt()
            .coerceIn(1_500_000, 60_000_000)

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(targetBitrate)
                    .build()
            )
            .setEnableFallback(true)
            .build()

        val mimeType = if (options.codec == ExportCodec.HEVC) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264
        val codecShort = if (options.codec == ExportCodec.HEVC) "HEVC" else "H.264"

        var finished = false
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(mimeType)
            .setEncoderFactory(encoderFactory)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    finished = true
                    activeTransformer = null
                    val labelSuffix = exportTag ?: options.resolution.label
                    val record = ExportRecord(
                        id = exportId,
                        projectId = project.id,
                        title = "${project.title} ($labelSuffix)",
                        outputPath = outFile.absolutePath,
                        width = if (exportResult.width > 0) exportResult.width else outW,
                        height = if (exportResult.height > 0) exportResult.height else outH,
                        fileSizeBytes = outFile.length(),
                        durationMs = if (exportResult.durationMs > 0) exportResult.durationMs else expectedDurationMs,
                        lutCode = state.colorGrade.lutPreset.code,
                        codecLabel = codecShort,
                        createdAtMs = System.currentTimeMillis(),
                    )
                    trySend(ExportProgressEvent.Completed(record))
                    close()
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    finished = true
                    activeTransformer = null
                    Log.e(TAG, "Transformer export failed", exportException)
                    trySend(
                        ExportProgressEvent.Failed(
                            exportException.localizedMessage ?: "Export failed on device encoder."
                        )
                    )
                    close()
                }
            })
            .build()

        activeTransformer = transformer
        trySend(ExportProgressEvent.Running(1))
        try {
            transformer.start(editedItem, outFile.absolutePath)
        } catch (e: Exception) {
            finished = true
            activeTransformer = null
            Log.e(TAG, "Failed to start Transformer", e)
            trySend(ExportProgressEvent.Failed(e.localizedMessage ?: "Unable to start export."))
            close()
        }

        val poller = launch {
            val holder = ProgressHolder()
            while (!finished) {
                delay(200L)
                if (!finished) {
                    val progressState = transformer.getProgress(holder)
                    if (progressState == Transformer.PROGRESS_STATE_AVAILABLE) {
                        trySend(ExportProgressEvent.Running(holder.progress.coerceIn(1, 99)))
                    }
                }
            }
        }

        awaitClose {
            poller.cancel()
            if (!finished) {
                runCatching { transformer.cancel() }
                activeTransformer = null
            }
        }
    }

    suspend fun saveToGallery(record: ExportRecord): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(record.outputPath)
            require(file.exists()) { "Exported video file not found." }
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Cutmind")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val destUri = resolver.insert(collection, values)
                ?: error("Could not create MediaStore entry.")
            resolver.openOutputStream(destUri)?.use { out ->
                FileInputStream(file).use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            } ?: error("Unable to open output stream.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(destUri, values, null, null)
            }
            destUri
        }
    }

    fun buildShareIntent(record: ExportRecord): Intent? {
        val file = File(record.outputPath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, record.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
