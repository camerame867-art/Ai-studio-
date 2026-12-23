package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioState
import com.example.data.model.AutoGradeMode
import com.example.data.model.ColorGradeState
import com.example.data.model.CustomLutPreset
import com.example.data.model.LutPreset
import com.example.data.model.OverlayPosition
import com.example.data.model.OverlayStyle
import com.example.data.model.SpeedRampPreset
import com.example.data.model.StudioGradeProfile
import com.example.data.model.TextOverlayItem
import com.example.data.model.TransformState
import com.example.data.model.VideoProject
import com.example.media.Media3EffectFactory
import com.example.ui.AiTaskState
import com.example.ui.components.ColorScopesCard
import com.example.ui.components.GradedSliderRow
import com.example.ui.components.StudioAutoGradeSection
import com.example.ui.components.StudioBadge
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCyanContainer
import com.example.ui.theme.CutRed
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeAmberContainer
import com.example.ui.theme.MindViolet
import com.example.ui.theme.OnCinemaCyan
import com.example.ui.theme.OnCinemaCyanContainer
import com.example.ui.theme.OnGradeAmberContainer
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioHighest
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioVoid
import java.util.Locale

private val SpeedPresets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f)
private val OverlayColorSwatches = listOf("#FFFFFF", "#00E5FF", "#FFB020", "#FF5470", "#2CE59B", "#DDD6FE")

