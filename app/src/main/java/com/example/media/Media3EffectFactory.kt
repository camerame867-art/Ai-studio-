package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.Effect
import androidx.media3.common.OverlaySettings
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Crop
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextureOverlay
import com.example.R
import com.example.data.model.ColorGradeState
import com.example.data.model.LutPreset
import com.example.data.model.OverlayPosition
import com.example.data.model.OverlayStyle
import com.example.data.model.TextOverlayItem
import com.example.data.model.TransformState
import com.example.data.model.VideoEditState
import com.example.data.model.VideoMetadataInfo
import com.google.common.collect.ImmutableList
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

@UnstableApi
object Media3EffectFactory {

    /**
     * Builds the real Media3 OpenGL video effects pipeline used by BOTH
     * live ExoPlayer preview and Media3 Transformer 4K/HEVC MP4 export.
     */
    fun buildEffects(
        context: Context,
        editState: VideoEditState,
        metadata: VideoMetadataInfo,
        includeOverlays: Boolean,
        targetHeight: Int? = null,
        includeWatermark: Boolean = false,
        bypassAll: Boolean = false,
    ): List<Effect> {
        if (bypassAll) {
            return if (targetHeight != null) listOf(Presentation.createForHeight(targetHeight)) else emptyList()
        }

        val effects = mutableListOf<Effect>()

        // 1. Color grading (16 LUTs + Exposure + Brightness + Contrast + Sat + Temp + Tint + Fade + RGB)
        if (!editState.colorGrade.isDefault) {
            val matrix = buildColorMatrix4x4(editState.colorGrade)
            effects.add(CutmindColorMatrixEffect(matrix))
        }

        // 2. Transform (Zoom, Flip H, Rotate)
        val t = editState.transform
        if (t.zoomScale != 1f || t.flipHorizontal || t.rotationDegrees != 0) {
            val sx = if (t.flipHorizontal) -t.zoomScale else t.zoomScale
            val sy = t.zoomScale
            effects.add(
                ScaleAndRotateTransformation.Builder()
                    .setScale(sx, sy)
                    .setRotationDegrees(t.rotationDegrees.toFloat())
                    .build()
            )
        }

        // 3. Aspect Ratio Crop
        val desiredRatio = t.aspectRatio.ratio
        if (desiredRatio != null) {
            val baseW = if (t.rotationDegrees % 180 != 0) metadata.displayHeight else metadata.displayWidth
            val baseH = if (t.rotationDegrees % 180 != 0) metadata.displayWidth else metadata.displayHeight
            if (baseW > 0 && baseH > 0) {
                val srcRatio = baseW.toFloat() / baseH.toFloat()
                if (abs(srcRatio - desiredRatio) > 0.02f) {
                    if (srcRatio > desiredRatio) {
                        val keepHalf = (desiredRatio / srcRatio).coerceIn(0.15f, 1f)
                        effects.add(Crop(-keepHalf, keepHalf, -1f, 1f))
                    } else {
                        val keepHalf = (srcRatio / desiredRatio).coerceIn(0.15f, 1f)
                        effects.add(Crop(-1f, 1f, -keepHalf, keepHalf))
                    }
                }
            }
        }

        // 4. Resolution Scaling (supports 480p -> 720p -> 1080p -> 1440p 2K -> 2160p 4K UHD!)
        if (targetHeight != null && targetHeight > 0) {
            effects.add(Presentation.createForHeight(targetHeight))
        }

        // 5. Real GPU Overlays (Vignette, Text Titles/Captions, Fade In/Out, Optional Watermark)
        val overlayList = mutableListOf<TextureOverlay>()
        val (outW, outH) = computeExportDimensions(metadata, editState.transform, targetHeight)

        if (editState.colorGrade.vignette > 0.02f) {
            overlayList.add(VignetteBitmapOverlay(editState.colorGrade.vignette))
        }

        if (includeOverlays) {
            editState.overlays.forEach { item ->
                overlayList.add(
                    TimedTextBitmapOverlay(
                        context = context.applicationContext,
                        item = item,
                        trimOffsetMs = editState.trimStartMs,
                        outputWidth = outW,
                    )
                )
            }

            if (editState.fadeInMs > 0L || editState.fadeOutMs > 0L) {
                val srcDuration = metadata.durationMs.coerceAtLeast(1000L)
                val trimStart = editState.trimStartMs.coerceIn(0L, srcDuration)
                val trimEnd = if (editState.trimEndMs in (trimStart + 100L)..srcDuration) editState.trimEndMs else srcDuration
                val clippedDurationMs = (trimEnd - trimStart).coerceAtLeast(500L)
                overlayList.add(
                    FadeCurtainOverlay(
                        fadeInMs = editState.fadeInMs,
                        fadeOutMs = editState.fadeOutMs,
                        totalClipMs = clippedDurationMs,
                    )
                )
            }

            if (includeWatermark) {
                overlayList.add(StudioWatermarkOverlay(context.applicationContext, outW))
            }
        }

        if (overlayList.isNotEmpty()) {
            val immutable: List<TextureOverlay> = ImmutableList.copyOf(overlayList)
            effects.add(OverlayEffect(immutable))
        }

        return effects
    }

