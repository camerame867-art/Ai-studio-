package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioMixPreset
import com.example.data.model.AudioState
import com.example.data.model.OverlayStyle
import com.example.data.model.SoundCueType
import com.example.data.model.SubtitleDensity
import com.example.data.model.SubtitleLanguage
import com.example.data.model.TextOverlayItem
import com.example.data.model.VideoProject
import com.example.ui.AiTaskState
import com.example.ui.components.GradedSliderRow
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
import com.example.ui.theme.RenderGreen
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioVoid

@Composable
fun SoundDesignerPanel(
    project: VideoProject,
    soundStrategyNote: String?,
    aiState: AiTaskState,
    onUpdateAudio: (AudioState) -> Unit,
    onApplyMixPreset: (AudioMixPreset) -> Unit,
    onRunAiSoundDesigner: (String) -> Unit,
    onPreviewCue: (SoundCueType) -> Unit,
    onSeekTo: (Long) -> Unit,
    onDeleteCue: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val audio = project.editState.audio
    var moodInput by remember { mutableStateOf("Cinematic pulse with subtle impacts & clean dialogue") }
    val isThinking = aiState is AiTaskState.Thinking

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // AI Sound Designer Prompt Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StudioElevated)
                .border(1.dp, CinemaCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(18.dp))
                Text("AI Sound Designer", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = moodInput,
                    onValueChange = { moodInput = it },
                    label = { Text("Sound mood & vibe") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onRunAiSoundDesigner(moodInput) },
                    enabled = !isThinking,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = OnCinemaCyan),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("ai_sound_design_button"),
                ) {
                    if (isThinking) {
                        CircularProgressIndicator(color = OnCinemaCyan, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Design")
                }
            }
        }

        // Studio Audio Mix Presets (real exported gain scaling via GainAudioProcessor!)
        Text("Studio Mix Profiles (Matched on Export)", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AudioMixPreset.entries.forEach { preset ->
                val selected = audio.mixPreset == preset
                Surface(
                    onClick = { onApplyMixPreset(preset) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) CinemaCyanContainer else StudioElevated,
                    modifier = Modifier.border(1.dp, if (selected) CinemaCyan else StudioOutline, RoundedCornerShape(10.dp)),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Text(
                            preset.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "${(preset.recommendedGain * 100).toInt()}% • ${preset.badge}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) OnCinemaCyanContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Mute Switch & Real Gain Slider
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (audio.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (audio.muted) CutRed else CinemaCyan,
                )
                Spacer(Modifier.width(8.dp))
                Text(if (audio.muted) "Audio Muted on Export" else "Original Audio Active", style = MaterialTheme.typography.titleSmall)
            }
            Switch(checked = !audio.muted, onCheckedChange = { onUpdateAudio(audio.copy(muted = !it)) })
        }

        GradedSliderRow(
            label = "Master Gain (Export Loudness)",
            value = if (audio.muted) 0f else audio.volume,
            defaultValue = 1f,
            range = 0f..1.5f,
            formattedValue = "${((if (audio.muted) 0f else audio.volume) * 100).toInt()}%",
            onValueChange = { onUpdateAudio(audio.copy(volume = it, muted = it <= 0.01f)) },
        )

        // Instant On-Device SFX Synthesizer Audition Strip
        Text("Preview Synthesized Cinema SFX", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SoundCueType.entries.forEach { type ->
                OutlinedButton(
                    onClick = { onPreviewCue(type) },
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(44.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = GradeAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(type.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        val strategy = soundStrategyNote?.takeIf { it.isNotBlank() } ?: project.analysis?.audioStrategy.orEmpty()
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
                Text("AI SOUND STRATEGY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = RenderGreen)
                Text(strategy, style = MaterialTheme.typography.bodySmall)
            }
        }

        // Timestamped Sound Cue Sheet
        if (project.editState.soundCues.isNotEmpty()) {
            Text("Timestamped Sound Cue Sheet", style = MaterialTheme.typography.titleSmall)
            project.editState.soundCues.sortedBy { it.timestampMs }.forEach { cue ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioElevated)
                        .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                        .clickable { onSeekTo(cue.timestampMs) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(GradeAmberContainer)
                            .clickable {
                                onSeekTo(cue.timestampMs)
                                onPreviewCue(cue.type)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Audition ${cue.title}", tint = GradeAmber, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioBadge(formatTimecode(cue.timestampMs, true), CinemaCyanContainer, OnCinemaCyanContainer)
                            StudioBadge(cue.type.label.uppercase(), GradeAmberContainer, OnGradeAmberContainer)
                            StudioBadge("${cue.levelDb} dB", StudioVoid, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(cue.title, style = MaterialTheme.typography.titleSmall)
                        if (cue.description.isNotBlank()) {
                            Text(cue.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onDeleteCue(cue.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete cue", tint = CutRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SmartSubtitlesPanel(
    project: VideoProject,
    currentPositionMs: Long,
    aiState: AiTaskState,
    onAddOrUpdate: (TextOverlayItem) -> Unit,
    onDelete: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
    onGenerateSmartSubtitles: (SubtitleLanguage, OverlayStyle, SubtitleDensity, String) -> Unit,
    onBuildSrtShareIntent: () -> Intent?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val durationMs = project.metadata.durationMs.coerceAtLeast(1000L)
    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TextOverlayItem?>(null) }
    var selectedLang by remember { mutableStateOf(SubtitleLanguage.ENGLISH) }
    var selectedStyle by remember { mutableStateOf(OverlayStyle.HOOK_BOLD) }
    var selectedDensity by remember { mutableStateOf(SubtitleDensity.STANDARD) }
    var directive by remember { mutableStateOf("Engaging viral hook & clear storytelling captions") }
    val isThinking = aiState is AiTaskState.Thinking

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Smart Multi-Language Subtitle Generator Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StudioElevated)
                .border(1.dp, MindViolet.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = MindViolet, modifier = Modifier.size(18.dp))
                Text("Smart Subtitle Generator", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SubtitleLanguage.entries.forEach { lang ->
                    val sel = selectedLang == lang
                    Surface(
                        onClick = { selectedLang = lang },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) CinemaCyanContainer else StudioVoid,
                        modifier = Modifier.border(1.dp, if (sel) CinemaCyan else StudioOutline, RoundedCornerShape(8.dp)),
                    ) {
                        Text(lang.label, style = MaterialTheme.typography.labelSmall, color = if (sel) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OverlayStyle.entries.forEach { st ->
                    val sel = selectedStyle == st
                    Surface(
                        onClick = { selectedStyle = st },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) GradeAmberContainer else StudioVoid,
                        modifier = Modifier.border(1.dp, if (sel) GradeAmber else StudioOutline, RoundedCornerShape(8.dp)),
                    ) {
                        Text(st.label, style = MaterialTheme.typography.labelSmall, color = if (sel) OnGradeAmberContainer else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp))
                    }
                }
                SubtitleDensity.entries.forEach { dn ->
                    val sel = selectedDensity == dn
                    Surface(
                        onClick = { selectedDensity = dn },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) CinemaCyanContainer.copy(alpha = 0.6f) else StudioVoid,
                    ) {
                        Text(dn.label, style = MaterialTheme.typography.labelSmall, color = if (sel) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp))
                    }
                }
            }

            OutlinedTextField(
                value = directive,
                onValueChange = { directive = it },
                label = { Text("Subtitle tone / context") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onGenerateSmartSubtitles(selectedLang, selectedStyle, selectedDensity, directive) },
                    enabled = !isThinking,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MindViolet, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("generate_smart_subtitles_button"),
                ) {
                    if (isThinking) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(5.dp))
                    Text("Generate ${selectedLang.label}")
                }
                if (project.editState.overlays.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            onBuildSrtShareIntent()?.let { intent ->
                                context.startActivity(Intent.createChooser(intent, "Share .SRT Subtitles"))
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(".SRT", style = MaterialTheme.typography.labelMedium, color = CinemaCyan)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                editingItem = TextOverlayItem(
                    text = "",
                    startMs = currentPositionMs,
                    endMs = (currentPositionMs + 3000L).coerceAtMost(durationMs),
                    style = selectedStyle,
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
                    Text(item.text, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioBadge("${formatTimecode(item.startMs, true)}–${formatTimecode(item.endMs, true)}")
                        StudioBadge(item.position.label.uppercase())
                        StudioBadge(item.style.label.uppercase())
                    }
                }
                IconButton(onClick = { onDelete(item.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete subtitle", tint = CutRed)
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
