package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import com.example.ai.configureAppCheck
import com.example.core.SelfHealingEngine
import com.example.data.model.ExportRecord
import com.example.data.model.StudioTab
import com.example.ui.CutmindViewModel
import com.example.ui.components.ThemePickerDialog
import com.example.ui.screens.AutopilotOverlayDialog
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.ExportsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProUpgradeDialog
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.StudioIntelligenceDialog
import com.example.ui.theme.CutmindTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Install on-device self-healing crash guard before any UI or ViewModels.
        SelfHealingEngine.installCrashGuard(this)

        // Step 1: Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            CutmindApp()
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun CutmindApp(
    viewModel: CutmindViewModel = viewModel(),
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val exports by viewModel.exports.collectAsStateWithLifecycle()
    val customLuts by viewModel.customLuts.collectAsStateWithLifecycle()
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val showThemePicker by viewModel.showThemePicker.collectAsStateWithLifecycle()
    val healthReport by viewModel.healthReport.collectAsStateWithLifecycle()
    val learnedProfile by viewModel.learnedProfile.collectAsStateWithLifecycle()
    val showIntelligenceSheet by viewModel.showIntelligenceSheet.collectAsStateWithLifecycle()
    val autopilotState by viewModel.autopilotState.collectAsStateWithLifecycle()
    val homeAutopilotPrompt by viewModel.homeAutopilotPrompt.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val selectedTool by viewModel.selectedTool.collectAsStateWithLifecycle()
    val guideMode by viewModel.guideMode.collectAsStateWithLifecycle()
    val timelineFrames by viewModel.timelineFrames.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val draftPrompt by viewModel.draftPrompt.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val compareOriginal by viewModel.compareOriginal.collectAsStateWithLifecycle()
    val pendingSeekMs by viewModel.pendingSeekMs.collectAsStateWithLifecycle()
    val showExportSheet by viewModel.showExportSheet.collectAsStateWithLifecycle()
    val showProSheet by viewModel.showProSheet.collectAsStateWithLifecycle()
    val proSheetReason by viewModel.proSheetReason.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val selectedAutoGradeMode by viewModel.selectedAutoGradeMode.collectAsStateWithLifecycle()
    val lastAutoGradeSummary by viewModel.lastAutoGradeSummary.collectAsStateWithLifecycle()
    val activeStudioGradeId by viewModel.activeStudioGradeId.collectAsStateWithLifecycle()
    val studioGradeIntensity by viewModel.studioGradeIntensity.collectAsStateWithLifecycle()
    val aiVersions by viewModel.aiVersions.collectAsStateWithLifecycle()
    val soundStrategyNote by viewModel.soundStrategyNote.collectAsStateWithLifecycle()
    val thumbnailConcepts by viewModel.thumbnailConcepts.collectAsStateWithLifecycle()
    val selectedThumbnailId by viewModel.selectedThumbnailId.collectAsStateWithLifecycle()
    val thumbnailFrames by viewModel.thumbnailFrames.collectAsStateWithLifecycle()
    val renderedThumbnail by viewModel.renderedThumbnail.collectAsStateWithLifecycle()
    val thumbnailVertical by viewModel.thumbnailVertical.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importVideo(uri)
        } else {
            viewModel.clearPendingPrompt()
        }
    }

    val launchVideoPicker: () -> Unit = {
        videoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    val shareExport: (ExportRecord) -> Unit = { record ->
        val intent = viewModel.exporter.buildShareIntent(record)
        if (intent != null) {
            context.startActivity(Intent.createChooser(intent, "Share MP4"))
        }
    }

    CutmindTheme(themePreset = selectedTheme) {
    if (activeProject != null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            EditorScreen(
                project = activeProject!!,
                entitlements = entitlements,
                customLuts = customLuts,
                selectedTool = selectedTool,
                guideMode = guideMode,
                timelineFrames = timelineFrames,
                draftPrompt = draftPrompt,
                aiState = aiState,
                canUndo = canUndo,
                canRedo = canRedo,
                compareOriginal = compareOriginal,
                pendingSeekMs = pendingSeekMs,
                showExportSheet = showExportSheet,
                exportState = exportState,
                onClose = { viewModel.closeEditor() },
                onSelectTool = { viewModel.selectTool(it) },
                onCycleGuideMode = { viewModel.cycleGuideOverlay() },
                onDraftPromptChange = { viewModel.setDraftPrompt(it) },
                onSubmitAiPrompt = { viewModel.submitAiPrompt(it) },
                onRunAutoMaster = { viewModel.runAutoMaster() },
                onRunAutopilot = { p -> viewModel.runFullAutopilot(p) },
                onOpenThemes = { viewModel.openThemePicker() },
                onOpenIntelligence = { viewModel.openIntelligenceSheet() },
                onOpenPro = { reason -> viewModel.openProSheet(reason) },
                onDismissAiError = { viewModel.dismissAiError() },
                onRunAnalysis = { viewModel.runDeepVideoAnalysis() },
                onGenerateAiCaptions = { viewModel.generateAiCaptions(it) },
                aiVersions = aiVersions,
                onGenerateVersions = { viewModel.generateAiVersions() },
                onApplyVersion = { viewModel.applyAiVersion(it) },
                soundStrategyNote = soundStrategyNote,
                onApplyAudioMixPreset = { viewModel.applyAudioMixPreset(it) },
                onRunAiSoundDesigner = { viewModel.runAiSoundDesigner(it) },
                onPreviewSoundCue = { viewModel.previewSoundCue(it) },
                onDeleteSoundCue = { viewModel.deleteSoundCue(it) },
                onGenerateSmartSubtitles = { lang, st, dn, dir -> viewModel.generateSmartSubtitles(lang, st, dn, dir) },
                onBuildSrtShareIntent = { viewModel.buildSrtShareIntent() },
                thumbnailConcepts = thumbnailConcepts,
                selectedThumbnailId = selectedThumbnailId,
                thumbnailFrames = thumbnailFrames,
                renderedThumbnail = renderedThumbnail,
                thumbnailVertical = thumbnailVertical,
                onEnsureThumbnailFrames = { viewModel.ensureThumbnailFramesLoaded() },
                onGenerateThumbnailConcepts = { viewModel.generateThumbnailConcepts() },
                onSelectThumbnailConcept = { viewModel.selectThumbnailConcept(it) },
                onUpdateThumbnailConcept = { viewModel.updateActiveThumbnailConcept(it) },
                onSetThumbnailVertical = { viewModel.setThumbnailVertical(it) },
                onSaveThumbnailToGallery = { viewModel.saveActiveThumbnailToGallery() },
                onBuildThumbnailShareIntent = { viewModel.buildActiveThumbnailShareIntent() },
                onStartBatchExport = { presets, wm -> viewModel.startMultiPlatformBatchExport(presets, wm) },
                onUndo = { viewModel.undo() },
                onRedo = { viewModel.redo() },
                onToggleCompare = { viewModel.toggleCompareOriginal() },
                onUpdateColor = { grade, undo -> viewModel.updateColorGrade(grade, undo) },
                selectedAutoGradeMode = selectedAutoGradeMode,
                lastAutoGradeSummary = lastAutoGradeSummary,
                activeStudioGradeId = activeStudioGradeId,
                studioGradeIntensity = studioGradeIntensity,
                onSelectAutoGradeMode = { mode -> viewModel.selectAutoGradeMode(mode) },
                onRunAutoGrade = { mode -> viewModel.runOneClickAutoGrade(mode) },
                onApplyStudioGrade = { profile -> viewModel.applyStudioGrade(profile) },
                onStudioGradeIntensityChange = { intensity -> viewModel.updateStudioGradeIntensity(intensity) },
                onSaveCustomLut = { name -> viewModel.saveCurrentGradeAsCustomLut(name) },
                onApplyCustomLut = { lut -> viewModel.applyCustomLut(lut) },
                onDeleteCustomLut = { id -> viewModel.deleteCustomLut(id) },
                onResetColor = { viewModel.resetColorGrade() },
                onUpdateTransform = { viewModel.updateTransform(it) },
                onUpdateAudio = { viewModel.updateAudio(it) },
                onUpdateTrim = { s, e -> viewModel.updateTrim(s, e) },
                onUpdateFades = { fin, fout -> viewModel.updateFades(fin, fout) },
                onUpdateSpeed = { spd, isPro -> viewModel.updatePlaybackSpeed(spd, isPro) },
                onAddOrUpdateOverlay = { viewModel.addOrUpdateOverlay(it) },
                onDeleteOverlay = { viewModel.removeOverlay(it) },
                onToggleSegment = { viewModel.toggleSegment(it) },
                onResetAll = { viewModel.resetAllEdits() },
                onConsumeSeek = { viewModel.consumeSeekRequest() },
                onOpenExport = { viewModel.openExportSheet() },
                onCloseExport = { viewModel.closeExportSheet() },
                onStartExport = { options -> viewModel.startExport(options) },
                onCancelExport = { viewModel.cancelExport() },
                onSaveExportToGallery = { viewModel.saveExportToGallery(it) },
                onShareExport = shareExport,
                modifier = Modifier.padding(innerPadding),
            )
        }
    } else {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            val useRail = maxWidth >= 700.dp

            val mainContent: @Composable (Modifier) -> Unit = { mod ->
                Box(modifier = mod) {
                    when (selectedTab) {
                        StudioTab.STUDIO -> HomeScreen(
                            recentProjects = projects,
                            entitlements = entitlements,
                            healthReport = healthReport,
                            learnedProfile = learnedProfile,
                            autopilotPrompt = homeAutopilotPrompt,
                            isImporting = isImporting,
                            onAutopilotPromptChange = { viewModel.setHomeAutopilotPrompt(it) },
                            onLaunchAutopilotClick = {
                                viewModel.queueFullAutopilotForNextImport(homeAutopilotPrompt)
                                launchVideoPicker()
                            },
                            onImportClick = launchVideoPicker,
                            onQuickToolClick = { tool ->
                                val latest = projects.firstOrNull()
                                if (latest != null) {
                                    viewModel.openProject(latest)
                                    viewModel.selectTool(tool)
                                } else {
                                    launchVideoPicker()
                                }
                            },
                            onOpenThemesClick = { viewModel.openThemePicker() },
                            onOpenIntelligenceClick = { viewModel.openIntelligenceSheet() },
                            onOpenProClick = { viewModel.openProSheet(null) },
                            onRecipeClick = { recipe ->
                                if (recipe.isPro && !entitlements.isPro) {
                                    viewModel.openProSheet("Unlock ${recipe.title} and all Pro cinema workflows.")
                                } else {
                                    viewModel.queueFullAutopilotForNextImport(recipe.prompt)
                                    launchVideoPicker()
                                }
                            },
                            onOpenProject = { viewModel.openProject(it) },
                            onSeeAllProjects = { viewModel.selectTab(StudioTab.PROJECTS) },
                        )

                        StudioTab.PROJECTS -> ProjectsScreen(
                            projects = projects,
                            onImportClick = launchVideoPicker,
                            onOpenProject = { viewModel.openProject(it) },
                            onRenameProject = { id, name -> viewModel.renameProject(id, name) },
                            onDeleteProject = { viewModel.deleteProject(it) },
                        )

                        StudioTab.EXPORTS -> ExportsScreen(
                            exports = exports,
                            onSaveToGallery = { viewModel.saveExportToGallery(it) },
                            onShareExport = shareExport,
                            onDeleteExport = { viewModel.deleteExport(it) },
                        )
                    }
                }
            }

            if (useRail) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.statusBars,
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            StudioTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { TabIcon(tab, selected) },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                        mainContent(Modifier.weight(1f).fillMaxSize())
                    }
                }
            } else {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.statusBars,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            StudioTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { TabIcon(tab, selected) },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    mainContent(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }

    if (showThemePicker) {
        ThemePickerDialog(
            selectedTheme = selectedTheme,
            onSelectTheme = { viewModel.selectTheme(it) },
            onDismiss = { viewModel.closeThemePicker() },
        )
    }

    if (showIntelligenceSheet) {
        StudioIntelligenceDialog(
            entitlements = entitlements,
            healthReport = healthReport,
            learnedProfile = learnedProfile,
            onRunRepair = { viewModel.runSelfHealRepair() },
            onClearLogs = { viewModel.clearSelfHealLogs() },
            onDismissSafeMode = { viewModel.dismissSafeModeNotice() },
            onResetLearning = { viewModel.resetUsageLearning() },
            onDismiss = { viewModel.closeIntelligenceSheet() },
        )
    }

    if (showProSheet) {
        ProUpgradeDialog(
            entitlements = entitlements,
            highlightReason = proSheetReason,
            onSelectTier = { tier, isTrial -> viewModel.selectSubscriptionTier(tier, isTrial) },
            onDismiss = { viewModel.closeProSheet() },
        )
    }

    AutopilotOverlayDialog(
        state = autopilotState,
        onCancel = { viewModel.cancelAutopilot() },
        onDismiss = { viewModel.dismissAutopilot() },
        onSaveVideo = { viewModel.saveExportToGallery(it) },
        onShareVideo = shareExport,
        onSaveThumbnail = { viewModel.saveActiveThumbnailToGallery() },
        onBuildSrtShareIntent = { viewModel.buildSrtShareIntent() },
        onBuildThumbnailShareIntent = { viewModel.buildActiveThumbnailShareIntent() },
    )
    }
}

@Composable
private fun TabIcon(tab: StudioTab, selected: Boolean) {
    val icon = when (tab) {
        StudioTab.STUDIO -> if (selected) Icons.Rounded.VideoSettings else Icons.Outlined.VideoSettings
        StudioTab.PROJECTS -> if (selected) Icons.Rounded.Folder else Icons.Outlined.Folder
        StudioTab.EXPORTS -> if (selected) Icons.Rounded.Movie else Icons.Outlined.Movie
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
