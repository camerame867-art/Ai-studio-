package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiEditVersion
import com.example.data.model.EditorTool
import com.example.data.model.ProEntitlementState
import com.example.data.model.PromptChatMessage
import com.example.data.model.VideoProject
import com.example.ui.AiTaskState
import com.example.ui.components.DirectorPipelineAndVersionsSection
import com.example.ui.components.ScoreRing
import com.example.ui.components.StudioBadge
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCyanContainer
import com.example.ui.theme.CutRed
import com.example.ui.theme.CutRedContainer
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeAmberContainer
import com.example.ui.theme.MindViolet
import com.example.ui.theme.MindVioletContainer
import com.example.ui.theme.OnCinemaCyan
import com.example.ui.theme.OnCinemaCyanContainer
import com.example.ui.theme.OnGradeAmberContainer
import com.example.ui.theme.OnMindVioletContainer
import com.example.ui.theme.RenderGreen
import com.example.ui.theme.RenderGreenContainer
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioHighest
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioVoid

private val QuickEditorPrompts = listOf(
    "Kodak 2383 moody grade + 2.39:1",
    "Crop 9:16 Reels + bold hook title",
    "Noir B&W documentary look",
    "Brighten shadows & boost color",
    "Slow-mo 0.75x + warm golden hour",
    "Analyze pacing & trim dead intro",
)

@Composable
fun AiDirectorPanel(
    project: VideoProject,
    entitlements: ProEntitlementState,
    aiVersions: List<AiEditVersion>,
    draftPrompt: String,
    aiState: AiTaskState,
    onDraftChange: (String) -> Unit,
    onSubmitPrompt: (String) -> Unit,
    onRunAutoMaster: () -> Unit,
    onJumpToTool: (EditorTool) -> Unit,
    onOpenExport: () -> Unit,
    onGenerateVersions: () -> Unit,
    onApplyVersion: (AiEditVersion) -> Unit,
    onOpenPro: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isThinking = aiState is AiTaskState.Thinking
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // One-Tap Autonomous Master Bar + Quota Indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CinemaCyanContainer.copy(alpha = 0.45f))
                .border(1.dp, CinemaCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Auto-Master",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    StudioBadge(
                        text = if (entitlements.isPro) "UNLIMITED" else "${entitlements.remainingFreePrompts}/${entitlements.dailyFreePromptLimit} LEFT",
                        containerColor = if (entitlements.isPro) GradeAmberContainer else StudioVoid,
                        contentColor = if (entitlements.isPro) GradeAmber else CinemaCyan,
                        modifier = if (!entitlements.isPro) Modifier.clickable(onClick = onOpenPro) else Modifier,
                    )
                }
                Text(
                    text = "1-tap trim, film LUT, vignette, fades, titles & critique",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onRunAutoMaster,
                enabled = !isThinking,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaCyan,
                    contentColor = OnCinemaCyan,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("editor_auto_master_button"),
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Run", style = MaterialTheme.typography.labelLarge)
            }
        }

        // 6-Stage Cinema Pipeline + Smart Cinematic Director Blueprints + AI Multiple Versions
        DirectorPipelineAndVersionsSection(
            project = project,
            aiVersions = aiVersions,
            isThinking = isThinking,
            onJumpToTool = onJumpToTool,
            onOpenExport = onOpenExport,
            onRunBlueprint = onSubmitPrompt,
            onGenerateVersions = onGenerateVersions,
            onApplyVersion = onApplyVersion,
        )

        // Prompt Input Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draftPrompt,
                onValueChange = onDraftChange,
                placeholder = {
                    Text(
                        "Tell Cutmind how to edit, grade, trim, caption, or analyze…",
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                enabled = !isThinking,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaCyan,
                    unfocusedBorderColor = StudioOutline,
                    focusedContainerColor = StudioElevated,
                    unfocusedContainerColor = StudioElevated,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input"),
            )
            Button(
                onClick = { onSubmitPrompt(draftPrompt) },
                enabled = !isThinking && draftPrompt.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaCyan,
                    contentColor = OnCinemaCyan,
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("ai_prompt_send_button"),
            ) {
                if (isThinking) {
                    CircularProgressIndicator(
                        color = OnCinemaCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Run AI edit prompt",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Quick Pro Directives
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickEditorPrompts.forEach { suggestion ->
                Surface(
                    onClick = {
                        if (!isThinking) onSubmitPrompt(suggestion)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = StudioElevated,
                    modifier = Modifier
                        .border(1.dp, StudioOutline, RoundedCornerShape(10.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = CinemaCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Live Thinking Status
        AnimatedVisibility(visible = isThinking) {
            val label = (aiState as? AiTaskState.Thinking)?.label ?: "Thinking…"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MindVioletContainer)
                    .border(1.dp, MindViolet.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    color = MindViolet,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "AI Director Thinking",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnMindVioletContainer,
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnMindVioletContainer.copy(alpha = 0.8f),
                    )
                }
            }
        }

        // Real Error Surface (Never swallowed, never mocked!)
        if (aiState is AiTaskState.Error) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CutRedContainer)
                    .border(1.dp, CutRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "AI Error",
                    tint = CutRed,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = aiState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismissError) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss error",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Conversation & Reasoning Log
        if (project.chatHistory.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                    .padding(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = MindViolet,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Real Multimodal Editing Brain",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = "Cutmind extracts real keyframes from your video, reasons like a senior editor & colorist, and applies executable trims, film LUTs, color grades, crops, speed ramps, and burned-in captions directly to your timeline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            project.chatHistory.asReversed().forEach { message ->
                ChatTraceCard(message = message)
            }
        }
    }
}

@Composable
private fun ChatTraceCard(message: PromptChatMessage) {
    val isUser = message.role == "user"
    var showReasoning by remember(message.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isUser) StudioHighest else StudioElevated)
            .border(
                1.dp,
                if (isUser) CinemaCyan.copy(alpha = 0.25f) else StudioOutline,
                RoundedCornerShape(14.dp),
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StudioBadge(
                text = if (isUser) "PROMPT" else "AI DIRECTOR",
                containerColor = if (isUser) CinemaCyanContainer else MindVioletContainer,
                contentColor = if (isUser) OnCinemaCyanContainer else OnMindVioletContainer,
            )
            if (!isUser && message.appliedSummary.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = RenderGreen,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${message.appliedSummary.size} applied",
                        style = MaterialTheme.typography.labelSmall,
                        color = RenderGreen,
                    )
                }
            }
        }

        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (message.appliedSummary.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                message.appliedSummary.forEach { badge ->
                    StudioBadge(
                        text = badge,
                        containerColor = RenderGreenContainer,
                        contentColor = RenderGreen,
                    )
                }
            }
        }

        if (message.reasoning.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioVoid)
                    .clickable { showReasoning = !showReasoning }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MindViolet,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Director Thinking Trace",
                        style = MaterialTheme.typography.labelMedium,
                        color = MindViolet,
                    )
                }
                Icon(
                    imageVector = if (showReasoning) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showReasoning) "Collapse thinking" else "Expand thinking",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            AnimatedVisibility(visible = showReasoning) {
                Text(
                    text = message.reasoning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioVoid.copy(alpha = 0.7f))
                        .padding(10.dp),
                )
            }
        }
    }
}

