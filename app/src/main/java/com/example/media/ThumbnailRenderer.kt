package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.util.UnstableApi
import com.example.R
import com.example.data.model.ColorGradeState
import com.example.data.model.TextOverlayItem
import com.example.data.model.ThumbnailConcept
import com.example.data.model.ThumbnailTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

@UnstableApi
object ThumbnailRenderer {

    /**
     * Composites a real high-resolution 1280×720 (or 720×1280 vertical) thumbnail JPEG
     * using the actual video keyframe, the live color grade matrix, scrims, badge pill,
     * and bold typography.
     */
    fun renderThumbnail(
        context: Context,
        sourceFrame: Bitmap?,
        concept: ThumbnailConcept,
        grade: ColorGradeState,
        vertical: Boolean = false,
    ): Bitmap {
        val w = if (vertical) 720 else 1280
        val h = if (vertical) 1280 else 720
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val accent = runCatching { Color.parseColor(concept.accentHex) }.getOrDefault(Color.parseColor("#00E5FF"))

        // 1. Background graded frame (center-crop)
        if (sourceFrame != null && !sourceFrame.isRecycled) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            if (!grade.isDefault) {
                paint.colorFilter = ColorMatrixColorFilter(Media3EffectFactory.buildAndroidColorMatrix(grade))
            }
            val srcRatio = sourceFrame.width.toFloat() / sourceFrame.height.toFloat()
            val dstRatio = w.toFloat() / h.toFloat()
            val srcRect = if (srcRatio > dstRatio) {
                val keepW = (sourceFrame.height * dstRatio).roundToInt()
                val left = ((sourceFrame.width - keepW) / 2).coerceAtLeast(0)
                Rect(left, 0, left + keepW, sourceFrame.height)
            } else {
                val keepH = (sourceFrame.width / dstRatio).roundToInt()
                val top = ((sourceFrame.height - keepH) / 2).coerceAtLeast(0)
                Rect(0, top, sourceFrame.width, top + keepH)
            }
            canvas.drawBitmap(sourceFrame, srcRect, Rect(0, 0, w, h), paint)
        } else {
            val bg = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(Color.parseColor("#0B0E14"), accent, Color.parseColor("#111827")),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        }

