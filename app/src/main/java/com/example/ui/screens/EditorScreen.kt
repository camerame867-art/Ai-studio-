package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import android.content.Intent
import com.example.data.model.AiEditVersion
import com.example.data.model.AudioMixPreset
import com.example.data.model.AudioState
import com.example.data.model.AutoGradeMode
import com.example.data.model.ColorGradeState
import com.example.data.model.CustomLutPreset
import com.example.data.model.EditorTool
import com.example.data.model.ExportOptions
import com.example.data.model.ExportRecord
import com.example.data.model.GuideOverlayMode
import com.example.data.model.OverlayPosition
import com.example.data.model.OverlayStyle
import com.example.data.model.PlatformExportPreset
import com.example.data.model.ProEntitlementState
import com.example.data.model.SoundCueType
import com.example.data.model.StudioGradeProfile
import com.example.data.model.SubtitleDensity
import com.example.data.model.SubtitleLanguage
import com.example.data.model.TextOverlayItem
import com.example.data.model.ThumbnailConcept
import com.example.data.model.TransformState
import com.example.data.model.VideoProject
import com.example.media.Media3EffectFactory
import com.example.ui.AiTaskState
import com.example.ui.ExportUiState
import com.example.ui.components.StudioBadge
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCyanContainer
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeAmberContainer
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnCinemaCyan
import com.example.ui.theme.OnCinemaCyanContainer
import com.example.ui.theme.OnGradeAmberContainer
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.StudioVoid
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun EditorScreen(
    project: VideoProject,
    entitlements: ProEntitlementState,
    customLuts: List<CustomLutPreset>,
    selectedTool: EditorTool,
    guideMode: GuideOverlayMode,
    timelineFrames: List<Bitmap>,
    draftPrompt: String,
    aiState: AiTaskState,
    canUndo: Boolean,
    canRedo: Boolean,
    compareOriginal: Boolean,
    pendingSeekMs: Long?,
    showExportSheet: Boolean,
    exportState: ExportUiState,
    onClose: () -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onCycleGuideMode: () -> Unit,
    onDraftPromptChange: (String) -> Unit,
    onSubmitAiPrompt: (String) -> Unit,
    onRunAutoMaster: () -> Unit,
    onRunAutopilot: (String) -> Unit,
    onOpenThemes: () -> Unit,
    onOpenIntelligence: () -> Unit,
    onOpenPro: (String?) -> Unit,
    onDismissAiError: () -> Unit,
    onRunAnalysis: () -> Unit,
    onGenerateAiCaptions: (String) -> Unit,
    aiVersions: List<AiEditVersion>,
    onGenerateVersions: () -> Unit,
    onApplyVersion: (AiEditVersion) -> Unit,
    soundStrategyNote: String?,
    onApplyAudioMixPreset: (AudioMixPreset) -> Unit,
    onRunAiSoundDesigner: (String) -> Unit,
    onPreviewSoundCue: (SoundCueType) -> Unit,
    onDeleteSoundCue: (String) -> Unit,
    onGenerateSmartSubtitles: (SubtitleLanguage, OverlayStyle, SubtitleDensity, String) -> Unit,
    onBuildSrtShareIntent: () -> Intent?,
    thumbnailConcepts: List<ThumbnailConcept>,
    selectedThumbnailId: String?,
    thumbnailFrames: List<Bitmap>,
    renderedThumbnail: Bitmap?,
    thumbnailVertical: Boolean,
    onEnsureThumbnailFrames: () -> Unit,
    onGenerateThumbnailConcepts: () -> Unit,
    onSelectThumbnailConcept: (String) -> Unit,
    onUpdateThumbnailConcept: ((ThumbnailConcept) -> ThumbnailConcept) -> Unit,
    onSetThumbnailVertical: (Boolean) -> Unit,
    onSaveThumbnailToGallery: () -> Unit,
    onBuildThumbnailShareIntent: suspend () -> Intent?,
    onStartBatchExport: (List<PlatformExportPreset>, Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleCompare: () -> Unit,
    onUpdateColor: (ColorGradeState, Boolean) -> Unit,
    selectedAutoGradeMode: AutoGradeMode,
    lastAutoGradeSummary: String?,
    activeStudioGradeId: String?,
    studioGradeIntensity: Float,
    onSelectAutoGradeMode: (AutoGradeMode) -> Unit,
    onRunAutoGrade: (AutoGradeMode) -> Unit,
    onApplyStudioGrade: (StudioGradeProfile) -> Unit,
    onStudioGradeIntensityChange: (Float) -> Unit,
    onSaveCustomLut: (String) -> Unit,
    onApplyCustomLut: (CustomLutPreset) -> Unit,
    onDeleteCustomLut: (String) -> Unit,
    onResetColor: () -> Unit,
    onUpdateTransform: (TransformState) -> Unit,
    onUpdateAudio: (AudioState) -> Unit,
    onUpdateTrim: (Long, Long) -> Unit,
    onUpdateFades: (Long, Long) -> Unit,
    onUpdateSpeed: (Float, Boolean) -> Unit,
    onAddOrUpdateOverlay: (TextOverlayItem) -> Unit,
    onDeleteOverlay: (String) -> Unit,
    onToggleSegment: (String) -> Unit,
    onResetAll: () -> Unit,
    onConsumeSeek: () -> Unit,
    onOpenExport: () -> Unit,
    onCloseExport: () -> Unit,
    onStartExport: (ExportOptions) -> Unit,
    onCancelExport: () -> Unit,
    onSaveExportToGallery: (ExportRecord) -> Unit,
    onShareExport: (ExportRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val durationMs = project.metadata.durationMs.coerceAtLeast(1000L)
    val state = project.editState
    val trimStart = state.trimStartMs.coerceIn(0L, durationMs)
    val trimEnd = if (state.trimEndMs in 1L..durationMs) state.trimEndMs else durationMs

    var isPlaying by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableLongStateOf(trimStart) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val player = remember(project.id, project.sourceUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(project.sourceUri)))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = false
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Apply live GPU shader effects (16 LUTs + color grade + vignette + transform + crop)
    LaunchedEffect(
        player,
        state.colorGrade,
        state.transform,
        compareOriginal,
        project.metadata,
    ) {
        val effects = Media3EffectFactory.buildEffects(
            context = context,
            editState = state,
            metadata = project.metadata,
            includeOverlays = false,
            targetHeight = null,
            includeWatermark = false,
            bypassAll = compareOriginal,
        )
        runCatching {
            player.setVideoEffects(effects)
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
        }
    }

    LaunchedEffect(player, state.playbackSpeed, state.audio, compareOriginal) {
        player.setPlaybackSpeed(if (compareOriginal) 1f else state.playbackSpeed)
        player.volume = when {
            compareOriginal -> 1f
            state.audio.muted -> 0f
            else -> state.audio.volume.coerceIn(0f, 1.5f)
        }
    }

    LaunchedEffect(pendingSeekMs) {
        if (pendingSeekMs != null) {
            player.seekTo(pendingSeekMs)
            currentPositionMs = pendingSeekMs
            onConsumeSeek()
        }
    }

    LaunchedEffect(player, trimStart, trimEnd, compareOriginal) {
        while (true) {
            val pos = player.currentPosition.coerceAtLeast(0L)
            currentPositionMs = pos
            if (!compareOriginal && player.isPlaying && trimEnd > trimStart + 200L) {
                if (pos >= trimEnd || pos < trimStart - 250L) {
                    player.seekTo(trimStart)
                }
            }
            delay(80L)
        }
    }

    val activeOverlays = remember(state.overlays, currentPositionMs, compareOriginal) {
        if (compareOriginal) emptyList()
        else state.overlays.filter { currentPositionMs in it.startMs..it.endMs }
    }

    // Live Fade-In / Fade-Out alpha synced to playhead
    val fadeCurtainAlpha = remember(currentPositionMs, trimStart, trimEnd, state.fadeInMs, state.fadeOutMs, compareOriginal) {
        if (compareOriginal) 0f
        else {
            var a = 0f
            val rel = (currentPositionMs - trimStart).coerceAtLeast(0L)
            val clipLen = (trimEnd - trimStart).coerceAtLeast(1L)
            if (state.fadeInMs > 0L && rel in 0L until state.fadeInMs) {
                a = maxOf(a, 1f - rel.toFloat() / state.fadeInMs.toFloat())
            }
            if (state.fadeOutMs > 0L && rel > clipLen - state.fadeOutMs) {
                a = maxOf(a, ((rel - (clipLen - state.fadeOutMs)).toFloat() / state.fadeOutMs.toFloat()).coerceIn(0f, 1f))
            }
            a.coerceIn(0f, 1f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioVoid)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Pro NLE Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(StudioPanel)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("editor_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Studio")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${project.metadata.displayWidth}×${project.metadata.displayHeight} • ${state.activeBadgeCount(durationMs)} edits",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRunAutoMaster, enabled = aiState !is AiTaskState.Thinking) {
                Icon(Icons.Rounded.Bolt, contentDescription = "One-tap Auto-Master", tint = CinemaCyan, modifier = Modifier.size(21.dp))
            }
            IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("editor_undo_button")) {
                Icon(
                    Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("editor_redo_button")) {
                Icon(
                    Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Redo",
                    tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onToggleCompare, modifier = Modifier.testTag("editor_compare_button")) {
                Icon(
                    Icons.Rounded.Compare,
                    contentDescription = if (compareOriginal) "Show edited" else "Compare original",
                    tint = if (compareOriginal) GradeAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box {
                IconButton(onClick = { showOverflowMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Run Full Autopilot") },
                        onClick = {
                            showOverflowMenu = false
                            onRunAutopilot(draftPrompt)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Themes (30 Designs)") },
                        onClick = {
                            showOverflowMenu = false
                            onOpenThemes()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Self-Heal & Learning") },
                        onClick = {
                            showOverflowMenu = false
                            onOpenIntelligence()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Guide: ${guideMode.label}") },
                        onClick = {
                            showOverflowMenu = false
                            onCycleGuideMode()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (entitlements.isPro) "Cutmind Pro (Active)" else "Upgrade to 4K Pro") },
                        onClick = {
                            showOverflowMenu = false
                            onOpenPro(null)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Reset all edits") },
                        onClick = {
                            showOverflowMenu = false
                            onResetAll()
                        },
                    )
                }
            }
            Button(
                onClick = onOpenExport,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (entitlements.isPro) GradeAmber else CinemaCyan,
                    contentColor = OnCinemaCyan,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(40.dp)
                    .padding(end = 8.dp)
                    .testTag("editor_export_button"),
            ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (entitlements.isPro) "4K" else "Export", style = MaterialTheme.typography.labelLarge)
            }
        }
        HorizontalDivider(color = StudioOutline)

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 760.dp

            val monitorBlock: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod.background(StudioVoid)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black)
                            .border(1.dp, if (compareOriginal) GradeAmber else StudioOutline, RoundedCornerShape(14.dp)),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    this.player = player
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Live Fade-to-Black Curtain Preview
                        if (fadeCurtainAlpha > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = fadeCurtainAlpha))
                            )
                        }

                        // Director Framing & Safe-Zone Guides
                        if (guideMode != GuideOverlayMode.NONE) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val line = Color.White.copy(alpha = 0.42f)
                                when (guideMode) {
                                    GuideOverlayMode.RULE_OF_THIRDS -> {
                                        drawLine(line, Offset(w / 3f, 0f), Offset(w / 3f, h), 1.5f)
                                        drawLine(line, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), 1.5f)
                                        drawLine(line, Offset(0f, h / 3f), Offset(w, h / 3f), 1.5f)
                                        drawLine(line, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), 1.5f)
                                    }
                                    GuideOverlayMode.REELS_SAFE -> {
                                        drawRect(
                                            color = CinemaCyan.copy(alpha = 0.65f),
                                            topLeft = Offset(w * 0.08f, h * 0.12f),
                                            size = Size(w * 0.84f, h * 0.72f),
                                            style = Stroke(width = 2f),
                                        )
                                    }
                                    GuideOverlayMode.CINEMA_SCOPE -> {
                                        val barH = (h * 0.13f)
                                        drawRect(Color.Black.copy(alpha = 0.78f), Offset.Zero, Size(w, barH))
                                        drawRect(Color.Black.copy(alpha = 0.78f), Offset(0f, h - barH), Size(w, barH))
                                    }
                                    GuideOverlayMode.NONE -> Unit
                                }
                            }
                        }

                        // Live Timed Text / Caption Overlay Preview
                        activeOverlays.forEach { item ->
                            val align = when (item.position) {
                                OverlayPosition.TOP -> Alignment.TopCenter
                                OverlayPosition.CENTER -> Alignment.Center
                                OverlayPosition.LOWER_THIRD -> Alignment.BottomCenter
                            }
                            val textColor = runCatching { Color(android.graphics.Color.parseColor(item.colorHex)) }
                                .getOrDefault(Color.White)
                            val displayText = if (item.style == OverlayStyle.CINEMA_TITLE || item.style == OverlayStyle.HOOK_BOLD) {
                                item.text.uppercase()
                            } else item.text
                            val fontFamily = when (item.style) {
                                OverlayStyle.CINEMA_TITLE, OverlayStyle.HOOK_BOLD -> SpaceGroteskFontFamily
                                OverlayStyle.SUBTITLE -> InterFontFamily
                                OverlayStyle.MINIMAL_MONO -> JetBrainsMonoFontFamily
                            }
                            val fontSize = when (item.style) {
                                OverlayStyle.CINEMA_TITLE -> 22.sp
                                OverlayStyle.HOOK_BOLD -> 19.sp
                                OverlayStyle.SUBTITLE -> 15.sp
                                OverlayStyle.MINIMAL_MONO -> 13.sp
                            }
                            Box(
                                modifier = Modifier
                                    .align(align)
                                    .padding(horizontal = 18.dp, vertical = 20.dp)
                                    .then(
                                        if (item.style == OverlayStyle.SUBTITLE || item.style == OverlayStyle.HOOK_BOLD) {
                                            Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(StudioVoid.copy(alpha = 0.78f))
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        } else Modifier
                                    ),
                            ) {
                                Text(
                                    text = displayText,
                                    color = textColor,
                                    fontFamily = fontFamily,
                                    fontSize = fontSize,
                                    fontWeight = if (item.style == OverlayStyle.HOOK_BOLD || item.style == OverlayStyle.CINEMA_TITLE) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = if (item.style == OverlayStyle.CINEMA_TITLE) 2.sp else 0.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        // Monitor Top Badges
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (compareOriginal) {
                                StudioBadge("ORIGINAL BYPASS", GradeAmberContainer.copy(alpha = 0.92f), OnGradeAmberContainer)
                            } else if (state.colorGrade.lutPreset.code != "REC709") {
                                StudioBadge(state.colorGrade.lutPreset.code, CinemaCyanContainer.copy(alpha = 0.9f), OnCinemaCyanContainer)
                            }
                            if (!compareOriginal && state.transform.aspectRatio.ratio != null) {
                                StudioBadge(state.transform.aspectRatio.label, StudioVoid.copy(alpha = 0.85f), Color.White)
                            }
                            if (guideMode != GuideOverlayMode.NONE) {
                                StudioBadge(guideMode.label.uppercase(), StudioVoid.copy(alpha = 0.85f), CinemaCyan)
                            }
                        }

                        // Guide Toggle Button right on monitor corner
                        IconButton(
                            onClick = onCycleGuideMode,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .testTag("monitor_guide_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridOn,
                                contentDescription = "Toggle framing guide",
                                tint = if (guideMode != GuideOverlayMode.NONE) CinemaCyan else Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // Transport Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioPanel)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formatTimecode(currentPositionMs, true), style = MaterialTheme.typography.labelMedium, color = CinemaCyan)
                            Text(" / ${formatTimecode(durationMs, true)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                val target = (player.currentPosition - 2000L).coerceAtLeast(0L)
                                player.seekTo(target)
                                currentPositionMs = target
                            }) {
                                Icon(Icons.Rounded.Replay10, contentDescription = "Back 2 seconds", modifier = Modifier.size(22.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(CinemaCyan)
                                    .clickable {
                                        if (player.isPlaying) player.pause()
                                        else {
                                            if (player.currentPosition >= trimEnd || player.currentPosition < trimStart) {
                                                player.seekTo(trimStart)
                                            }
                                            player.play()
                                        }
                                    }
                                    .testTag("editor_play_pause_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = OnCinemaCyan,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            IconButton(onClick = {
                                val target = (player.currentPosition + 2000L).coerceAtMost(durationMs)
                                player.seekTo(target)
                                currentPositionMs = target
                            }) {
                                Icon(Icons.Rounded.Forward10, contentDescription = "Forward 2 seconds", modifier = Modifier.size(22.dp))
                            }
                        }

                        IconButton(
                            onClick = { onUpdateAudio(state.audio.copy(muted = !state.audio.muted)) },
                            modifier = Modifier.testTag("editor_mute_button"),
                        ) {
                            Icon(
                                imageVector = if (state.audio.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = if (state.audio.muted) "Unmute" else "Mute",
                                tint = if (state.audio.muted) GradeAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = StudioOutline)
                }
            }

            val panelBlock: @Composable (Modifier) -> Unit = { mod ->
                Box(modifier = mod.background(StudioPanel)) {
                    when (selectedTool) {
                        EditorTool.AI_DIRECTOR -> AiDirectorPanel(
                            project = project,
                            entitlements = entitlements,
                            aiVersions = aiVersions,
                            draftPrompt = draftPrompt,
                            aiState = aiState,
                            onDraftChange = onDraftPromptChange,
                            onSubmitPrompt = onSubmitAiPrompt,
                            onRunAutoMaster = onRunAutoMaster,
                            onJumpToTool = onSelectTool,
                            onOpenExport = onOpenExport,
                            onGenerateVersions = onGenerateVersions,
                            onApplyVersion = onApplyVersion,
                            onOpenPro = { onOpenPro(null) },
                            onDismissError = onDismissAiError,
                            modifier = Modifier.fillMaxSize(),
                        )
                        EditorTool.TIMELINE -> TimelinePanel(
                            project = project,
                            frames = timelineFrames,
                            currentPositionMs = currentPositionMs,
                            isPro = entitlements.isPro,
                            onSeekTo = {
                                player.seekTo(it)
                                currentPositionMs = it
                            },
                            onTrimChange = onUpdateTrim,
                            onFadesChange = onUpdateFades,
                            onSpeedChange = onUpdateSpeed,
                            onToggleSegment = onToggleSegment,
                            modifier = Modifier.fillMaxSize(),
                        )
                        EditorTool.COLOR -> ColorGradingPanel(
                            grade = state.colorGrade,
                            previewFrame = timelineFrames.let { frames ->
                                if (frames.isEmpty()) null else frames[frames.size / 2]
                            },
                            customLuts = customLuts,
                            selectedAutoMode = selectedAutoGradeMode,
                            lastAutoGradeSummary = lastAutoGradeSummary,
                            activeStudioGradeId = activeStudioGradeId,
                            gradeIntensity = studioGradeIntensity,
                            isPro = entitlements.isPro,
                            onSelectAutoMode = onSelectAutoGradeMode,
                            onRunAutoGrade = onRunAutoGrade,
                            onApplyStudioGrade = onApplyStudioGrade,
                            onIntensityChange = onStudioGradeIntensityChange,
                            onUpdate = onUpdateColor,
                            onSaveCustomLut = onSaveCustomLut,
                            onApplyCustomLut = onApplyCustomLut,
                            onDeleteCustomLut = onDeleteCustomLut,
                            onReset = onResetColor,
                            modifier = Modifier.fillMaxSize(),
                        )
                        EditorTool.TRANSFORM -> TransformPanel(
                            transform = state.transform,
                            onUpdate = onUpdateTransform,
                            modifier = Modifier.fillMaxSize(),
                        )
                        EditorTool.TEXT -> SmartSubtitlesPanel(
                            project = project,
                            currentPositionMs = currentPositionMs,
                            aiState = aiState,
                            onAddOrUpdate = onAddOrUpdateOverlay,
                            onDelete = onDeleteOverlay,
                            onSeekTo = {
                                player.seekTo(it)
                                currentPositionMs = it
                            },
                            onGenerateSmartSubtitles = onGenerateSmartSubtitles,
                            onBuildSrtShareIntent = onBuildSrtShareIntent,
                            modifier = Modifier.fillMaxSize(),
                        )
                        EditorTool.AUDIO -> SoundDesignerPanel(
                            project = project,
                            soundStrategyNote = soundStrategyNote,
                            aiState = aiState,
                            onUpdateAudio = onUpdateAudio,
                            onApplyMixPreset = onApplyAudioMixPreset,
                            onRunAiSoundDesigner = onRunAiSoundDesigner,
                            onPreviewCue = onPreviewSoundCue,
                            onSeekTo = {
                                player.seekTo(it)
                                currentPositionMs = it
                            },
                            onDeleteCue = onDeleteSoundCue,
                            modifier = Modifier.fillMaxSize(),
                        )
                        EditorTool.THUMBNAIL -> ThumbnailStudioPanel(
                            concepts = thumbnailConcepts,
                            selectedId = selectedThumbnailId,
                            frames = thumbnailFrames,
                            renderedBitmap = renderedThumbnail,
                            vertical = thumbnailVertical,
                            aiState = aiState,
                            onEnsureLoaded = onEnsureThumbnailFrames,
                            onGenerateConcepts = onGenerateThumbnailConcepts,
                            onSelectConcept = onSelectThumbnailConcept,
                            onUpdateConcept = onUpdateThumbnailConcept,
                            onSetVertical = onSetThumbnailVertical,
                            onSaveToGallery = onSaveThumbnailToGallery,
                            onBuildShareIntent = onBuildThumbnailShareIntent,
                            modifier = Modifier.fillMaxSize(),
                        )
                        EditorTool.ANALYZE -> AnalysisPanel(
                            project = project,
                            aiState = aiState,
                            onRunAnalysis = onRunAnalysis,
                            onSeekTo = {
                                player.seekTo(it)
                                currentPositionMs = it
                            },
                            onRunSuggestedPrompt = { prompt ->
                                onSelectTool(EditorTool.AI_DIRECTOR)
                                onSubmitAiPrompt(prompt)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    monitorBlock(Modifier.weight(1.15f).fillMaxHeight())
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(StudioOutline))
                    panelBlock(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    monitorBlock(Modifier.weight(0.45f).fillMaxWidth())
                    panelBlock(Modifier.weight(0.55f).fillMaxWidth())
                }
            }
        }

        HorizontalDivider(color = StudioOutline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioVoid)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorToolButton(EditorTool.AI_DIRECTOR, Icons.Rounded.AutoAwesome, selectedTool == EditorTool.AI_DIRECTOR) { onSelectTool(EditorTool.AI_DIRECTOR) }
            EditorToolButton(EditorTool.TIMELINE, Icons.Rounded.ContentCut, selectedTool == EditorTool.TIMELINE) { onSelectTool(EditorTool.TIMELINE) }
            EditorToolButton(EditorTool.COLOR, Icons.Rounded.Palette, selectedTool == EditorTool.COLOR) { onSelectTool(EditorTool.COLOR) }
            EditorToolButton(EditorTool.TRANSFORM, Icons.Rounded.Crop, selectedTool == EditorTool.TRANSFORM) { onSelectTool(EditorTool.TRANSFORM) }
            EditorToolButton(EditorTool.TEXT, Icons.Rounded.TextFields, selectedTool == EditorTool.TEXT) { onSelectTool(EditorTool.TEXT) }
            EditorToolButton(EditorTool.AUDIO, Icons.Rounded.GraphicEq, selectedTool == EditorTool.AUDIO) { onSelectTool(EditorTool.AUDIO) }
            EditorToolButton(EditorTool.THUMBNAIL, Icons.Rounded.Image, selectedTool == EditorTool.THUMBNAIL) { onSelectTool(EditorTool.THUMBNAIL) }
            EditorToolButton(EditorTool.ANALYZE, Icons.Rounded.Psychology, selectedTool == EditorTool.ANALYZE) { onSelectTool(EditorTool.ANALYZE) }
        }
    }

    if (showExportSheet) {
        ExportDialog(
            project = project,
            entitlements = entitlements,
            exportState = exportState,
            onDismiss = onCloseExport,
            onStartExport = onStartExport,
            onStartBatchExport = onStartBatchExport,
            onCancelExport = onCancelExport,
            onSaveToGallery = onSaveExportToGallery,
            onShareExport = onShareExport,
            onRequirePro = { reason ->
                onCloseExport()
                onOpenPro(reason)
            },
        )
    }
}

@Composable
private fun EditorToolButton(
    tool: EditorTool,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) CinemaCyanContainer.copy(alpha = 0.7f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("editor_tool_${tool.name}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tool.label,
            tint = if (selected) CinemaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tool.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) CinemaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
