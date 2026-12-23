package com.example.media

import android.graphics.Bitmap
import com.example.data.model.AutoGradeMode
import com.example.data.model.ColorGradeState
import com.example.data.model.LutPreset
import java.util.Locale
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class AutoGradeResult(
    val grade: ColorGradeState,
    val summary: String,
    val avgLumaPercent: Int,
    val contrastSpreadPercent: Int,
    val colorCastNote: String,
)

/**
 * On-device mathematical colorist engine inspired by DaVinci Resolve's Auto Color Balance
 * and Premiere Pro Lumetri Auto Match. Analyzes real frame pixels for exposure, dynamic
 * range, RMS contrast, gray-world white balance, and average saturation, then builds a
 * calibrated ColorGradeState matched to the chosen studio finish.
 */
object AutoGradeEngine {

    fun analyzeAndGrade(
        frame: Bitmap?,
        mode: AutoGradeMode,
    ): AutoGradeResult {
        // Fallback when frame bitmap is still decoding: apply mode's clean studio baseline
        if (frame == null || frame.isRecycled || frame.width < 4 || frame.height < 4) {
            val base = applyModeShaping(
                exposure = 0.08f,
                brightness = 0.02f,
                contrast = 0.14f,
                saturation = 0.10f,
                temperature = 0f,
                tint = 0f,
                redGain = 1f,
                greenGain = 1f,
                blueGain = 1f,
                mode = mode,
            )
            return AutoGradeResult(
                grade = base,
                summary = "${mode.label} studio baseline applied",
                avgLumaPercent = 50,
                contrastSpreadPercent = 65,
                colorCastNote = "Balanced",
            )
        }

        val stepX = (frame.width / 48).coerceAtLeast(1)
        val stepY = (frame.height / 32).coerceAtLeast(1)

        var count = 0
        var sumR = 0.0
        var sumG = 0.0
        var sumB = 0.0
        var sumY = 0.0
        var sumSat = 0.0
        val lumaSamples = ArrayList<Int>(1600)

        var y = 0
        while (y < frame.height) {
            var x = 0
            while (x < frame.width) {
                val px = frame.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF

                val luma = (0.2126f * r + 0.7152f * g + 0.0722f * b)
                val maxC = max(r, max(g, b)).toFloat()
                val minC = min(r, min(g, b)).toFloat()
                val sat = if (maxC > 1f) (maxC - minC) / maxC else 0f

                sumR += r
                sumG += g
                sumB += b
                sumY += luma
                sumSat += sat
                lumaSamples.add(luma.toInt().coerceIn(0, 255))
                count++
                x += stepX
            }
            y += stepY
        }

        if (count == 0 || lumaSamples.isEmpty()) {
            return analyzeAndGrade(null, mode)
        }

        val meanR = (sumR / count).toFloat()
        val meanG = (sumG / count).toFloat()
        val meanB = (sumB / count).toFloat()
        val meanY = (sumY / count).toFloat()
        val meanSat = (sumSat / count).toFloat()

        // Sort luma samples to measure true dynamic range (5th -> 95th percentile)
        lumaSamples.sort()
        val p05 = lumaSamples[(lumaSamples.size * 0.05f).toInt().coerceIn(0, lumaSamples.lastIndex)].toFloat()
        val p95 = lumaSamples[(lumaSamples.size * 0.95f).toInt().coerceIn(0, lumaSamples.lastIndex)].toFloat()
        val dynamicRange = (p95 - p05).coerceAtLeast(12f)

        // RMS standard deviation for contrast sensing
        var sqDiff = 0.0
        for (lv in lumaSamples) {
            val d = lv - meanY
            sqDiff += d * d
        }
        val stdDev = sqrt(sqDiff / count).toFloat()

        // 1. Auto Exposure: pull midtones smoothly toward cinema 18%–45% key target
        val targetLuma = when (mode) {
            AutoGradeMode.BALANCED -> 118f
            AutoGradeMode.HOLLYWOOD -> 108f
            AutoGradeMode.WARM_CINEMA -> 114f
            AutoGradeMode.MOODY_THRILLER -> 94f
            AutoGradeMode.BROADCAST -> 124f
        }
        val exposureRatio = (targetLuma / meanY.coerceAtLeast(24f)).coerceIn(0.60f, 1.85f)
        val rawExposure = (log2(exposureRatio) * 0.58f).coerceIn(-0.48f, 0.55f)

        // Protect highlights from blowing out if 95th percentile is already bright
        val exposure = if (p95 > 238f && rawExposure > 0f) rawExposure * 0.35f else rawExposure

        // Subtle lift if shadows are heavily crushed
        val brightness = when {
            p05 < 12f && meanY < 90f -> 0.12f
            p05 > 48f -> -0.06f
            else -> 0f
        }

        // 2. Auto Contrast: boost flat log/washed-out footage, gently tame ultra-harsh scenes
        val targetSpread = 165f
        val rangeDelta = (targetSpread - dynamicRange) / targetSpread
        val stdFactor = (58f - stdDev) / 140f
        val autoContrast = (rangeDelta * 0.42f + stdFactor * 0.35f).coerceIn(-0.14f, 0.38f)

        // 3. Auto Saturation: enrich muted footage without neon oversaturation
        val targetSat = when (mode) {
            AutoGradeMode.BALANCED -> 0.34f
            AutoGradeMode.HOLLYWOOD -> 0.38f
            AutoGradeMode.WARM_CINEMA -> 0.35f
            AutoGradeMode.MOODY_THRILLER -> 0.24f
            AutoGradeMode.BROADCAST -> 0.36f
        }
        val autoSat = ((targetSat - meanSat) * 0.85f).coerceIn(-0.18f, 0.34f)

        // 4. Gray-World Auto White Balance (damped 45% to preserve natural golden hour / sunset intent)
        val grayRef = (meanR + meanG + meanB) / 3f
        val rawRGain = (grayRef / meanR.coerceAtLeast(18f)).coerceIn(0.75f, 1.30f)
        val rawGGain = (grayRef / meanG.coerceAtLeast(18f)).coerceIn(0.80f, 1.25f)
        val rawBGain = (grayRef / meanB.coerceAtLeast(18f)).coerceIn(0.75f, 1.30f)

        val wbStrength = 0.45f
        val redGain = (1f + (rawRGain - 1f) * wbStrength).coerceIn(0.85f, 1.18f)
        val greenGain = (1f + (rawGGain - 1f) * wbStrength).coerceIn(0.88f, 1.14f)
        val blueGain = (1f + (rawBGain - 1f) * wbStrength).coerceIn(0.85f, 1.18f)

        val castDelta = meanR - meanB
        val temperature = ((-castDelta / 255f) * 0.42f).coerceIn(-0.26f, 0.26f)
        val greenExcess = meanG - (meanR + meanB) * 0.5f
        val tint = ((greenExcess / 255f) * 0.36f).coerceIn(-0.18f, 0.18f)

        val castNote = when {
            castDelta > 18f -> "Corrected warm cast"
            castDelta < -18f -> "Corrected cool cast"
            greenExcess > 14f -> "Neutralized green tint"
            else -> "Neutral WB"
        }

        val shaped = applyModeShaping(
            exposure = exposure,
            brightness = brightness,
            contrast = autoContrast,
            saturation = autoSat,
            temperature = temperature,
            tint = tint,
            redGain = redGain,
            greenGain = greenGain,
            blueGain = blueGain,
            mode = mode,
        )

        val evText = String.format(Locale.US, "%+.2f EV", shaped.exposure)
        val conText = String.format(Locale.US, "%+.0f Con", shaped.contrast * 100f)
        val satText = String.format(Locale.US, "%+.0f Sat", shaped.saturation * 100f)
        val summary = "$castNote • $evText • $conText • $satText"

        return AutoGradeResult(
            grade = shaped,
            summary = summary,
            avgLumaPercent = ((meanY / 255f) * 100f).toInt().coerceIn(0, 100),
            contrastSpreadPercent = ((dynamicRange / 255f) * 100f).toInt().coerceIn(0, 100),
            colorCastNote = castNote,
        )
    }