        // 2. Template-specific cinematic lighting & scrims
        when (concept.template) {
            ThumbnailTemplate.YOUTUBE_BOLD -> {
                val scrim = Paint().apply {
                    shader = LinearGradient(
                        0f, h * 0.25f, 0f, h.toFloat(),
                        intArrayOf(Color.TRANSPARENT, Color.argb(185, 8, 10, 16), Color.argb(240, 8, 10, 16)),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrim)
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 10f
                    color = Color.argb(180, Color.red(accent), Color.green(accent), Color.blue(accent))
                }
                canvas.drawRect(5f, 5f, w - 5f, h - 5f, border)
            }
            ThumbnailTemplate.CINEMA_POSTER -> {
                val vig = Paint().apply {
                    shader = RadialGradient(
                        w / 2f, h / 2f, w * 0.72f,
                        intArrayOf(Color.TRANSPARENT, Color.argb(215, 0, 0, 0)),
                        floatArrayOf(0.32f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vig)
                val barH = h * 0.08f
                val barPaint = Paint().apply { color = Color.BLACK }
                canvas.drawRect(0f, 0f, w.toFloat(), barH, barPaint)
                canvas.drawRect(0f, h - barH, w.toFloat(), h.toFloat(), barPaint)
            }
            ThumbnailTemplate.MINIMAL_STUDIO -> {
                val scrim = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), 0f,
                        intArrayOf(Color.argb(225, 11, 14, 20), Color.argb(120, 11, 14, 20), Color.TRANSPARENT),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrim)
            }
            ThumbnailTemplate.NEON_CREATOR -> {
                val glow = Paint().apply {
                    shader = RadialGradient(
                        w * 0.25f, h * 0.85f, w * 0.7f,
                        intArrayOf(Color.argb(150, Color.red(accent), Color.green(accent), Color.blue(accent)), Color.argb(180, 10, 12, 22)),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)
            }
        }

        val displayFont = runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
        val monoFont = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.MONOSPACE
        val bodyFont = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
            ?: Typeface.DEFAULT

        val padX = (w * 0.065f)
        val topPad = if (concept.template == ThumbnailTemplate.CINEMA_POSTER) h * 0.13f else h * 0.08f

        // 3. Optional badge pill
        val badge = concept.badgeText.trim().uppercase(Locale.US)
        if (badge.isNotEmpty()) {
            val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (concept.template == ThumbnailTemplate.MINIMAL_STUDIO) Color.WHITE else Color.parseColor("#081018")
                textSize = (w * 0.025f).coerceIn(20f, 34f)
                typeface = Typeface.create(monoFont, Typeface.BOLD)
                letterSpacing = 0.12f
            }
            val bw = badgePaint.measureText(badge)
            val bpX = 24f
            val bpY = 12f
            val rect = RectF(padX, topPad, padX + bw + bpX * 2, topPad + badgePaint.textSize + bpY * 2)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (concept.template == ThumbnailTemplate.MINIMAL_STUDIO) Color.argb(170, 0, 0, 0) else accent
            }
            canvas.drawRoundRect(rect, 14f, 14f, pillPaint)
            canvas.drawText(badge, padX + bpX, topPad + bpY + badgePaint.textSize * 0.85f, badgePaint)
        }

        // 4. Headline & Subheadline
        val maxTextW = (w * if (concept.template == ThumbnailTemplate.MINIMAL_STUDIO) 0.62f else 0.86f).roundToInt()
        val headSize = (w * (if (vertical) 0.105f else 0.082f)).coerceIn(48f, 118f)
        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = headSize
            typeface = Typeface.create(displayFont, Typeface.BOLD)
            letterSpacing = if (concept.template == ThumbnailTemplate.CINEMA_POSTER) 0.10f else -0.01f
            setShadowLayer(24f, 0f, 8f, Color.argb(210, 0, 0, 0))
        }
        val headText = concept.headline.ifBlank { "UNTITLED CUT" }.uppercase(Locale.US)
        val alignment = if (concept.template == ThumbnailTemplate.CINEMA_POSTER) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
        val headLayout = StaticLayout.Builder.obtain(headText, 0, headText.length, headPaint, maxTextW)
            .setAlignment(alignment)
            .setMaxLines(2)
            .setIncludePad(false)
            .build()

        val subText = concept.subheadline.trim()
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = (headSize * 0.34f).coerceIn(22f, 40f)
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
            setShadowLayer(12f, 0f, 4f, Color.argb(200, 0, 0, 0))
        }
        val subLayout = if (subText.isNotEmpty()) {
            StaticLayout.Builder.obtain(subText, 0, subText.length, subPaint, maxTextW)
                .setAlignment(alignment)
                .setMaxLines(2)
                .build()
        } else null

        val blockHeight = headLayout.height + (subLayout?.height?.plus(14) ?: 0)
        val drawX = when (concept.template) {
            ThumbnailTemplate.CINEMA_POSTER -> (w - maxTextW) / 2f
            else -> padX
        }
        val drawY = when (concept.template) {
            ThumbnailTemplate.MINIMAL_STUDIO -> (h - blockHeight) / 2f
            ThumbnailTemplate.CINEMA_POSTER -> h - blockHeight - h * 0.14f
            else -> h - blockHeight - h * 0.085f
        }

        canvas.save()
        canvas.translate(drawX, drawY)
        headLayout.draw(canvas)
        if (subLayout != null) {
            canvas.translate(0f, headLayout.height + 14f)
            subLayout.draw(canvas)
        }
        canvas.restore()

        return bmp
    }

    suspend fun saveThumbnailToGallery(
        context: Context,
        bitmap: Bitmap,
        title: String,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val safe = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "cutmind" }
            val filename = "${safe}_thumb_${System.currentTimeMillis() % 100000}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Cutmind")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create Gallery entry.")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
            } ?: error("Could not write thumbnail.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }
    }

    suspend fun buildThumbnailShareIntent(
        context: Context,
        bitmap: Bitmap,
        title: String,
    ): Intent? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "thumbnails").apply { mkdirs() }
            val safe = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(20).ifBlank { "cutmind" }
            val file = File(dir, "${safe}_thumb.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    /**
     * Generates a standards-compliant .SRT subtitle file and returns a Share Intent.
     */
    fun buildSrtShareIntent(
        context: Context,
        title: String,
        overlays: List<TextOverlayItem>,
    ): Intent? {
        if (overlays.isEmpty()) return null
        return runCatching {
            val sorted = overlays.sortedBy { it.startMs }
            val srt = buildString {
                sorted.forEachIndexed { index, item ->
                    appendLine(index + 1)
                    appendLine("${toSrtTime(item.startMs)} --> ${toSrtTime(item.endMs)}")
                    appendLine(item.text.trim())
                    appendLine()
                }
            }
            val dir = File(context.cacheDir, "subtitles").apply { mkdirs() }
            val safe = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "cutmind" }
            val file = File(dir, "${safe}.srt")
            file.writeText(srt)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, "$title Subtitles (.SRT)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    private fun toSrtTime(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val hours = clamped / 3_600_000L
        val minutes = (clamped % 3_600_000L) / 60_000L
        val seconds = (clamped % 60_000L) / 1000L
        val millis = clamped % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }
}
