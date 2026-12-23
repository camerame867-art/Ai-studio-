package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiEditVersion
import com.example.data.model.AudioMixPreset
import com.example.data.model.EditorTool
import com.example.data.model.PipelineStage
import com.example.data.model.VideoProject
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCyanContainer
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeAmberContainer
import com.example.ui.theme.MindViolet
import com.example.ui.theme.MindVioletContainer
import com.example.ui.theme.OnCinemaCyan
import com.example.ui.theme.OnCinemaCyanContainer
import com.example.ui.theme.OnGradeAmberContainer
import com.example.ui.theme.OnMindVioletContainer
import com.example.ui.theme.RenderGreen
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioVoid

private data class DirectorBlueprint(
    val title: String,
    val badge: String,
    val prompt: String,
)

private val SmartDirectorBlueprints = listOf(
    DirectorBlueprint(
        title = "Theatrical Trailer",
        badge = "IMAX",
        prompt = "SMART CINEMATIC DIRECTOR: Build a theatrical trailer cut — select the strongest hero scenes in segments, trim dead intro air, apply dramatic contrast + Kodak 2383 or Teal & Orange grade with vignette, slow key pacing to 0.85x, add fade-in/out, opening cinema title, and full director critique + audio strategy.",
    ),
    DirectorBlueprint(
        title = "Viral Documentary",
        badge = "REELS",
        prompt = "SMART CINEMATIC DIRECTOR: Edit this into a gripping 9:16 documentary reel — identify hook scenes, cut boring gaps, boost clarity and contrast, add a bold opening hook title, set crisp 1.1x pacing, and provide audio cue strategy.",
    ),
    DirectorBlueprint(
        title = "Luxury Commercial",
        badge = "AD 4K",
        prompt = "SMART CINEMATIC DIRECTOR: Master this like a flagship luxury brand commercial — clean balanced color grade, subtle matte fade and gentle vignette, smooth 0.9x motion elegance, refined 16:9 framing, minimal mono title card, and full studio audit.",
    ),
    DirectorBlueprint(
        title = "Music Video Cut",
        badge = "BEAT",
        prompt = "SMART CINEMATIC DIRECTOR: Edit this as a stylized music video — pick kinetic highlight segments, apply vibrant stylized cinema contrast, brisk 1.15x energy, subtle neon/film glow grade, fade transitions, and punchy lower-third typography.",
    ),
)

@Composable
fun DirectorPipelineAndVersionsSection(
    project: VideoProject,
    aiVersions: List<AiEditVersion>,
    isThinking: Boolean,
    onJumpToTool: (EditorTool) -> Unit,
    onOpenExport: () -> Unit,
    onRunBlueprint: (String) -> Unit,
    onGenerateVersions: () -> Unit,
    onApplyVersion: (AiEditVersion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dur = project.metadata.durationMs.coerceAtLeast(1000L)
    val state = project.editState
    val doneMap = mapOf(
        PipelineStage.ANALYSIS to (project.analysis != null),
        PipelineStage.SCENES to state.segments.isNotEmpty(),
        PipelineStage.AUTO_EDIT to (state.trimStartMs > 100L || (state.trimEndMs in 1L until (dur - 100L)) || state.playbackSpeed != 1f || state.overlays.isNotEmpty()),
        PipelineStage.COLOR to !state.colorGrade.isDefault,
        PipelineStage.SOUND to (state.soundCues.isNotEmpty() || state.audio.mixPreset != AudioMixPreset.NATURAL || state.audio.volume != 1f),
        PipelineStage.RENDER to false,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 6-Stage End-to-End Studio Pipeline Tracker
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StudioElevated)
                .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(16.dp))
                    Text(
                        text = "6-Stage Cinema Pipeline",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                val completed = doneMap.values.count { it }
                StudioBadge(
                    text = "$completed/6 READY",
                    containerColor = if (completed >= 4) CinemaCyanContainer else StudioVoid,
                    contentColor = if (completed >= 4) CinemaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PipelineStage.entries.forEachIndexed { idx, stage ->
                    val completed = doneMap[stage] == true
                    Surface(
                        onClick = {
                            when (stage) {
                                PipelineStage.ANALYSIS -> onJumpToTool(EditorTool.ANALYZE)
                                PipelineStage.SCENES -> onJumpToTool(EditorTool.TIMELINE)
                                PipelineStage.AUTO_EDIT -> onJumpToTool(EditorTool.TIMELINE)
                                PipelineStage.COLOR -> onJumpToTool(EditorTool.COLOR)
                                PipelineStage.SOUND -> onJumpToTool(EditorTool.AUDIO)
                                PipelineStage.RENDER -> onOpenExport()
                            }
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = if (completed) CinemaCyanContainer.copy(alpha = 0.65f) else StudioVoid,
                        modifier = Modifier.border(
                            1.dp,
                            if (completed) CinemaCyan.copy(alpha = 0.6f) else StudioOutline,
                            RoundedCornerShape(9.dp),
                        ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (completed) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = RenderGreen, modifier = Modifier.size(13.dp))
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(StudioOutline),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${idx + 1}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                            Text(
                                text = stage.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (completed) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Smart Cinematic Director Blueprints
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Smart Cinematic Director",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SmartDirectorBlueprints) { bp ->
                    Column(
                        modifier = Modifier
                            .width(134.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(MindVioletContainer.copy(alpha = 0.5f), StudioElevated)
                                )
                            )
                            .border(1.dp, MindViolet.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable(enabled = !isThinking) { onRunBlueprint(bp.prompt) }
                            .padding(10.dp)
                            .testTag("director_blueprint_${bp.badge}"),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StudioBadge(
                            text = bp.badge,
                            containerColor = MindVioletContainer,
                            contentColor = OnMindVioletContainer,
                        )
                        Text(
                            text = bp.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Scenes + Grade + Titles",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // AI Multiple Versions Generator & Switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StudioElevated)
                .border(1.dp, GradeAmber.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.DynamicFeed, contentDescription = null, tint = GradeAmber, modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = "AI Multiple Versions",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Generate Cinema, Viral & Broadcast cuts in 1 pass",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onGenerateVersions,
                    enabled = !isThinking,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("generate_ai_versions_button"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GradeAmber, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (aiVersions.isEmpty()) "Generate" else "Refresh", style = MaterialTheme.typography.labelSmall, color = GradeAmber)
                }
            }

            if (aiVersions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(aiVersions, key = { it.id }) { ver ->
                        Column(
                            modifier = Modifier
                                .width(196.dp)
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
                                StudioBadge(
                                    text = ver.badge,
                                    containerColor = GradeAmberContainer,
                                    contentColor = OnGradeAmberContainer,
                                )
                                Text(
                                    text = "HOOK ${ver.hookScore}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = RenderGreen,
                                )
                            }
                            Text(
                                text = ver.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${ver.targetPlatform} • ${ver.editState.transform.aspectRatio.label} • ${ver.editState.colorGrade.lutPreset.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaCyan,
                                maxLines = 1,
                            )
                            if (ver.rationale.isNotBlank()) {
                                Text(
                                    text = ver.rationale,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Button(
                                onClick = { onApplyVersion(ver) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CinemaCyan,
                                    contentColor = OnCinemaCyan,
                                ),
                                contentPadding = PaddingValues(vertical = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp),
                            ) {
                                Text("Apply Cut", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}