    /**
     * Smoothly blends any ColorGradeState against neutral Rec.709 (0.0 = original, 1.0 = full preset,
     * up to 1.5 = intensified movie look).
     */
    fun scaleIntensity(target: ColorGradeState, intensity: Float): ColorGradeState {
        val k = intensity.coerceIn(0f, 1.5f)
        return target.copy(
            exposure = (target.exposure * k).coerceIn(-1f, 1f),
            brightness = (target.brightness * k).coerceIn(-1f, 1f),
            contrast = (target.contrast * k).coerceIn(-1f, 1f),
            saturation = (target.saturation * k).coerceIn(-1f, 1f),
            temperature = (target.temperature * k).coerceIn(-1f, 1f),
            tint = (target.tint * k).coerceIn(-1f, 1f),
            fade = (target.fade * k).coerceIn(0f, 0.4f),
            vignette = (target.vignette * k).coerceIn(0f, 1f),
            redGain = (1f + (target.redGain - 1f) * k).coerceIn(0.5f, 1.5f),
            greenGain = (1f + (target.greenGain - 1f) * k).coerceIn(0.5f, 1.5f),
            blueGain = (1f + (target.blueGain - 1f) * k).coerceIn(0.5f, 1.5f),
            lutPreset = if (k < 0.08f) LutPreset.NONE else target.lutPreset,
        )
    }

