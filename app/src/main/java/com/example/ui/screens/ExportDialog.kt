package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.util.UnstableApi
import com.example.data.model.ExportCodec
import com.example.data.model.ExportOptions
import com.example.data.model.ExportQuality
import com.example.data.model.ExportRecord
import com.example.data.model.ExportResolution
import com.example.data.model.PlatformExportPreset
import com.example.data.model.ProEntitlementState
import com.example.data.model.VideoProject
import com.example.media.Media3EffectFactory
import com.example.ui.ExportUiState
import com.example.ui.components.StudioBadge
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCyanContainer
import com.example.ui.theme.CutRed
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeAmberContainer
import com.example.ui.theme.OnCinemaCyan
import com.example.ui.theme.OnCinemaCyanContainer
import com.example.ui.theme.OnGradeAmberContainer
import com.example.ui.theme.RenderGreen
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioPanel

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun ExportDialog(
    project: VideoProject,
    entitlements: ProEntitlementState,
    exportState: ExportUiState,
    onDismiss: () -> Unit,
    onStartExport: (ExportOptions) -> Unit,
    onStartBatchExport: (List<PlatformExportPreset>, Boolean) -> Unit,
    onCancelExport: () -> Unit,
    onSaveToGallery: (ExportRecord) -> Unit,
    onShareExport: (ExportRecord) -> Unit,
    onRequirePro: (String) -> Unit,
) {
    var multiPlatformMode by remember { mutableStateOf(false) }
    var selectedPlatforms by remember {
        mutableStateOf(
            setOf(PlatformExportPreset.YOUTUBE_HD, PlatformExportPreset.INSTAGRAM_REELS)
        )
    }
    var selectedRes by remember(entitlements.isPro) {
        mutableStateOf(if (entitlements.isPro) ExportResolution.UHD_4K else ExportResolution.P1080)
    }
    var selectedCodec by remember { mutableStateOf(ExportCodec.H264) }
    var selectedQuality by remember(entitlements.isPro) {
        mutableStateOf(if (entitlements.isPro) ExportQuality.CINEMA else ExportQuality.HIGH)
    }
    var includeWatermark by remember(entitlements.isPro, entitlements.watermarkEnabled) {
        mutableStateOf(!entitlements.isPro || entitlements.watermarkEnabled)
    }

    val (outW, outH) = remember(project.metadata, project.editState.transform, selectedRes) {
        Media3EffectFactory.computeExportDimensions(
            project.metadata,
            project.editState.transform,
            selectedRes.targetHeight,
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .clip(RoundedCornerShape(22.dp))
                .background(StudioPanel)
                .border(1.dp, StudioOutline, RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Export Master MP4", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${outW}×${outH} • ${selectedCodec.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedRes == ExportResolution.UHD_4K) GradeAmber else CinemaCyan,
                    )
                }
                if (exportState !is ExportUiState.Exporting) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close export dialog")
                    }
                }
            }

            when (exportState) {
                ExportUiState.Idle -> {
                    // Single Master vs Multi-Platform Batch Mode Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (!multiPlatformMode) CinemaCyanContainer else StudioElevated)
                                .border(1.dp, if (!multiPlatformMode) CinemaCyan else StudioOutline, RoundedCornerShape(10.dp))
                                .clickable { multiPlatformMode = false }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "Single Master",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!multiPlatformMode) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (multiPlatformMode) GradeAmberContainer else StudioElevated)
                                .border(1.dp, if (multiPlatformMode) GradeAmber else StudioOutline, RoundedCornerShape(10.dp))
                                .clickable { multiPlatformMode = true }
                                .padding(vertical = 10.dp)
                                .testTag("export_multi_platform_tab"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "Multi-Platform (${selectedPlatforms.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (multiPlatformMode) OnGradeAmberContainer else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (multiPlatformMode) {
                        Text("Select platforms to render in batch", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PlatformExportPreset.entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { preset ->
                                        val locked = preset.isPro && !entitlements.isPro
                                        val checked = preset in selectedPlatforms
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(if (checked) CinemaCyanContainer.copy(alpha = 0.7f) else StudioElevated)
                                                .border(
                                                    if (checked) 1.5.dp else 1.dp,
                                                    when {
                                                        checked -> CinemaCyan
                                                        preset.isPro -> GradeAmber.copy(alpha = 0.5f)
                                                        else -> StudioOutline
                                                    },
                                                    RoundedCornerShape(11.dp),
                                                )
                                                .clickable {
                                                    if (locked) onRequirePro("Unlock ${preset.label} 4K platform export with Cutmind Pro.")
                                                    else {
                                                        selectedPlatforms = if (checked) selectedPlatforms - preset else selectedPlatforms + preset
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    preset.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (checked) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                                                )
                                                if (locked) {
                                                    Icon(Icons.Rounded.Lock, contentDescription = "Pro", tint = GradeAmber, modifier = Modifier.size(13.dp))
                                                } else if (checked) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = CinemaCyan, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            Text(
                                                preset.aspectLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (checked) OnCinemaCyanContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onStartBatchExport(selectedPlatforms.toList(), includeWatermark)
                            },
                            enabled = selectedPlatforms.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GradeAmber, contentColor = OnCinemaCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("confirm_batch_export_button"),
                        ) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Render ${selectedPlatforms.size} Platform Exports",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    } else {
                    // Resolution Picker (includes real 4K UHD 2160p & 2K QHD 1440p!)
                    Text("Resolution", style = MaterialTheme.typography.titleSmall)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportResolution.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { res ->
                                    val locked = res.isPro && !entitlements.isPro
                                    val selected = selectedRes == res
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    selected && res.isPro -> GradeAmberContainer
                                                    selected -> CinemaCyanContainer
                                                    else -> StudioElevated
                                                }
                                            )
                                            .border(
                                                if (selected) 1.5.dp else 1.dp,
                                                when {
                                                    selected && res.isPro -> GradeAmber
                                                    selected -> CinemaCyan
                                                    else -> StudioOutline
                                                },
                                                RoundedCornerShape(12.dp),
                                            )
                                            .clickable {
                                                if (locked) onRequirePro("Upgrade to Cutmind Pro to render ${res.label} (${res.shortBadge}) masters.")
                                                else selectedRes = res
                                            }
                                            .padding(vertical = 11.dp, horizontal = 10.dp)
                                            .testTag("export_res_${res.name}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = res.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = when {
                                                    selected && res.isPro -> OnGradeAmberContainer
                                                    selected -> OnCinemaCyanContainer
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            if (locked) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Lock,
                                                        contentDescription = "Pro feature",
                                                        tint = GradeAmber,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Spacer(Modifier.width(2.dp))
                                                    Text(
                                                        "PRO",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = GradeAmber,
                                                    )
                                                }
                                            } else if (res.isPro) {
                                                StudioBadge(
                                                    text = "PRO",
                                                    containerColor = GradeAmberContainer,
                                                    contentColor = GradeAmber,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Codec Picker (H.264 vs HEVC H.265)
                    Text("Video Codec", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExportCodec.entries.forEach { codec ->
                            val locked = codec.isPro && !entitlements.isPro
                            val selected = selectedCodec == codec
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) CinemaCyanContainer else StudioElevated)
                                    .border(
                                        1.dp,
                                        if (selected) CinemaCyan else StudioOutline,
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        if (locked) onRequirePro("HEVC / H.265 cinema encoding requires Cutmind Pro.")
                                        else selectedCodec = codec
                                    }
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    codec.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                if (locked) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Rounded.Lock, contentDescription = "Pro", tint = GradeAmber, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }

                    // Quality / Bitrate Profile
                    Text("Bitrate Profile", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExportQuality.entries.forEach { quality ->
                            val locked = quality.isPro && !entitlements.isPro
                            val selected = selectedQuality == quality
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) CinemaCyanContainer else StudioElevated)
                                    .border(
                                        1.dp,
                                        if (selected) CinemaCyan else StudioOutline,
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        if (locked) onRequirePro("Cinema Max bitrate encoding is a Cutmind Pro feature.")
                                        else selectedQuality = quality
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (locked) "${quality.label} ★" else quality.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Watermark Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Remove Watermark", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (entitlements.isPro) "Pro active — clean master exports" else "Pro feature — Free adds subtle badge",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = !includeWatermark,
                            onCheckedChange = { removeWatermark ->
                                if (removeWatermark && !entitlements.isPro) {
                                    onRequirePro("Upgrade to Cutmind Pro to remove the export watermark.")
                                } else {
                                    includeWatermark = !removeWatermark
                                }
                            },
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioBadge(text = project.editState.colorGrade.lutPreset.code)
                        StudioBadge(text = "${project.editState.playbackSpeed}x")
                        StudioBadge(text = "${project.editState.overlays.size} TEXT")
                        if (project.editState.fadeInMs > 0L || project.editState.fadeOutMs > 0L) {
                            StudioBadge(text = "FADES")
                        }
                    }

                    Button(
                        onClick = {
                            onStartExport(
                                ExportOptions(
                                    resolution = selectedRes,
                                    codec = selectedCodec,
                                    quality = selectedQuality,
                                    includeWatermark = includeWatermark,
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedRes == ExportResolution.UHD_4K) GradeAmber else CinemaCyan,
                            contentColor = OnCinemaCyan,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_export_button"),
                    ) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (selectedRes == ExportResolution.UHD_4K) "Render 4K UHD Master" else "Render ${selectedRes.label} MP4",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    }
                }

                is ExportUiState.BatchRunning -> {
                    val st = exportState.status
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { st.currentPercent / 100f },
                                color = GradeAmber,
                                trackColor = StudioOutline,
                                strokeWidth = 6.dp,
                                modifier = Modifier.size(96.dp),
                            )
                            Text(
                                text = "${st.currentPercent}%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = GradeAmber,
                            )
                        }
                        Text(
                            text = "Rendering ${st.currentLabel} (${st.completedCount + 1}/${st.totalCount})…",
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center,
                        )
                        OutlinedButton(
                            onClick = onCancelExport,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Cancel Batch", color = CutRed)
                        }
                    }
                }

                is ExportUiState.BatchDone -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Batch complete", tint = RenderGreen, modifier = Modifier.size(48.dp))
                        Text("${exportState.records.size} Platform Masters Ready!", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                        exportState.records.forEach { rec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioElevated)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    Text("${rec.width}×${rec.height} • ${rec.codecLabel} • ${formatFileSize(rec.fileSizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onSaveToGallery(rec) }) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Save to gallery", tint = CinemaCyan)
                                }
                            }
                        }
                        Button(onClick = onDismiss, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("Done")
                        }
                    }
                }

                is ExportUiState.Exporting -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { exportState.percent / 100f },
                                color = if (selectedRes == ExportResolution.UHD_4K) GradeAmber else CinemaCyan,
                                trackColor = StudioOutline,
                                strokeWidth = 6.dp,
                                modifier = Modifier.size(96.dp),
                            )
                            Text(
                                text = "${exportState.percent}%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (selectedRes == ExportResolution.UHD_4K) GradeAmber else CinemaCyan,
                            )
                        }
                        Text(
                            text = "Encoding ${selectedRes.label} (${selectedCodec.label}) on device GPU…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        OutlinedButton(
                            onClick = onCancelExport,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Cancel Export", color = CutRed)
                        }
                    }
                }

                is ExportUiState.Done -> {
                    val rec = exportState.record
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Export complete",
                            tint = RenderGreen,
                            modifier = Modifier.size(48.dp),
                        )
                        Text("Master Rendered!", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${rec.width}×${rec.height} • ${rec.codecLabel} • ${formatTimecode(rec.durationMs)} • ${formatFileSize(rec.fileSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onSaveToGallery(rec) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CinemaCyan,
                                    contentColor = OnCinemaCyan,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Gallery")
                            }
                            OutlinedButton(
                                onClick = { onShareExport(rec) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share")
                            }
                        }
                    }
                }

                is ExportUiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Export error",
                            tint = CutRed,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = exportState.message,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = {
                                onStartExport(
                                    ExportOptions(
                                        resolution = selectedRes,
                                        codec = selectedCodec,
                                        quality = selectedQuality,
                                        includeWatermark = includeWatermark,
                                    )
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Retry Export")
                        }
                    }
                }
            }
        }
    }
}