    fun computeExportDimensions(
        metadata: VideoMetadataInfo,
        transform: TransformState,
        targetHeight: Int?,
    ): Pair<Int, Int> {
        val rotW = if (transform.rotationDegrees % 180 != 0) metadata.displayHeight else metadata.displayWidth
        val rotH = if (transform.rotationDegrees % 180 != 0) metadata.displayWidth else metadata.displayHeight
        var w = rotW.coerceAtLeast(320)
        var h = rotH.coerceAtLeast(320)
        val desiredRatio = transform.aspectRatio.ratio
        if (desiredRatio != null) {
            val srcRatio = w.toFloat() / h.toFloat()
            if (srcRatio > desiredRatio) {
                w = (h * desiredRatio).roundToInt()
            } else {
                h = (w / desiredRatio).roundToInt()
            }
        }
        if (targetHeight != null && targetHeight > 0) {
            val ratio = w.toFloat() / h.toFloat()
            h = targetHeight
            w = (targetHeight * ratio).roundToInt()
        }
        val evenW = (w / 2) * 2
        val evenH = (h / 2) * 2
        return evenW.coerceAtLeast(240) to evenH.coerceAtLeast(240)
    }

    fun buildColorMatrix4x4(grade: ColorGradeState): FloatArray {
        val exposureMul = 2f.pow(grade.exposure * 0.85f)
        val contrastMul = (1f + grade.contrast * 0.65f).coerceIn(0.25f, 2.2f)
        val sat = (1f + grade.saturation).coerceIn(0f, 2.4f)

        var lutSat = 1f
        var lutContrast = 1f
        var lutR = 1f
        var lutG = 1f
        var lutB = 1f
        var offsetR = 0f
        var offsetG = 0f
        var offsetB = 0f

        when (grade.lutPreset) {
            LutPreset.NONE -> Unit
            LutPreset.TEAL_ORANGE -> {
                lutContrast = 1.12f; lutSat = 1.18f
                lutR = 1.08f; lutG = 1.01f; lutB = 0.94f
                offsetR = 0.02f; offsetG = 0.0f; offsetB = 0.04f
            }
            LutPreset.KODAK_2383 -> {
                lutContrast = 1.16f; lutSat = 1.08f
                lutR = 1.06f; lutG = 1.02f; lutB = 0.91f
                offsetR = 0.025f; offsetG = 0.01f; offsetB = -0.02f
            }
            LutPreset.NOIR_BW -> {
                lutSat = 0f; lutContrast = 1.28f
                offsetR = -0.02f; offsetG = -0.02f; offsetB = -0.02f
            }
            LutPreset.CYBER_NEON -> {
                lutContrast = 1.22f; lutSat = 1.38f
                lutR = 0.94f; lutG = 1.02f; lutB = 1.16f
                offsetR = 0.04f; offsetG = -0.01f; offsetB = 0.05f
            }
            LutPreset.GOLDEN_HOUR -> {
                lutContrast = 1.06f; lutSat = 1.20f
                lutR = 1.14f; lutG = 1.04f; lutB = 0.84f
                offsetR = 0.03f; offsetG = 0.01f; offsetB = -0.03f
            }
            LutPreset.MATTE_FILM -> {
                lutContrast = 0.88f; lutSat = 0.82f
                lutR = 1.02f; lutG = 1.0f; lutB = 0.96f
                offsetR = 0.06f; offsetG = 0.055f; offsetB = 0.05f
            }
            LutPreset.COOL_CINEMA -> {
                lutContrast = 1.14f; lutSat = 0.92f
                lutR = 0.90f; lutG = 0.99f; lutB = 1.12f
                offsetR = -0.02f; offsetG = 0.0f; offsetB = 0.035f
            }
            LutPreset.VIVID_POP -> {
                lutContrast = 1.15f; lutSat = 1.42f
                lutR = 1.03f; lutG = 1.02f; lutB = 1.03f
            }
            LutPreset.BLEACH_BYPASS -> {
                lutContrast = 1.32f; lutSat = 0.42f
                lutR = 1.01f; lutG = 1.01f; lutB = 0.98f
            }
            LutPreset.ARRI_LOG_C -> {
                lutContrast = 1.08f; lutSat = 0.94f
                lutR = 1.03f; lutG = 1.01f; lutB = 0.98f
                offsetR = 0.035f; offsetG = 0.038f; offsetB = 0.045f
            }
            LutPreset.FUJI_ETERNA -> {
                lutContrast = 0.96f; lutSat = 0.88f
                lutR = 0.97f; lutG = 1.05f; lutB = 1.01f
                offsetR = 0.02f; offsetG = 0.03f; offsetB = 0.025f
            }
            LutPreset.MOODY_TEAL -> {
                lutContrast = 1.24f; lutSat = 0.78f
                lutR = 0.86f; lutG = 1.01f; lutB = 1.10f
                offsetR = -0.03f; offsetG = 0.0f; offsetB = 0.02f
            }
            LutPreset.SCIFI_MATRIX -> {
                lutContrast = 1.26f; lutSat = 0.65f
                lutR = 0.82f; lutG = 1.15f; lutB = 0.88f
                offsetR = -0.02f; offsetG = 0.025f; offsetB = -0.01f
            }
            LutPreset.VINTAGE_70S -> {
                lutContrast = 0.94f; lutSat = 1.12f
                lutR = 1.16f; lutG = 1.03f; lutB = 0.78f
                offsetR = 0.045f; offsetG = 0.025f; offsetB = -0.01f
            }
            LutPreset.HIGH_KEY_CLEAN -> {
                lutContrast = 1.05f; lutSat = 1.06f
                lutR = 1.06f; lutG = 1.05f; lutB = 1.04f
                offsetR = 0.06f; offsetG = 0.06f; offsetB = 0.055f
            }
        }

        val finalSat = (sat * lutSat).coerceIn(0f, 2.5f)
        val finalContrast = (contrastMul * lutContrast).coerceIn(0.25f, 2.5f)

        val tempR = 1f + grade.temperature * 0.22f
        val tempB = 1f - grade.temperature * 0.22f
        val tintG = 1f - grade.tint * 0.16f
        val tintRB = 1f + grade.tint * 0.08f

        val gainR = grade.redGain * lutR * tempR * tintRB * exposureMul
        val gainG = grade.greenGain * lutG * tintG * exposureMul
        val gainB = grade.blueGain * lutB * tempB * tintRB * exposureMul

        val lr = 0.2126f
        val lg = 0.7152f
        val lb = 0.0722f
        val invSat = 1f - finalSat

        val r0 = (lr * invSat + finalSat) * finalContrast * gainR
        val r1 = (lg * invSat) * finalContrast * gainR
        val r2 = (lb * invSat) * finalContrast * gainR

        val g0 = (lr * invSat) * finalContrast * gainG
        val g1 = (lg * invSat + finalSat) * finalContrast * gainG
        val g2 = (lb * invSat) * finalContrast * gainG

        val b0 = (lr * invSat) * finalContrast * gainB
        val b1 = (lg * invSat) * finalContrast * gainB
        val b2 = (lb * invSat + finalSat) * finalContrast * gainB

        val fadeLift = grade.fade * 0.42f
        val brightOffset = grade.brightness * 0.28f + fadeLift
        val contrastOffset = 0.5f * (1f - finalContrast)
        val tr = brightOffset + contrastOffset * gainR + offsetR
        val tg = brightOffset + contrastOffset * gainG + offsetG
        val tb = brightOffset + contrastOffset * gainB + offsetB

        return floatArrayOf(
            r0, g0, b0, 0f,
            r1, g1, b1, 0f,
            r2, g2, b2, 0f,
            tr, tg, tb, 1f,
        )
    }