@Composable
fun AnalysisPanel(
    project: VideoProject,
    aiState: AiTaskState,
    onRunAnalysis: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRunSuggestedPrompt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val report = project.analysis
    val isThinking = aiState is AiTaskState.Thinking

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Frame & Edit Intelligence",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Multimodal critique with clickable timestamps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onRunAnalysis,
                enabled = !isThinking,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MindViolet,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("run_analysis_button"),
            ) {
                if (isThinking) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(
                        imageVector = if (report == null) Icons.Rounded.Psychology else Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(if (report == null) "Analyze" else "Re-scan", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (aiState is AiTaskState.Error) {
            Text(
                text = aiState.message,
                style = MaterialTheme.typography.bodySmall,
                color = CutRed,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CutRedContainer)
                    .padding(10.dp),
            )
        }

        if (report == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioOutline, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MindViolet,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = "No analysis report yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Tap Analyze to inspect real video keyframes for pacing, lighting, framing, color balance, hook strength, and shot-by-shot notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            // 4 Precision Score Rings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ScoreRing("PACING", report.pacingScore, size = 56.dp)
                ScoreRing("LIGHTING", report.lightingScore, size = 56.dp)
                ScoreRing("FRAMING", report.framingScore, size = 56.dp)
                ScoreRing("HOOK", report.hookScore, size = 56.dp)
            }

            // Summary & Thinking
            InfoCard(title = "Executive Critique", body = report.summary, accent = CinemaCyan)
            if (report.directorThinking.isNotBlank()) {
                InfoCard(title = "Director Thinking", body = report.directorThinking, accent = MindViolet)
            }
            if (report.colorCritique.isNotBlank()) {
                InfoCard(title = "Color & Exposure", body = report.colorCritique, accent = GradeAmber)
            }
            if (report.audioStrategy.isNotBlank()) {
                InfoCard(title = "Audio Strategy", body = report.audioStrategy, accent = RenderGreen)
            }

            // Clickable Timestamp Markers
            if (report.markers.isNotEmpty()) {
                Text(
                    text = "Timestamped Director Notes",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.markers.forEach { marker ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioElevated)
                                .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                                .clickable { onSeekTo(marker.timestampMs) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CinemaCyanContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Jump to ${formatTimecode(marker.timestampMs)}",
                                    tint = CinemaCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioBadge(
                                        text = formatTimecode(marker.timestampMs, includeTenths = true),
                                        containerColor = CinemaCyanContainer,
                                        contentColor = OnCinemaCyanContainer,
                                    )
                                    StudioBadge(
                                        text = marker.category.uppercase(),
                                        containerColor = GradeAmberContainer,
                                        contentColor = OnGradeAmberContainer,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = marker.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // One-Tap Follow-Up Prompts
            if (report.suggestedPrompts.isNotEmpty()) {
                Text(
                    text = "Run Suggested Pro Edits",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.suggestedPrompts.forEach { suggested ->
                        OutlinedButton(
                            onClick = { onRunSuggestedPrompt(suggested) },
                            enabled = !isThinking,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = CinemaCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = suggested,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    body: String,
    accent: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioElevated)
            .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
