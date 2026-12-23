package com.example.media

import android.graphics.Bitmap
import androidx.media3.common.util.UnstableApi
import com.example.data.model.ColorGradeState
import kotlin.math.max
import kotlin.math.roundToInt

data class RgbScopeData(
    val redBins: FloatArray,
    val greenBins: FloatArray,
    val blueBins: FloatArray,
    val lumaBins: FloatArray,
    val avgLuma: Int,
    val clippedHighlightsPercent: Int,
    val crushedShadowsPercent: Int,
)

@UnstableApi
object ColorScopeAnalyzer {

    /**
     * Computes a real 32-bin RGB + Rec.709 Luminance histogram from an actual video keyframe
     * transformed by the live color grading matrix (DaVinci Resolve-style scopes).
     */
    fun computeScopes(frame: Bitmap, grade: ColorGradeState, bins: Int = 32): RgbScopeData {
        val m = Media3EffectFactory.buildAndroidColorMatrix(grade)
        val rCounts = IntArray(bins)
        val gCounts = IntArray(bins)
        val bCounts = IntArray(bins)
        val yCounts = IntArray(bins)

        val stepX = (frame.width / 36).coerceAtLeast(1)
        val stepY = (frame.height / 24).coerceAtLeast(1)
        var total = 0
        var lumaSum = 0L
        var clipped = 0
        var crushed = 0

        var y = 0
        while (y < frame.height) {
            var x = 0
            while (x < frame.width) {
                val px = frame.getPixel(x, y)
                val sr = ((px shr 16) and 0xFF).toFloat()
                val sg = ((px shr 8) and 0xFF).toFloat()
                val sb = (px and 0xFF).toFloat()

                val dr = (m[0] * sr + m[1] * sg + m[2] * sb + m[4]).coerceIn(0f, 255f)
                val dg = (m[5] * sr + m[6] * sg + m[7] * sb + m[9]).coerceIn(0f, 255f)
                val db = (m[10] * sr + m[11] * sg + m[12] * sb + m[14]).coerceIn(0f, 255f)
                val dy = (0.2126f * dr + 0.7152f * dg + 0.0722f * db).coerceIn(0f, 255f)

                val ri = ((dr / 255f) * (bins - 1)).roundToInt().coerceIn(0, bins - 1)
                val gi = ((dg / 255f) * (bins - 1)).roundToInt().coerceIn(0, bins - 1)
                val bi = ((db / 255f) * (bins - 1)).roundToInt().coerceIn(0, bins - 1)
                val yi = ((dy / 255f) * (bins - 1)).roundToInt().coerceIn(0, bins - 1)

                rCounts[ri]++
                gCounts[gi]++
                bCounts[bi]++
                yCounts[yi]++

                lumaSum += dy.toLong()
                if (dy >= 246f) clipped++
                if (dy <= 10f) crushed++
                total++
                x += stepX
            }
            y += stepY
        }

        val maxVal = max(
            max(rCounts.maxOrNull() ?: 1, gCounts.maxOrNull() ?: 1),
            max(bCounts.maxOrNull() ?: 1, yCounts.maxOrNull() ?: 1),
        ).coerceAtLeast(1).toFloat()

        val safeTotal = total.coerceAtLeast(1)
        return RgbScopeData(
            redBins = FloatArray(bins) { rCounts[it] / maxVal },
            greenBins = FloatArray(bins) { gCounts[it] / maxVal },
            blueBins = FloatArray(bins) { bCounts[it] / maxVal },
            lumaBins = FloatArray(bins) { yCounts[it] / maxVal },
            avgLuma = ((lumaSum / safeTotal.toFloat()) / 255f * 100f).roundToInt(),
            clippedHighlightsPercent = (clipped * 100f / safeTotal).roundToInt(),
            crushedShadowsPercent = (crushed * 100f / safeTotal).roundToInt(),
        )
    }
}