    fun buildAndroidColorMatrix(grade: ColorGradeState): FloatArray {
        val m = buildColorMatrix4x4(grade)
        return floatArrayOf(
            m[0], m[4], m[8], 0f, m[12] * 255f,
            m[1], m[5], m[9], 0f, m[13] * 255f,
            m[2], m[6], m[10], 0f, m[14] * 255f,
            0f, 0f, 0f, 1f, 0f,
        )
    }
}

@UnstableApi
private class CutmindColorMatrixEffect(
    private val matrix4x4: FloatArray,
) : RgbMatrix {
    override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray = matrix4x4
}

@UnstableApi
private class VignetteBitmapOverlay(
    private val strength: Float,
) : BitmapOverlay() {
    private val vignetteBitmap: Bitmap by lazy {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val alpha = (strength.coerceIn(0f, 1f) * 205f).roundToInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size / 2f,
                size / 2f,
                size * 0.68f,
                intArrayOf(
                    AndroidColor.TRANSPARENT,
                    AndroidColor.TRANSPARENT,
                    AndroidColor.argb(alpha, 0, 0, 0),
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        bmp
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap = vignetteBitmap
}

@UnstableApi
private class FadeCurtainOverlay(
    private val fadeInMs: Long,
    private val fadeOutMs: Long,
    private val totalClipMs: Long,
) : BitmapOverlay() {
    private val blackPixel: Bitmap by lazy {
        Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.BLACK)
        }
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap = blackPixel

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
        val ms = presentationTimeUs / 1000L
        var alpha = 0f
        if (fadeInMs > 0L && ms in 0L until fadeInMs) {
            alpha = maxOf(alpha, 1f - (ms.toFloat() / fadeInMs.toFloat()))
        }
        if (fadeOutMs > 0L && ms > (totalClipMs - fadeOutMs)) {
            val elapsed = ms - (totalClipMs - fadeOutMs)
            alpha = maxOf(alpha, (elapsed.toFloat() / fadeOutMs.toFloat()).coerceIn(0f, 1f))
        }
        return StaticOverlaySettings.Builder()
            .setScale(4f, 4f)
            .setAlphaScale(alpha.coerceIn(0f, 1f))
            .build()
    }
}