@Composable
fun TimelinePanel(
    project: VideoProject,
    frames: List<Bitmap>,
    currentPositionMs: Long,
    isPro: Boolean,
    onSeekTo: (Long) -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onFadesChange: (Long, Long) -> Unit,
    onSpeedChange: (Float, Boolean) -> Unit,
    onToggleSegment: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val durationMs = project.metadata.durationMs.coerceAtLeast(1000L)
    val state = project.editState
    val trimStart = state.trimStartMs.coerceIn(0L, durationMs)
    val trimEnd = if (state.trimEndMs in 1L..durationMs) state.trimEndMs else durationMs

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Real Filmstrip Scrubber
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Timeline Trim",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${formatTimecode(trimStart, true)} → ${formatTimecode(trimEnd, true)} (${formatTimecode((trimEnd - trimStart).coerceAtLeast(0L), true)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaCyan,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioVoid)
                    .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeekTo((frac * durationMs).toLong())
                        }
                    },
            ) {
                if (frames.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        frames.forEach { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Timeline frame",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Extracting filmstrip frames…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Dim outside trim region + highlight active window
                val startFrac = (trimStart.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val endFrac = (trimEnd.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val playFrac = (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                Row(modifier = Modifier.fillMaxSize()) {
                    if (startFrac > 0.002f) {
                        Box(
                            modifier = Modifier
                                .weight(startFrac)
                                .fillMaxHeight()
                                .background(StudioVoid.copy(alpha = 0.72f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight((endFrac - startFrac).coerceAtLeast(0.01f))
                            .fillMaxHeight()
                            .border(2.dp, CinemaCyan, RoundedCornerShape(4.dp))
                    )
                    if (endFrac < 0.998f) {
                        Box(
                            modifier = Modifier
                                .weight(1f - endFrac)
                                .fillMaxHeight()
                                .background(StudioVoid.copy(alpha = 0.72f))
                        )
                    }
                }

                // Playhead indicator
                Row(modifier = Modifier.fillMaxSize()) {
                    if (playFrac > 0.005f) Spacer(Modifier.weight(playFrac))
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .background(Color.White)
                    )
                    if (playFrac < 0.995f) Spacer(Modifier.weight(1f - playFrac))
                }
            }

            RangeSlider(
                value = trimStart.toFloat()..trimEnd.toFloat(),
                onValueChange = { range ->
                    onTrimChange(range.start.toLong(), range.endInclusive.toLong())
                },
                valueRange = 0f..durationMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = CinemaCyan,
                    activeTrackColor = CinemaCyan,
                    inactiveTrackColor = StudioOutline,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onTrimChange(currentPositionMs, trimEnd) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("set_in_point_button"),
                ) {
                    Text("Set IN (${formatTimecode(currentPositionMs, true)})", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { onTrimChange(trimStart, currentPositionMs) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("set_out_point_button"),
                ) {
                    Text("Set OUT (${formatTimecode(currentPositionMs, true)})", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Playback Speed Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Playback Speed", style = MaterialTheme.typography.titleSmall)
                StudioBadge(
                    text = String.format(Locale.US, "%.2fx", state.playbackSpeed),
                    containerColor = GradeAmberContainer,
                    contentColor = OnGradeAmberContainer,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpeedPresets.forEach { spd ->
                    val selected = kotlin.math.abs(state.playbackSpeed - spd) < 0.03f
                    Surface(
                        onClick = { onSpeedChange(spd, false) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) CinemaCyanContainer else StudioElevated,
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (selected) CinemaCyan else StudioOutline,
                                RoundedCornerShape(10.dp),
                            ),
                    ) {
                        Text(
                            text = if (spd % 1f == 0f) "${spd.toInt()}x" else "${spd}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        // Pro Speed Ramp Curves
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Speed Ramp Presets", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpeedRampPreset.entries.forEach { ramp ->
                    val locked = ramp.isPro && !isPro
                    val selected = kotlin.math.abs(state.playbackSpeed - ramp.speed) < 0.04f
                    Surface(
                        onClick = { onSpeedChange(ramp.speed, ramp.isPro) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) GradeAmberContainer else StudioElevated,
                        modifier = Modifier.border(
                            1.dp,
                            if (selected) GradeAmber else StudioOutline,
                            RoundedCornerShape(10.dp),
                        ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                ramp.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) OnGradeAmberContainer else MaterialTheme.colorScheme.onSurface,
                            )
                            if (locked) {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.Lock, contentDescription = "Pro", tint = GradeAmber, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }
        }

        // Fade In / Fade Out Cinema Transitions
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Transitions (Fade to Black)", style = MaterialTheme.typography.titleSmall)
            val fadeOptions = listOf(0L to "Off", 500L to "0.5s", 1000L to "1.0s", 1500L to "1.5s")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Fade In", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        fadeOptions.forEach { (ms, label) ->
                            val selected = state.fadeInMs == ms
                            Surface(
                                onClick = { onFadesChange(ms, state.fadeOutMs) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) CinemaCyanContainer else StudioElevated,
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Fade Out", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        fadeOptions.forEach { (ms, label) ->
                            val selected = state.fadeOutMs == ms
                            Surface(
                                onClick = { onFadesChange(state.fadeInMs, ms) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) CinemaCyanContainer else StudioElevated,
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI-Proposed Segment Breakdown
        if (state.segments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AI Cut Segments", style = MaterialTheme.typography.titleSmall)
                state.segments.forEach { seg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                            .clickable { onSeekTo(seg.startMs) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(seg.label, style = MaterialTheme.typography.titleSmall)
                                StudioBadge(text = "${formatTimecode(seg.startMs)}–${formatTimecode(seg.endMs)}")
                            }
                            if (seg.reason.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    seg.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = seg.enabled,
                            onCheckedChange = { onToggleSegment(seg.id) },
                        )
                    }
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun ColorGradingPanel(
    grade: ColorGradeState,
    previewFrame: Bitmap?,
    customLuts: List<CustomLutPreset>,
    selectedAutoMode: AutoGradeMode,
    lastAutoGradeSummary: String?,
    activeStudioGradeId: String?,
    gradeIntensity: Float,
    isPro: Boolean,
    onSelectAutoMode: (AutoGradeMode) -> Unit,
    onRunAutoGrade: (AutoGradeMode) -> Unit,
    onApplyStudioGrade: (StudioGradeProfile) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onUpdate: (ColorGradeState, Boolean) -> Unit,
    onSaveCustomLut: (String) -> Unit,
    onApplyCustomLut: (CustomLutPreset) -> Unit,
    onDeleteCustomLut: (String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSaveLutDialog by remember { mutableStateOf(false) }
    var lutNameInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Real-Time DaVinci-style RGB Histogram & Luma Scope!
        ColorScopesCard(frame = previewFrame, grade = grade)

        // One-Click Self Colour Grading + Hollywood / Studio Movie Looks
        StudioAutoGradeSection(
            previewFrame = previewFrame,
            selectedAutoMode = selectedAutoMode,
            lastAutoGradeSummary = lastAutoGradeSummary,
            activeStudioGradeId = activeStudioGradeId,
            gradeIntensity = gradeIntensity,
            isPro = isPro,
            onSelectAutoMode = onSelectAutoMode,
            onRunAutoGrade = onRunAutoGrade,
            onApplyStudioGrade = onApplyStudioGrade,
            onIntensityChange = onIntensityChange,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("16 Cinema LUTs & Grade", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Live GPU shader — matched on 4K MP4 export",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row {
                IconButton(onClick = { showSaveLutDialog = true }) {
                    Icon(
                        Icons.Rounded.Save,
                        contentDescription = "Save current grade as custom LUT",
                        tint = if (isPro) CinemaCyan else GradeAmber,
                        modifier = Modifier.size(19.dp),
                    )
                }
                if (!grade.isDefault) {
                    TextButton(onClick = onReset, modifier = Modifier.testTag("reset_color_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }
        }

        // Custom Saved User LUTs Strip
        if (customLuts.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(customLuts, key = { it.id }) { custom ->
                    Surface(
                        onClick = { onApplyCustomLut(custom) },
                        shape = RoundedCornerShape(10.dp),
                        color = StudioElevated,
                        modifier = Modifier.border(1.dp, CinemaCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                        ) {
                            Text(
                                text = custom.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaCyan,
                            )
                            IconButton(onClick = { onDeleteCustomLut(custom.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete custom LUT", tint = CutRed, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // 16 Cinema LUT Preset Strip with live thumbnail color matrix preview
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LutPreset.entries) { preset ->
                val selected = grade.lutPreset == preset
                val locked = preset.isPro && !isPro
                val colorFilter = remember(preset) {
                    ColorFilter.colorMatrix(
                        ColorMatrix(
                            Media3EffectFactory.buildAndroidColorMatrix(
                                ColorGradeState(lutPreset = preset)
                            )
                        )
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(76.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) StudioHighest else StudioElevated)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = when {
                                selected -> CinemaCyan
                                preset.isPro -> GradeAmber.copy(alpha = 0.45f)
                                else -> StudioOutline
                            },
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onUpdate(grade.copy(lutPreset = preset), true) }
                        .padding(5.dp)
                        .testTag("lut_preset_${preset.name}"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(preset.swatchA, preset.swatchB))),
                    ) {
                        if (previewFrame != null) {
                            Image(
                                bitmap = previewFrame.asImageBitmap(),
                                contentDescription = preset.displayName,
                                contentScale = ContentScale.Crop,
                                colorFilter = colorFilter,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        if (locked) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioVoid.copy(alpha = 0.85f))
                                    .padding(2.dp),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Pro LUT", tint = GradeAmber, modifier = Modifier.size(10.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = preset.code,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            selected -> CinemaCyan
                            preset.isPro -> GradeAmber
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Precision Sliders
        GradedSliderRow(
            label = "Exposure",
            value = grade.exposure,
            defaultValue = 0f,
            range = -1f..1f,
            formattedValue = String.format(Locale.US, "%+.2f EV", grade.exposure),
            onValueChange = { onUpdate(grade.copy(exposure = it), false) },
        )
        GradedSliderRow(
            label = "Brightness",
            value = grade.brightness,
            defaultValue = 0f,
            range = -1f..1f,
            formattedValue = String.format(Locale.US, "%+.0f", grade.brightness * 100),
            onValueChange = { onUpdate(grade.copy(brightness = it), false) },
        )
        GradedSliderRow(
            label = "Contrast",
            value = grade.contrast,
            defaultValue = 0f,
            range = -1f..1f,
            formattedValue = String.format(Locale.US, "%+.0f", grade.contrast * 100),
            onValueChange = { onUpdate(grade.copy(contrast = it), false) },
        )
        GradedSliderRow(
            label = "Saturation",
            value = grade.saturation,
            defaultValue = 0f,
            range = -1f..1f,
            formattedValue = String.format(Locale.US, "%+.0f", grade.saturation * 100),
            onValueChange = { onUpdate(grade.copy(saturation = it), false) },
        )
        GradedSliderRow(
            label = "Temperature",
            value = grade.temperature,
            defaultValue = 0f,
            range = -1f..1f,
            formattedValue = String.format(Locale.US, "%+.0f", grade.temperature * 100),
            accentColor = GradeAmber,
            onValueChange = { onUpdate(grade.copy(temperature = it), false) },
        )
        GradedSliderRow(
            label = "Tint",
            value = grade.tint,
            defaultValue = 0f,
            range = -1f..1f,
            formattedValue = String.format(Locale.US, "%+.0f", grade.tint * 100),
            accentColor = MindViolet,
            onValueChange = { onUpdate(grade.copy(tint = it), false) },
        )
        GradedSliderRow(
            label = "Red Gain",
            value = grade.redGain,
            defaultValue = 1f,
            range = 0.5f..1.5f,
            formattedValue = String.format(Locale.US, "%.2f", grade.redGain),
            accentColor = Color(0xFFFF6B6B),
            onValueChange = { onUpdate(grade.copy(redGain = it), false) },
        )
        GradedSliderRow(
            label = "Green Gain",
            value = grade.greenGain,
            defaultValue = 1f,
            range = 0.5f..1.5f,
            formattedValue = String.format(Locale.US, "%.2f", grade.greenGain),
            accentColor = Color(0xFF4ADE80),
            onValueChange = { onUpdate(grade.copy(greenGain = it), false) },
        )
        GradedSliderRow(
            label = "Film Fade (Matte Blacks)",
            value = grade.fade,
            defaultValue = 0f,
            range = 0f..0.4f,
            formattedValue = String.format(Locale.US, "%.0f%%", (grade.fade / 0.4f) * 100),
            accentColor = GradeAmber,
            onValueChange = { onUpdate(grade.copy(fade = it), false) },
        )
        GradedSliderRow(
            label = "Cinema Vignette",
            value = grade.vignette,
            defaultValue = 0f,
            range = 0f..1f,
            formattedValue = String.format(Locale.US, "%.0f%%", grade.vignette * 100),
            accentColor = MindViolet,
            onValueChange = { onUpdate(grade.copy(vignette = it), false) },
        )
        GradedSliderRow(
            label = "Blue Gain",
            value = grade.blueGain,
            defaultValue = 1f,
            range = 0.5f..1.5f,
            formattedValue = String.format(Locale.US, "%.2f", grade.blueGain),
            accentColor = Color(0xFF60A5FA),
            onValueChange = { onUpdate(grade.copy(blueGain = it), false) },
        )
    }

    if (showSaveLutDialog) {
        AlertDialog(
            onDismissRequest = { showSaveLutDialog = false },
            title = { Text("Save Custom LUT") },
            text = {
                OutlinedTextField(
                    value = lutNameInput,
                    onValueChange = { lutNameInput = it },
                    label = { Text("Preset name") },
                    placeholder = { Text("e.g. Tokyo Dusk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveCustomLut(lutNameInput)
                        lutNameInput = ""
                        showSaveLutDialog = false
                    }
                ) { Text("Save LUT", color = CinemaCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveLutDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun TransformPanel(
    transform: TransformState,
    onUpdate: (TransformState) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Aspect Ratio & Framing", style = MaterialTheme.typography.titleSmall)
            if (!transform.isDefault) {
                TextButton(onClick = { onUpdate(TransformState()) }) {
                    Text("Reset")
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AspectRatioPreset.entries.forEach { preset ->
                val selected = transform.aspectRatio == preset
                Surface(
                    onClick = { onUpdate(transform.copy(aspectRatio = preset)) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) CinemaCyanContainer else StudioElevated,
                    modifier = Modifier.border(
                        1.dp,
                        if (selected) CinemaCyan else StudioOutline,
                        RoundedCornerShape(10.dp),
                    ),
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    onUpdate(transform.copy(rotationDegrees = (transform.rotationDegrees + 90) % 360))
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("rotate_90_button"),
            ) {
                Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rotate ${transform.rotationDegrees}°")
            }
            OutlinedButton(
                onClick = {
                    onUpdate(transform.copy(flipHorizontal = !transform.flipHorizontal))
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("flip_h_button"),
            ) {
                Icon(
                    Icons.Rounded.Flip,
                    contentDescription = null,
                    tint = if (transform.flipHorizontal) CinemaCyan else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (transform.flipHorizontal) "Flipped" else "Mirror")
            }
        }

        GradedSliderRow(
            label = "Zoom / Push-In Crop",
            value = transform.zoomScale,
            defaultValue = 1f,
            range = 1f..2.5f,
            formattedValue = String.format(Locale.US, "%.2fx", transform.zoomScale),
            onValueChange = { onUpdate(transform.copy(zoomScale = it)) },
        )
    }
}

@Composable
fun TextOverlaysPanel(
    project: VideoProject,
    currentPositionMs: Long,
    aiState: AiTaskState,
    onAddOrUpdate: (TextOverlayItem) -> Unit,
    onDelete: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
    onGenerateAiCaptions: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val durationMs = project.metadata.durationMs.coerceAtLeast(1000L)
    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TextOverlayItem?>(null) }
    var captionDirective by remember { mutableStateOf("Punchy viral hook title and short storytelling captions") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = captionDirective,
                onValueChange = { captionDirective = it },
                label = { Text("AI Caption Style") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { onGenerateAiCaptions(captionDirective) },
                enabled = aiState !is AiTaskState.Thinking,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MindViolet,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("ai_generate_captions_button"),
            ) {
                if (aiState is AiTaskState.Thinking) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(4.dp))
                Text("AI")
            }
        }

        OutlinedButton(
            onClick = {
                editingItem = TextOverlayItem(
                    text = "",
                    startMs = currentPositionMs,
                    endMs = (currentPositionMs + 3000L).coerceAtMost(durationMs),
                )
                showEditor = true
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_text_overlay_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Title / Caption at ${formatTimecode(currentPositionMs, true)}")
        }

        if (project.editState.overlays.isEmpty()) {
            Text(
                text = "No overlays yet. Add a title manually or let AI write frame-accurate titles & hooks above. Overlays burn straight into your exported MP4.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            project.editState.overlays.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioElevated)
                        .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                        .clickable {
                            onSeekTo(item.startMs)
                            editingItem = item
                            showEditor = true
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioBadge(text = "${formatTimecode(item.startMs, true)}–${formatTimecode(item.endMs, true)}")
                            StudioBadge(text = item.position.label.uppercase())
                            StudioBadge(text = item.style.label.uppercase())
                        }
                    }
                    IconButton(onClick = { onDelete(item.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete overlay", tint = CutRed)
                    }
                }
            }
        }
    }

    if (showEditor && editingItem != null) {
        OverlayEditDialog(
            initial = editingItem!!,
            durationMs = durationMs,
            onDismiss = { showEditor = false },
            onSave = {
                onAddOrUpdate(it)
                showEditor = false
            },
        )
    }
}

@Composable
internal fun OverlayEditDialog(
    initial: TextOverlayItem,
    durationMs: Long,
    onDismiss: () -> Unit,
    onSave: (TextOverlayItem) -> Unit,
) {
    var text by remember { mutableStateOf(initial.text) }
    var position by remember { mutableStateOf(initial.position) }
    var style by remember { mutableStateOf(initial.style) }
    var colorHex by remember { mutableStateOf(initial.colorHex) }
    var range by remember { mutableStateOf(initial.startMs.toFloat()..initial.endMs.coerceAtLeast(initial.startMs + 300L).coerceAtMost(durationMs).toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Title / Caption") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Text") },
                    placeholder = { Text("e.g. MIDNIGHT IN TOKYO") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Style", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OverlayStyle.entries.forEach { st ->
                        Surface(
                            onClick = { style = st },
                            shape = RoundedCornerShape(8.dp),
                            color = if (style == st) CinemaCyanContainer else StudioElevated,
                        ) {
                            Text(
                                st.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (style == st) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                Text("Position", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OverlayPosition.entries.forEach { pos ->
                        Surface(
                            onClick = { position = pos },
                            shape = RoundedCornerShape(8.dp),
                            color = if (position == pos) CinemaCyanContainer else StudioElevated,
                        ) {
                            Text(
                                pos.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (position == pos) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                Text("Color", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OverlayColorSwatches.forEach { hex ->
                        val parsed = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(parsed)
                                .border(
                                    width = if (colorHex.equals(hex, ignoreCase = true)) 3.dp else 1.dp,
                                    color = if (colorHex.equals(hex, ignoreCase = true)) CinemaCyan else StudioOutline,
                                    shape = CircleShape,
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
                Text(
                    "Timing: ${formatTimecode(range.start.toLong(), true)} → ${formatTimecode(range.endInclusive.toLong(), true)}",
                    style = MaterialTheme.typography.labelSmall,
                )
                RangeSlider(
                    value = range,
                    onValueChange = { range = it },
                    valueRange = 0f..durationMs.toFloat(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (text.isNotBlank()) {
                        onSave(
                            initial.copy(
                                text = text.trim(),
                                startMs = range.start.toLong(),
                                endMs = range.endInclusive.toLong(),
                                position = position,
                                style = style,
                                colorHex = colorHex,
                            )
                        )
                    }
                }
            ) { Text("Save", color = CinemaCyan) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun AudioPanel(
    project: VideoProject,
    onUpdate: (AudioState) -> Unit,
    onAskAudioAdvice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val audio = project.editState.audio
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StudioElevated)
                .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (audio.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (audio.muted) CutRed else CinemaCyan,
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Original Audio Track", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (audio.muted) "Audio stripped on export" else "Active mix gain",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(
                checked = !audio.muted,
                onCheckedChange = { onUpdate(audio.copy(muted = !it)) },
            )
        }

        GradedSliderRow(
            label = "Master Volume",
            value = if (audio.muted) 0f else audio.volume,
            defaultValue = 1f,
            range = 0f..1.5f,
            formattedValue = "${((if (audio.muted) 0f else audio.volume) * 100).toInt()}%",
            onValueChange = { onUpdate(audio.copy(volume = it, muted = it <= 0.01f)) },
        )

        val strategy = project.analysis?.audioStrategy.orEmpty()
        if (strategy.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("AI SOUND STRATEGY", style = MaterialTheme.typography.labelSmall, color = CinemaCyan)
                Text(strategy, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Button(
            onClick = onAskAudioAdvice,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CinemaCyan,
                contentColor = OnCinemaCyan,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ask AI for Audio Mix & Music Plan")
        }
    }
}
