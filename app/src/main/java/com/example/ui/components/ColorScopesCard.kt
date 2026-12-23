package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import com.example.data.model.ColorGradeState
import com.example.media.ColorScopeAnalyzer
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CutRed
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.RenderGreen
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioVoid

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun ColorScopesCard(
    frame: Bitmap?,
    grade: ColorGradeState,
    modifier: Modifier = Modifier,
) {
    if (frame == null) return
    val scopes = remember(frame, grade) {
        ColorScopeAnalyzer.computeScopes(frame, grade, bins = 32)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioVoid)
            .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "RGB & LUMA SCOPES",
                style = MaterialTheme.typography.labelSmall,
                color = CinemaCyan,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Y:${scopes.avgLuma}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
                Text(
                    text = "HI:${scopes.clippedHighlightsPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (scopes.clippedHighlightsPercent > 8) CutRed else GradeAmber,
                )
                Text(
                    text = "LO:${scopes.crushedShadowsPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (scopes.crushedShadowsPercent > 15) CutRed else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) {
            val w = size.width
            val h = size.height

            // Subtle graticule lines (IRE 25 / 50 / 75)
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, h * frac),
                    end = Offset(w, h * frac),
                    strokeWidth = 1f,
                )
            }

            fun drawChannel(bins: FloatArray, color: Color, stroke: Float) {
                if (bins.isEmpty()) return
                val path = Path()
                val step = w / (bins.size - 1).coerceAtLeast(1)
                bins.forEachIndexed { idx, v ->
                    val x = idx * step
                    val y = h - (v.coerceIn(0f, 1f) * (h - 4f)) - 2f
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path = path, color = color, style = Stroke(width = stroke))
            }

            drawChannel(scopes.redBins, Color(0xFFFF5E73).copy(alpha = 0.85f), 2f)
            drawChannel(scopes.greenBins, RenderGreen.copy(alpha = 0.80f), 2f)
            drawChannel(scopes.blueBins, Color(0xFF4DA6FF).copy(alpha = 0.85f), 2f)
            drawChannel(scopes.lumaBins, Color.White.copy(alpha = 0.70f), 1.4f)
        }
        Spacer(Modifier.height(0.dp))
    }
}