@UnstableApi
private class StudioWatermarkOverlay(
    private val context: Context,
    private val videoWidth: Int,
) : BitmapOverlay() {
    private val watermarkBitmap: Bitmap by lazy {
        val fontSize = (videoWidth * 0.025f).coerceIn(14f, 38f)
        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
        val text = "CUTMIND"
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(210, 240, 244, 248)
            textSize = fontSize
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            letterSpacing = 0.16f
        }
        val tw = paint.measureText(text)
        val padX = (fontSize * 0.65f).roundToInt()
        val padY = (fontSize * 0.35f).roundToInt()
        val w = (tw + padX * 2).roundToInt().coerceAtLeast(16)
        val h = (fontSize + padY * 2).roundToInt().coerceAtLeast(16)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(120, 11, 14, 20) }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), fontSize * 0.35f, fontSize * 0.35f, bg)
        val baseline = padY + fontSize * 0.85f
        canvas.drawText(text, padX.toFloat(), baseline, paint)
        bmp
    }

    private val settings = StaticOverlaySettings.Builder()
        .setBackgroundFrameAnchor(0.92f, -0.88f)
        .setOverlayFrameAnchor(1f, -1f)
        .build()

    override fun getBitmap(presentationTimeUs: Long): Bitmap = watermarkBitmap
    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings = settings
}