    private fun applyModeShaping(
        exposure: Float,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        temperature: Float,
        tint: Float,
        redGain: Float,
        greenGain: Float,
        blueGain: Float,
        mode: AutoGradeMode,
    ): ColorGradeState {
        return when (mode) {
            AutoGradeMode.BALANCED -> ColorGradeState(
                exposure = exposure,
                brightness = brightness,
                contrast = contrast.coerceIn(-0.4f, 0.55f),
                saturation = saturation.coerceIn(-0.4f, 0.55f),
                temperature = temperature,
                tint = tint,
                fade = 0.02f,
                vignette = 0.14f,
                redGain = redGain,
                greenGain = greenGain,
                blueGain = blueGain,
                lutPreset = LutPreset.NONE,
            )
            AutoGradeMode.HOLLYWOOD -> ColorGradeState(
                exposure = (exposure + 0.03f).coerceIn(-1f, 1f),
                brightness = brightness,
                contrast = (contrast + 0.14f).coerceIn(-1f, 1f),
                saturation = (saturation + 0.08f).coerceIn(-1f, 1f),
                temperature = (temperature + 0.08f).coerceIn(-1f, 1f),
                tint = tint,
                fade = 0.03f,
                vignette = 0.28f,
                redGain = (redGain * 1.03f).coerceIn(0.5f, 1.5f),
                greenGain = greenGain,
                blueGain = (blueGain * 0.98f).coerceIn(0.5f, 1.5f),
                lutPreset = LutPreset.TEAL_ORANGE,
            )
            AutoGradeMode.WARM_CINEMA -> ColorGradeState(
                exposure = (exposure + 0.02f).coerceIn(-1f, 1f),
                brightness = brightness,
                contrast = (contrast + 0.08f).coerceIn(-1f, 1f),
                saturation = (saturation + 0.04f).coerceIn(-1f, 1f),
                temperature = (temperature + 0.18f).coerceIn(-1f, 1f),
                tint = (tint + 0.03f).coerceIn(-1f, 1f),
                fade = 0.06f,
                vignette = 0.24f,
                redGain = (redGain * 1.04f).coerceIn(0.5f, 1.5f),
                greenGain = greenGain,
                blueGain = (blueGain * 0.93f).coerceIn(0.5f, 1.5f),
                lutPreset = LutPreset.KODAK_2383,
            )
            AutoGradeMode.MOODY_THRILLER -> ColorGradeState(
                exposure = (exposure - 0.10f).coerceIn(-1f, 1f),
                brightness = (brightness - 0.04f).coerceIn(-1f, 1f),
                contrast = (contrast + 0.20f).coerceIn(-1f, 1f),
                saturation = (saturation - 0.16f).coerceIn(-1f, 1f),
                temperature = (temperature - 0.16f).coerceIn(-1f, 1f),
                tint = (tint - 0.05f).coerceIn(-1f, 1f),
                fade = 0.04f,
                vignette = 0.42f,
                redGain = (redGain * 0.95f).coerceIn(0.5f, 1.5f),
                greenGain = (greenGain * 1.02f).coerceIn(0.5f, 1.5f),
                blueGain = (blueGain * 1.06f).coerceIn(0.5f, 1.5f),
                lutPreset = LutPreset.COOL_CINEMA,
            )
            AutoGradeMode.BROADCAST -> ColorGradeState(
                exposure = (exposure + 0.05f).coerceIn(-1f, 1f),
                brightness = (brightness + 0.02f).coerceIn(-1f, 1f),
                contrast = (contrast + 0.10f).coerceIn(-1f, 1f),
                saturation = (saturation + 0.12f).coerceIn(-1f, 1f),
                temperature = temperature * 0.7f,
                tint = tint * 0.7f,
                fade = 0f,
                vignette = 0.08f,
                redGain = redGain,
                greenGain = greenGain,
                blueGain = blueGain,
                lutPreset = LutPreset.VIVID_POP,
            )
        }
    }
}