@UnstableApi
private class TimedTextBitmapOverlay(
    private val context: Context,
    private val item: TextOverlayItem,
    private val trimOffsetMs: Long,
    private val outputWidth: Int,
) : BitmapOverlay() {

    private val emptyBitmap: Bitmap by lazy {
        Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
    }

    private val renderedBitmap: Bitmap by lazy {
        renderTextOverlayBitmap(context, item, outputWidth)
    }

    private val settings: StaticOverlaySettings by lazy {
        val yAnchor = when (item.position) {
            OverlayPosition.TOP -> 0.72f
            OverlayPosition.CENTER -> 0.0f
            OverlayPosition.LOWER_THIRD -> -0.68f
        }
        StaticOverlaySettings.Builder()
            .setBackgroundFrameAnchor(0f, yAnchor)
            .setOverlayFrameAnchor(0f, 0f)
            .build()
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val currentMs = trimOffsetMs + (presentationTimeUs / 1000L)
        return if (currentMs in item.startMs..item.endMs) renderedBitmap else emptyBitmap
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings = settings
}

private fun renderTextOverlayBitmap(
    context: Context,
    item: TextOverlayItem,
    videoWidth: Int,
): Bitmap {
    val maxWidth = (videoWidth * 0.84f).roundToInt().coerceIn(280, 2600)
    val fontSize = when (item.style) {
        OverlayStyle.CINEMA_TITLE -> (videoWidth * 0.068f).coerceIn(26f, 148f)
        OverlayStyle.HOOK_BOLD -> (videoWidth * 0.056f).coerceIn(24f, 120f)
        OverlayStyle.SUBTITLE -> (videoWidth * 0.042f).coerceIn(20f, 92f)
        OverlayStyle.MINIMAL_MONO -> (videoWidth * 0.036f).coerceIn(18f, 76f)
    }
    val fontRes = when (item.style) {
        OverlayStyle.CINEMA_TITLE, OverlayStyle.HOOK_BOLD -> R.font.space_grotesk
        OverlayStyle.SUBTITLE -> R.font.inter
        OverlayStyle.MINIMAL_MONO -> R.font.jetbrains_mono
    }
    val baseTypeface = runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull()
        ?: Typeface.DEFAULT_BOLD

    val textColor = runCatching { AndroidColor.parseColor(item.colorHex) }
        .getOrDefault(AndroidColor.WHITE)

    val displayText = if (item.style == OverlayStyle.CINEMA_TITLE || item.style == OverlayStyle.HOOK_BOLD) {
        item.text.uppercase()
    } else item.text

    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = fontSize
        typeface = Typeface.create(
            baseTypeface,
            if (item.style == OverlayStyle.HOOK_BOLD || item.style == OverlayStyle.CINEMA_TITLE) {
                Typeface.BOLD
            } else Typeface.NORMAL
        )
        letterSpacing = if (item.style == OverlayStyle.CINEMA_TITLE) 0.14f else 0.02f
        setShadowLayer(fontSize * 0.18f, 0f, fontSize * 0.06f, AndroidColor.argb(180, 0, 0, 0))
    }

    val padX = (fontSize * 0.7f).roundToInt()
    val padY = (fontSize * 0.42f).roundToInt()
    val layoutWidth = (maxWidth - padX * 2).coerceAtLeast(120)
    val layout = StaticLayout.Builder.obtain(displayText, 0, displayText.length, paint, layoutWidth)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setIncludePad(true)
        .build()

    val bmpW = (layout.width + padX * 2).coerceAtLeast(8)
    val bmpH = (layout.height + padY * 2).coerceAtLeast(8)
    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    if (item.style == OverlayStyle.SUBTITLE || item.style == OverlayStyle.HOOK_BOLD) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (item.style == OverlayStyle.HOOK_BOLD) {
                AndroidColor.argb(210, 11, 14, 20)
            } else {
                AndroidColor.argb(155, 0, 0, 0)
            }
        }
        val radius = fontSize * 0.35f
        canvas.drawRoundRect(RectF(0f, 0f, bmpW.toFloat(), bmpH.toFloat()), radius, radius, bgPaint)
    }

    canvas.save()
    canvas.translate(padX.toFloat(), padY.toFloat())
    layout.draw(canvas)
    canvas.restore()
    return bitmap
}
