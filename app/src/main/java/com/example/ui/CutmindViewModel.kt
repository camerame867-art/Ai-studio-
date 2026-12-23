package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.ai.AiOutcome
import com.example.ai.CutmindAiEngine
import com.example.ai.CutmindAutopilotEngine
import com.example.ai.CutmindStudioAiExtras
import com.example.ai.VideoTopicChapter
import com.example.core.SelfHealingEngine
import com.example.core.StudioHealthReport
import com.example.core.UsageLearningEngine
import com.example.core.UserLearnedProfile
import com.example.data.ProPlanManager
import com.example.data.db.CutmindDatabase
import com.example.data.db.CutmindRepository
import com.example.data.model.AiEditVersion
import com.example.data.model.AudioMixPreset
import com.example.data.model.AudioState
import com.example.data.model.AutoGradeMode
import com.example.data.model.ColorGradeState
import com.example.data.model.CustomLutPreset
import com.example.data.model.EditorTool
import com.example.data.model.ExportBatchStatus
import com.example.data.model.ExportCodec
import com.example.data.model.ExportOptions
import com.example.data.model.ExportQuality
import com.example.data.model.ExportRecord
import com.example.data.model.ExportResolution
import com.example.data.model.GuideOverlayMode
import com.example.data.model.OverlayStyle
import com.example.data.model.PlatformExportPreset
import com.example.data.model.ProEntitlementState
import com.example.data.model.PromptChatMessage
import com.example.data.model.SoundCueType
import com.example.data.model.StudioGradeProfile
import com.example.data.model.StudioTab
import com.example.data.model.SubscriptionTier
import com.example.data.model.SubtitleDensity
import com.example.data.model.SubtitleLanguage
import com.example.data.model.TextOverlayItem
import com.example.data.model.ThumbnailConcept
import com.example.data.model.ThumbnailTemplate
import com.example.data.model.TransformState
import com.example.data.model.VideoEditState
import com.example.data.model.VideoProject
import com.example.ui.theme.CutmindThemePreset
import com.example.ui.theme.CutmindThemes
import com.example.media.AudioSfxEngine
import com.example.media.AutoGradeEngine
import com.example.media.ExportProgressEvent
import com.example.media.ThumbnailRenderer
import com.example.media.VideoExporter
import com.example.media.VideoMetadataHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Thinking(val label: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

enum class AutopilotStepStatus {
    PENDING,
    ACTIVE,
    DONE,
    SKIPPED,
}

data class AutopilotStageLog(
    val title: String,
    val subtitle: String,
    val status: AutopilotStepStatus = AutopilotStepStatus.PENDING,
)

sealed interface AutopilotUiState {
    data object Idle : AutopilotUiState

    data class Running(
        val prompt: String,
        val activeStageIndex: Int,
        val overallPercent: Int,
        val stages: List<AutopilotStageLog>,
        val discoveredTopics: List<VideoTopicChapter> = emptyList(),
        val thinkingNote: String = "",
        val targetPlatformLabel: String = "",
    ) : AutopilotUiState

    data class Completed(
        val projectTitle: String,
        val prompt: String,
        val executiveSummary: String,
        val directorThinking: String,
        val topics: List<VideoTopicChapter>,
        val decisions: List<String>,
        val stages: List<AutopilotStageLog>,
        val exportRecord: ExportRecord?,
        val renderedThumbnail: Bitmap?,
        val targetPlatformLabel: String,
    ) : AutopilotUiState

    data class Failed(
        val prompt: String,
        val message: String,
    ) : AutopilotUiState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val percent: Int) : ExportUiState
    data class BatchRunning(val status: ExportBatchStatus) : ExportUiState
    data class Done(val record: ExportRecord) : ExportUiState
    data class BatchDone(val records: List<ExportRecord>) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

@UnstableApi
class CutmindViewModel(application: Application) : AndroidViewModel(application) {

    private val db = CutmindDatabase.getInstance(application)
    private val repository = CutmindRepository(db.projectDao(), db.exportDao(), db.customLutDao())
    private val aiEngine = CutmindAiEngine()
    private val aiExtras = CutmindStudioAiExtras()
    private val autopilotEngine = CutmindAutopilotEngine()
    private val proManager = ProPlanManager(application)
    private val learningEngine = UsageLearningEngine(application)
    val exporter = VideoExporter(application)

    init {
        SelfHealingEngine.refreshReport(application)
        viewModelScope.launch {
            proManager.updateClockAnchor()
        }
    }

    val projects: StateFlow<List<VideoProject>> = repository.projects.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val exports: StateFlow<List<ExportRecord>> = repository.exports.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val customLuts: StateFlow<List<CustomLutPreset>> = repository.customLuts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val entitlements: StateFlow<ProEntitlementState> = proManager.entitlements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProEntitlementState(),
    )

    val selectedTheme: StateFlow<CutmindThemePreset> = proManager.selectedThemeId
        .map { CutmindThemes.findById(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CutmindThemes.Default,
        )

    private val _showThemePicker = MutableStateFlow(false)
    val showThemePicker: StateFlow<Boolean> = _showThemePicker.asStateFlow()

    val healthReport: StateFlow<StudioHealthReport> = SelfHealingEngine.healthReport

    val learnedProfile: StateFlow<UserLearnedProfile> = learningEngine.learnedProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserLearnedProfile(),
    )

    private val _showIntelligenceSheet = MutableStateFlow(false)
    val showIntelligenceSheet: StateFlow<Boolean> = _showIntelligenceSheet.asStateFlow()

    private val _autopilotState = MutableStateFlow<AutopilotUiState>(AutopilotUiState.Idle)
    val autopilotState: StateFlow<AutopilotUiState> = _autopilotState.asStateFlow()

    private val _homeAutopilotPrompt = MutableStateFlow("")
    val homeAutopilotPrompt: StateFlow<String> = _homeAutopilotPrompt.asStateFlow()

    private val _selectedTab = MutableStateFlow(StudioTab.STUDIO)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _activeProject = MutableStateFlow<VideoProject?>(null)
    val activeProject: StateFlow<VideoProject?> = _activeProject.asStateFlow()

    private val _selectedTool = MutableStateFlow(EditorTool.AI_DIRECTOR)
    val selectedTool: StateFlow<EditorTool> = _selectedTool.asStateFlow()

    private val _timelineFrames = MutableStateFlow<List<Bitmap>>(emptyList())
    val timelineFrames: StateFlow<List<Bitmap>> = _timelineFrames.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _aiState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiState: StateFlow<AiTaskState> = _aiState.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _showExportSheet = MutableStateFlow(false)
    val showExportSheet: StateFlow<Boolean> = _showExportSheet.asStateFlow()

    private val _showProSheet = MutableStateFlow(false)
    val showProSheet: StateFlow<Boolean> = _showProSheet.asStateFlow()

    private val _proSheetReason = MutableStateFlow<String?>(null)
    val proSheetReason: StateFlow<String?> = _proSheetReason.asStateFlow()

    private val _compareOriginal = MutableStateFlow(false)
    val compareOriginal: StateFlow<Boolean> = _compareOriginal.asStateFlow()

    private val _guideMode = MutableStateFlow(GuideOverlayMode.NONE)
    val guideMode: StateFlow<GuideOverlayMode> = _guideMode.asStateFlow()

    private val _pendingSeekMs = MutableStateFlow<Long?>(null)
    val pendingSeekMs: StateFlow<Long?> = _pendingSeekMs.asStateFlow()

    private val _draftPrompt = MutableStateFlow("")
    val draftPrompt: StateFlow<String> = _draftPrompt.asStateFlow()

    private val _selectedAutoGradeMode = MutableStateFlow(AutoGradeMode.BALANCED)
    val selectedAutoGradeMode: StateFlow<AutoGradeMode> = _selectedAutoGradeMode.asStateFlow()

    private val _lastAutoGradeSummary = MutableStateFlow<String?>(null)
    val lastAutoGradeSummary: StateFlow<String?> = _lastAutoGradeSummary.asStateFlow()

    private val _activeStudioGradeId = MutableStateFlow<String?>(null)
    val activeStudioGradeId: StateFlow<String?> = _activeStudioGradeId.asStateFlow()

    private val _studioGradeIntensity = MutableStateFlow(1f)
    val studioGradeIntensity: StateFlow<Float> = _studioGradeIntensity.asStateFlow()

    private var baseGradeForIntensity: ColorGradeState? = null

    private val _aiVersions = MutableStateFlow<List<AiEditVersion>>(emptyList())
    val aiVersions: StateFlow<List<AiEditVersion>> = _aiVersions.asStateFlow()

    private val _soundStrategyNote = MutableStateFlow<String?>(null)
    val soundStrategyNote: StateFlow<String?> = _soundStrategyNote.asStateFlow()

    private val _thumbnailConcepts = MutableStateFlow<List<ThumbnailConcept>>(emptyList())
    val thumbnailConcepts: StateFlow<List<ThumbnailConcept>> = _thumbnailConcepts.asStateFlow()

    private val _selectedThumbnailId = MutableStateFlow<String?>(null)
    val selectedThumbnailId: StateFlow<String?> = _selectedThumbnailId.asStateFlow()

    private val _thumbnailFrames = MutableStateFlow<List<Bitmap>>(emptyList())
    val thumbnailFrames: StateFlow<List<Bitmap>> = _thumbnailFrames.asStateFlow()

    private val _thumbnailVertical = MutableStateFlow(false)
    val thumbnailVertical: StateFlow<Boolean> = _thumbnailVertical.asStateFlow()

    private val _renderedThumbnail = MutableStateFlow<Bitmap?>(null)
    val renderedThumbnail: StateFlow<Bitmap?> = _renderedThumbnail.asStateFlow()

    private val undoStack = ArrayDeque<VideoEditState>()
    private val redoStack = ArrayDeque<VideoEditState>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private var exportJob: Job? = null
    private var autopilotJob: Job? = null
    private var pendingAutoRunPrompt: String? = null
    private var pendingAutoMasterOnImport: Boolean = false
    private var pendingFullAutopilotPrompt: String? = null

    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
    }

    fun selectTool(tool: EditorTool) {
        _selectedTool.value = tool
        viewModelScope.launch { learningEngine.recordToolUsed(tool.label) }
    }

    fun openIntelligenceSheet() {
        SelfHealingEngine.refreshReport(getApplication())
        _showIntelligenceSheet.value = true
    }

    fun closeIntelligenceSheet() {
        _showIntelligenceSheet.value = false
    }

    fun runSelfHealRepair() {
        viewModelScope.launch {
            val freedBytes = SelfHealingEngine.cleanTempCacheAndRepair(getApplication())
            val mb = "%.1f MB".format(freedBytes / (1024.0 * 1024.0))
            _toastMessage.emit(if (freedBytes > 0L) "Self-healed: cleared $mb cache!" else "Studio is healthy & clean.")
        }
    }

    fun clearSelfHealLogs() {
        SelfHealingEngine.clearLogs(getApplication())
    }

    fun dismissSafeModeNotice() {
        SelfHealingEngine.acknowledgeSafeModeNotice(getApplication())
    }

    fun resetUsageLearning() {
        viewModelScope.launch {
            learningEngine.resetLearnedData()
            _toastMessage.emit("Reset learned preferences.")
        }
    }

    fun openThemePicker() {
        _showThemePicker.value = true
    }

    fun closeThemePicker() {
        _showThemePicker.value = false
    }

    fun selectTheme(preset: CutmindThemePreset) {
        viewModelScope.launch {
            proManager.setSelectedThemeId(preset.id)
            _toastMessage.emit("Theme: ${preset.name}")
        }
    }

    fun setHomeAutopilotPrompt(value: String) {
        _homeAutopilotPrompt.value = value
    }

    fun setDraftPrompt(value: String) {
        _draftPrompt.value = value
    }

    fun cycleGuideOverlay() {
        val entries = GuideOverlayMode.entries
        val next = entries[(entries.indexOf(_guideMode.value) + 1) % entries.size]
        _guideMode.value = next
    }

    fun openProSheet(reason: String? = null) {
        _proSheetReason.value = reason
        _showProSheet.value = true
    }

    fun closeProSheet() {
        _showProSheet.value = false
        _proSheetReason.value = null
    }

    fun selectSubscriptionTier(tier: SubscriptionTier, isTrial: Boolean = false) {
        viewModelScope.launch {
            proManager.selectTier(tier, isTrial)
            _showProSheet.value = false
            _proSheetReason.value = null
            val msg = if (tier.isPro) {
                if (isTrial) "7-day Pro Trial activated — 4K, HEVC & all LUTs unlocked!"
                else "${tier.displayName} activated — all Pro features unlocked!"
            } else {
                "Switched to Free Studio plan."
            }
            _toastMessage.emit(msg)
        }
    }

    fun setAutoExportAfterMaster(enabled: Boolean) {
        viewModelScope.launch {
            proManager.setAutoExportAfterMaster(enabled)
        }
    }

    fun setWatermarkPreference(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled && !entitlements.value.isPro) {
                openProSheet("Upgrade to Cutmind Pro to remove the export watermark.")
                return@launch
            }
            proManager.setWatermarkEnabled(enabled)
        }
    }

    fun queuePromptForNextImport(prompt: String) {
        pendingAutoMasterOnImport = false
        pendingFullAutopilotPrompt = null
        pendingAutoRunPrompt = prompt
    }

    fun queueAutoMasterForNextImport() {
        pendingAutoRunPrompt = null
        pendingFullAutopilotPrompt = null
        pendingAutoMasterOnImport = true
    }

    fun queueFullAutopilotForNextImport(prompt: String) {
        pendingAutoRunPrompt = null
        pendingAutoMasterOnImport = false
        pendingFullAutopilotPrompt = prompt.trim().ifEmpty {
            "Automatically discover the best topics, cut dead air, apply cinematic color grading, design sound cues, add crisp subtitles, generate a high-CTR thumbnail, and render the final video."
        }
    }

    fun clearPendingPrompt() {
        pendingAutoRunPrompt = null
        pendingAutoMasterOnImport = false
        pendingFullAutopilotPrompt = null
    }

    fun consumeSeekRequest() {
        _pendingSeekMs.value = null
    }

    fun seekEditorTo(timestampMs: Long) {
        val project = _activeProject.value ?: return
        val maxMs = project.metadata.durationMs.coerceAtLeast(0L)
        _pendingSeekMs.value = timestampMs.coerceIn(0L, maxMs)
    }

    fun toggleCompareOriginal() {
        _compareOriginal.value = !_compareOriginal.value
    }

    fun openExportSheet() {
        _exportState.value = ExportUiState.Idle
        _showExportSheet.value = true
    }

    fun closeExportSheet() {
        if (_exportState.value !is ExportUiState.Exporting) {
            _showExportSheet.value = false
        }
    }

    fun dismissAiError() {
        if (_aiState.value is AiTaskState.Error) {
            _aiState.value = AiTaskState.Idle
        }
    }

    fun importVideo(uri: Uri) {
        if (_isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val context = getApplication<Application>()
                val projectId = UUID.randomUUID().toString()
                val accessibleUri = VideoMetadataHelper.ensureAccessibleCopy(context, uri, projectId)
                val bundle = VideoMetadataHelper.extractMetadataAndThumbnail(
                    context = context,
                    uri = accessibleUri,
                    projectId = projectId,
                )
                val now = System.currentTimeMillis()
                val initialEdit = VideoEditState(
                    trimStartMs = 0L,
                    trimEndMs = bundle.metadata.durationMs,
                )
                val project = VideoProject(
                    id = projectId,
                    title = bundle.title,
                    sourceUri = accessibleUri.toString(),
                    thumbnailPath = bundle.thumbnailPath,
                    metadata = bundle.metadata,
                    editState = initialEdit,
                    analysis = null,
                    chatHistory = emptyList(),
                    updatedAtMs = now,
                    createdAtMs = now,
                )
                repository.saveProject(project)
                openProject(project)

                val runFullAuto = pendingFullAutopilotPrompt
                val runAuto = pendingAutoMasterOnImport
                val queued = pendingAutoRunPrompt
                pendingFullAutopilotPrompt = null
                pendingAutoMasterOnImport = false
                pendingAutoRunPrompt = null

                if (!runFullAuto.isNullOrBlank()) {
                    _homeAutopilotPrompt.value = ""
                    runFullAutopilot(runFullAuto)
                } else if (runAuto) {
                    runAutoMaster(autoExportOverride = entitlements.value.autoExportAfterMaster)
                } else if (!queued.isNullOrBlank()) {
                    _draftPrompt.value = queued
                    _selectedTool.value = EditorTool.AI_DIRECTOR
                    submitAiPrompt(queued)
                }
            } catch (e: Exception) {
                _toastMessage.emit("Could not import video: ${e.localizedMessage ?: "Unsupported format"}")
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun openProject(project: VideoProject) {
        undoStack.clear()
        redoStack.clear()
        syncUndoRedoFlags()
        _compareOriginal.value = false
        _guideMode.value = GuideOverlayMode.NONE
        _aiState.value = AiTaskState.Idle
        _lastAutoGradeSummary.value = null
        _activeStudioGradeId.value = null
        _studioGradeIntensity.value = 1f
        baseGradeForIntensity = null
        _aiVersions.value = emptyList()
        _soundStrategyNote.value = project.analysis?.audioStrategy
        _thumbnailConcepts.value = emptyList()
        _selectedThumbnailId.value = null
        _thumbnailFrames.value = emptyList()
        _renderedThumbnail.value = null
        _selectedTool.value = EditorTool.AI_DIRECTOR
        _activeProject.value = project
        _timelineFrames.value = emptyList()
        loadTimelineFrames(project)
    }

    fun closeEditor() {
        val current = _activeProject.value
        if (current != null) {
            persistProject(current)
        }
        _activeProject.value = null
        _compareOriginal.value = false
        _timelineFrames.value = emptyList()
        _aiState.value = AiTaskState.Idle
    }

    private fun loadTimelineFrames(project: VideoProject) {
        viewModelScope.launch {
            val frames = VideoMetadataHelper.extractTimelineFrames(
                context = getApplication(),
                uri = Uri.parse(project.sourceUri),
                durationMs = project.metadata.durationMs,
                count = 10,
                maxDimension = 180,
            )
            if (_activeProject.value?.id == project.id) {
                _timelineFrames.value = frames
            }
        }
    }

    private fun pushUndoSnapshot(previous: VideoEditState) {
        if (undoStack.size >= 30) undoStack.removeFirst()
        undoStack.addLast(previous)
        redoStack.clear()
        syncUndoRedoFlags()
    }

    private fun syncUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun undo() {
        val current = _activeProject.value ?: return
        if (undoStack.isEmpty()) return
        val restored = undoStack.removeLast()
        redoStack.addLast(current.editState)
        syncUndoRedoFlags()
        val updated = current.copy(editState = restored, updatedAtMs = System.currentTimeMillis())
        _activeProject.value = updated
        persistProject(updated)
    }

    fun redo() {
        val current = _activeProject.value ?: return
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(current.editState)
        syncUndoRedoFlags()
        val updated = current.copy(editState = next, updatedAtMs = System.currentTimeMillis())
        _activeProject.value = updated
        persistProject(updated)
    }

    fun applyEditChange(recordUndo: Boolean = true, transform: (VideoEditState) -> VideoEditState) {
        val current = _activeProject.value ?: return
        val nextEdit = transform(current.editState)
        if (nextEdit == current.editState) return
        if (recordUndo) pushUndoSnapshot(current.editState)
        val updated = current.copy(editState = nextEdit, updatedAtMs = System.currentTimeMillis())
        _activeProject.value = updated
        _compareOriginal.value = false
        persistProject(updated)
    }

    fun updateColorGrade(grade: ColorGradeState, recordUndo: Boolean = false) {
        if (grade.lutPreset.isPro && !entitlements.value.isPro) {
            openProSheet("Unlock ${grade.lutPreset.displayName} and all 16 Pro cinema LUTs.")
            return
        }
        val prevLut = _activeProject.value?.editState?.colorGrade?.lutPreset
        if (prevLut != null && grade.lutPreset != prevLut) {
            _activeStudioGradeId.value = null
            _lastAutoGradeSummary.value = null
            baseGradeForIntensity = null
            _studioGradeIntensity.value = 1f
        }
        applyEditChange(recordUndo = recordUndo) { it.copy(colorGrade = grade) }
    }

    fun saveCurrentGradeAsCustomLut(name: String) {
        if (!entitlements.value.isPro) {
            openProSheet("Saving custom reusable LUTs is a Cutmind Pro feature.")
            return
        }
        val project = _activeProject.value ?: return
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.saveCustomLut(CustomLutPreset(name = clean, grade = project.editState.colorGrade))
            _toastMessage.emit("Saved custom LUT \"$clean\".")
        }
    }

    fun applyCustomLut(preset: CustomLutPreset) {
        if (!entitlements.value.isPro) {
            openProSheet("Custom saved LUT presets require Cutmind Pro.")
            return
        }
        _activeStudioGradeId.value = null
        _lastAutoGradeSummary.value = null
        _studioGradeIntensity.value = 1f
        baseGradeForIntensity = preset.grade
        applyEditChange(recordUndo = true) { it.copy(colorGrade = preset.grade) }
        viewModelScope.launch { _toastMessage.emit("Applied LUT \"${preset.name}\".") }
    }

    fun deleteCustomLut(id: String) {
        viewModelScope.launch {
            repository.deleteCustomLut(id)
            _toastMessage.emit("Removed custom LUT.")
        }
    }

    fun resetColorGrade() {
        _lastAutoGradeSummary.value = null
        _activeStudioGradeId.value = null
        _studioGradeIntensity.value = 1f
        baseGradeForIntensity = null
        applyEditChange(recordUndo = true) { it.copy(colorGrade = ColorGradeState()) }
    }

    /**
     * One-click on-device mathematical self color grading using actual video frame pixels
     * (exposure, dynamic range, gray-world white balance, RMS contrast & saturation).
     */
    fun runOneClickAutoGrade(mode: AutoGradeMode = _selectedAutoGradeMode.value) {
        val frame = _timelineFrames.value.let { frames ->
            if (frames.isEmpty()) null else frames[frames.size / 2]
        }
        val result = AutoGradeEngine.analyzeAndGrade(frame = frame, mode = mode)
        _selectedAutoGradeMode.value = mode
        _activeStudioGradeId.value = null
        _studioGradeIntensity.value = 1f
        baseGradeForIntensity = result.grade
        _lastAutoGradeSummary.value = result.summary
        applyEditChange(recordUndo = true) { it.copy(colorGrade = result.grade) }
        viewModelScope.launch {
            _toastMessage.emit("Auto-graded (${mode.label}): ${result.colorCastNote}")
        }
    }

    fun selectAutoGradeMode(mode: AutoGradeMode) {
        _selectedAutoGradeMode.value = mode
    }

    fun applyStudioGrade(profile: StudioGradeProfile) {
        if (profile.isPro && !entitlements.value.isPro) {
            openProSheet("Unlock ${profile.name} (${profile.studioRef}) and all Pro studio movie grades.")
            return
        }
        _activeStudioGradeId.value = profile.id
        _lastAutoGradeSummary.value = null
        _studioGradeIntensity.value = 1f
        baseGradeForIntensity = profile.grade
        applyEditChange(recordUndo = true) { it.copy(colorGrade = profile.grade) }
        viewModelScope.launch {
            learningEngine.recordLutUsed(profile.name)
            _toastMessage.emit("Applied ${profile.name} (${profile.studioRef})")
        }
    }

    fun updateStudioGradeIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1.5f)
        _studioGradeIntensity.value = clamped
        val base = baseGradeForIntensity ?: return
        val scaled = AutoGradeEngine.scaleIntensity(base, clamped)
        applyEditChange(recordUndo = false) { it.copy(colorGrade = scaled) }
    }

    fun updateTransform(state: TransformState) {
        applyEditChange(recordUndo = true) { it.copy(transform = state) }
    }

    fun updateAudio(audio: AudioState) {
        applyEditChange(recordUndo = false) { it.copy(audio = audio) }
    }

    fun updateTrim(startMs: Long, endMs: Long) {
        val duration = _activeProject.value?.metadata?.durationMs ?: 0L
        val safeStart = startMs.coerceIn(0L, (duration - 300L).coerceAtLeast(0L))
        val safeEnd = endMs.coerceIn((safeStart + 300L).coerceAtMost(duration), duration.coerceAtLeast(300L))
        applyEditChange(recordUndo = true) { it.copy(trimStartMs = safeStart, trimEndMs = safeEnd) }
    }

    fun updateFades(fadeInMs: Long, fadeOutMs: Long) {
        applyEditChange(recordUndo = true) {
            it.copy(fadeInMs = fadeInMs.coerceIn(0L, 2500L), fadeOutMs = fadeOutMs.coerceIn(0L, 2500L))
        }
    }

    fun updatePlaybackSpeed(speed: Float, isProPreset: Boolean = false) {
        if (isProPreset && !entitlements.value.isPro) {
            openProSheet("Unlock extreme Pro speed-ramp presets with Cutmind Pro.")
            return
        }
        applyEditChange(recordUndo = true) { it.copy(playbackSpeed = speed.coerceIn(0.25f, 4.0f)) }
    }

    fun addOrUpdateOverlay(overlay: TextOverlayItem) {
        applyEditChange(recordUndo = true) { state ->
            val exists = state.overlays.any { it.id == overlay.id }
            val next = if (exists) {
                state.overlays.map { if (it.id == overlay.id) overlay else it }
            } else {
                state.overlays + overlay
            }
            state.copy(overlays = next)
        }
    }

    fun removeOverlay(id: String) {
        applyEditChange(recordUndo = true) { state ->
            state.copy(overlays = state.overlays.filterNot { it.id == id })
        }
    }

    fun toggleSegment(segmentId: String) {
        applyEditChange(recordUndo = true) { state ->
            state.copy(
                segments = state.segments.map {
                    if (it.id == segmentId) it.copy(enabled = !it.enabled) else it
                }
            )
        }
    }

    fun resetAllEdits() {
        val current = _activeProject.value ?: return
        _lastAutoGradeSummary.value = null
        _activeStudioGradeId.value = null
        _studioGradeIntensity.value = 1f
        baseGradeForIntensity = null
        applyEditChange(recordUndo = true) {
            VideoEditState(trimStartMs = 0L, trimEndMs = current.metadata.durationMs)
        }
        viewModelScope.launch { _toastMessage.emit("All edits reset to original.") }
    }

    fun renameProject(projectId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        val active = _activeProject.value
        if (active?.id == projectId) {
            val updated = active.copy(title = clean, updatedAtMs = System.currentTimeMillis())
            _activeProject.value = updated
            persistProject(updated)
        } else {
            val existing = projects.value.firstOrNull { it.id == projectId } ?: return
            persistProject(existing.copy(title = clean, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun deleteProject(project: VideoProject) {
        viewModelScope.launch {
            repository.deleteProject(project.id)
            project.thumbnailPath?.let { runCatching { File(it).delete() } }
            if (project.sourceUri.startsWith("file://")) {
                runCatching { Uri.parse(project.sourceUri).path?.let { File(it).delete() } }
            }
            if (_activeProject.value?.id == project.id) {
                _activeProject.value = null
            }
            _toastMessage.emit("Project deleted.")
        }
    }

    /**
     * One-tap full autonomous post-production pipeline:
     * analyzes real frames, trims dead air, picks optimal LUT + exposure/contrast/vignette/fade,
     * paces speed, adds smooth fade-in/out & titles, populates director critique, and optionally
     * auto-renders a ready-to-share MP4 (4K for Pro, 1080p for Free).
     */
    fun runAutoMaster(autoExportOverride: Boolean? = null) {
        val ent = entitlements.value
        if (!ent.canRunAiPrompt) {
            openProSheet("You've used all ${ent.dailyFreePromptLimit} free AI prompts today. Upgrade for unlimited Auto-Master.")
            return
        }
        val shouldAutoExport = autoExportOverride ?: ent.autoExportAfterMaster
        val allowedLuts = if (ent.isPro) {
            "any lutPreset including ARRI_LOG_C, FUJI_ETERNA, MOODY_TEAL, VINTAGE_70S, HIGH_KEY_CLEAN"
        } else {
            "ONLY standard LUTs: NONE, TEAL_ORANGE, KODAK_2383, NOIR_BW, CYBER_NEON, GOLDEN_HOUR, MATTE_FILM, COOL_CINEMA, VIVID_POP, BLEACH_BYPASS"
        }
        val autoPrompt = """
            AUTO-MASTER FULL PRODUCTION:
            Act as an award-winning editor, colorist, and producer. Automatically finish this entire video to broadcast/cinema master quality:
            1. Trim any weak opening/ending air for the strongest hook.
            2. Pick the single best cinema look ($allowedLuts), calibrate exposure, contrast, saturation, temperature, tint, subtle matte fade (0.0-0.12), and gentle cinema vignette (0.15-0.45).
            3. Add tasteful smooth fadeInMs (300-600) and fadeOutMs (400-800).
            4. Choose ideal pacing speed (0.85x-1.2x) and aspect ratio framing.
            5. Replace overlays with 1-3 crisp, visually accurate hook/story title cards.
            6. Populate full analysis scores, colorCritique, audioStrategy, clickable timestamp markers, and 3 next-step prompts.
        """.trimIndent()

        submitAiPrompt(
            rawPrompt = autoPrompt,
            displayUserLabel = "Auto-Master Full Edit",
            thinkingLabel = "Auto-Mastering: grading, pacing, titles & audit…",
            onCompleted = {
                if (shouldAutoExport) {
                    val res = if (ent.isPro) ExportResolution.UHD_4K else ExportResolution.P1080
                    val codec = if (ent.isPro) ExportCodec.HEVC else ExportCodec.H264
                    val quality = if (ent.isPro) ExportQuality.CINEMA else ExportQuality.HIGH
                    openExportSheet()
                    startExport(
                        ExportOptions(
                            resolution = res,
                            codec = codec,
                            quality = quality,
                            includeWatermark = ent.watermarkEnabled && !ent.isPro,
                        )
                    )
                }
            },
        )
    }

    fun submitAiPrompt(
        rawPrompt: String,
        displayUserLabel: String? = null,
        thinkingLabel: String = "Inspecting frames & planning edits…",
        onCompleted: (() -> Unit)? = null,
    ) {
        val prompt = rawPrompt.trim()
        val project = _activeProject.value ?: return
        if (prompt.isEmpty() || _aiState.value is AiTaskState.Thinking) return

        val ent = entitlements.value
        if (!ent.canRunAiPrompt) {
            openProSheet("Daily free limit reached (${ent.dailyFreePromptLimit}/day). Upgrade to Cutmind Pro for unlimited AI editing.")
            return
        }

        val userMessage = PromptChatMessage(role = "user", text = displayUserLabel ?: prompt)
        val projectWithUserMsg = project.copy(
            chatHistory = project.chatHistory + userMessage,
            updatedAtMs = System.currentTimeMillis(),
        )
        _activeProject.value = projectWithUserMsg
        _draftPrompt.value = ""
        _aiState.value = AiTaskState.Thinking(thinkingLabel)
        persistProject(projectWithUserMsg)

        viewModelScope.launch {
            proManager.recordAiPromptUsage()
            val keyframes = VideoMetadataHelper.extractTimelineFrames(
                context = getApplication(),
                uri = Uri.parse(project.sourceUri),
                durationMs = project.metadata.durationMs,
                count = 6,
                maxDimension = 384,
            )

            val outcome = aiEngine.executeEditPrompt(
                userPrompt = prompt,
                metadata = project.metadata,
                currentEdit = project.editState,
                keyframes = keyframes,
                recentHistory = projectWithUserMsg.chatHistory,
            )
            keyframes.forEach { if (!it.isRecycled) it.recycle() }

            val latest = _activeProject.value ?: return@launch
            if (latest.id != project.id) return@launch

            when (outcome) {
                is AiOutcome.Success -> {
                    val result = outcome.data
                    pushUndoSnapshot(latest.editState)
                    val assistantMessage = PromptChatMessage(
                        role = "assistant",
                        text = result.assistantMessage,
                        reasoning = result.directorReasoning,
                        appliedSummary = result.appliedChanges,
                    )
                    val updated = latest.copy(
                        editState = result.updatedEditState,
                        analysis = result.analysis ?: latest.analysis,
                        chatHistory = latest.chatHistory + assistantMessage,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    _activeProject.value = updated
                    _compareOriginal.value = false
                    _aiState.value = AiTaskState.Idle
                    persistProject(updated)
                    _toastMessage.emit("Applied ${result.appliedChanges.size.coerceAtLeast(1)} edit updates.")
                    onCompleted?.invoke()
                }

                is AiOutcome.Error -> {
                    _aiState.value = AiTaskState.Error(outcome.message)
                }
            }
        }
    }

    fun runDeepVideoAnalysis() {
        val project = _activeProject.value ?: return
        if (_aiState.value is AiTaskState.Thinking) return
        if (!entitlements.value.canRunAiPrompt) {
            openProSheet("Upgrade to Cutmind Pro for unlimited multimodal video analysis.")
            return
        }
        _aiState.value = AiTaskState.Thinking("Analyzing lighting, pacing & framing…")

        viewModelScope.launch {
            proManager.recordAiPromptUsage()
            val keyframes = VideoMetadataHelper.extractTimelineFrames(
                context = getApplication(),
                uri = Uri.parse(project.sourceUri),
                durationMs = project.metadata.durationMs,
                count = 6,
                maxDimension = 384,
            )
            val outcome = aiEngine.analyzeVideo(
                metadata = project.metadata,
                currentEdit = project.editState,
                keyframes = keyframes,
            )
            keyframes.forEach { if (!it.isRecycled) it.recycle() }

            val latest = _activeProject.value ?: return@launch
            if (latest.id != project.id) return@launch

            when (outcome) {
                is AiOutcome.Success -> {
                    val updated = latest.copy(
                        analysis = outcome.data,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    _activeProject.value = updated
                    _aiState.value = AiTaskState.Idle
                    persistProject(updated)
                }

                is AiOutcome.Error -> {
                    _aiState.value = AiTaskState.Error(outcome.message)
                }
            }
        }
    }

    fun generateAiCaptions(directive: String) {
        val project = _activeProject.value ?: return
        if (_aiState.value is AiTaskState.Thinking) return
        if (!entitlements.value.canRunAiPrompt) {
            openProSheet("Upgrade to Cutmind Pro for unlimited AI caption generation.")
            return
        }
        _aiState.value = AiTaskState.Thinking("Writing timed titles from frames…")

        viewModelScope.launch {
            proManager.recordAiPromptUsage()
            val keyframes = VideoMetadataHelper.extractTimelineFrames(
                context = getApplication(),
                uri = Uri.parse(project.sourceUri),
                durationMs = project.metadata.durationMs,
                count = 6,
                maxDimension = 384,
            )
            val outcome = aiEngine.generateVisualCaptions(
                styleDirective = directive,
                metadata = project.metadata,
                keyframes = keyframes,
            )
            keyframes.forEach { if (!it.isRecycled) it.recycle() }

            val latest = _activeProject.value ?: return@launch
            if (latest.id != project.id) return@launch

            when (outcome) {
                is AiOutcome.Success -> {
                    pushUndoSnapshot(latest.editState)
                    val updated = latest.copy(
                        editState = latest.editState.copy(overlays = outcome.data),
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    _activeProject.value = updated
                    _aiState.value = AiTaskState.Idle
                    persistProject(updated)
                    _toastMessage.emit("Generated ${outcome.data.size} timed overlays.")
                }

                is AiOutcome.Error -> {
                    _aiState.value = AiTaskState.Error(outcome.message)
                }
            }
        }
    }

    fun startExport(options: ExportOptions) {
        val ent = entitlements.value
        if (options.resolution.isPro && !ent.isPro) {
            openProSheet("Upgrade to Cutmind Pro to export in ${options.resolution.label}!")
            return
        }
        if (options.codec.isPro && !ent.isPro) {
            openProSheet("HEVC / H.265 cinema encoding is a Cutmind Pro feature.")
            return
        }
        if (options.quality.isPro && !ent.isPro) {
            openProSheet("Cinema Max bitrate encoding requires Cutmind Pro.")
            return
        }
        val project = _activeProject.value ?: return
        exportJob?.cancel()
        _exportState.value = ExportUiState.Exporting(1)
        exportJob = viewModelScope.launch {
            exporter.exportProject(project, options).collect { event ->
                when (event) {
                    is ExportProgressEvent.Running -> {
                        _exportState.value = ExportUiState.Exporting(event.percent)
                    }

                    is ExportProgressEvent.Completed -> {
                        repository.saveExport(event.record)
                        viewModelScope.launch { learningEngine.recordExport("${options.resolution.label} ${options.codec.label}") }
                        _exportState.value = ExportUiState.Done(event.record)
                    }

                    is ExportProgressEvent.Failed -> {
                        val isRiskyProfile = options.resolution != ExportResolution.P1080 || options.codec != ExportCodec.H264
                        if (isRiskyProfile) {
                            SelfHealingEngine.recordRecovery(
                                context = getApplication(),
                                category = "Export Auto-Heal",
                                issue = "${options.resolution.label} ${options.codec.label} failed: ${event.message}",
                                resolution = "Auto-retrying safely with 1080p H.264 High profile",
                                autoFixed = true,
                            )
                            viewModelScope.launch {
                                _toastMessage.emit("Self-healed export: switching to safe 1080p H.264…")
                            }
                            val safeOptions = options.copy(
                                resolution = ExportResolution.P1080,
                                codec = ExportCodec.H264,
                                quality = ExportQuality.HIGH,
                            )
                            exporter.exportProject(project, safeOptions, exportTag = "Self-Healed 1080p").collect { retryEvent ->
                                when (retryEvent) {
                                    is ExportProgressEvent.Running -> _exportState.value = ExportUiState.Exporting(retryEvent.percent)
                                    is ExportProgressEvent.Completed -> {
                                        repository.saveExport(retryEvent.record)
                                        viewModelScope.launch { learningEngine.recordExport("1080p H.264") }
                                        _exportState.value = ExportUiState.Done(retryEvent.record)
                                    }
                                    is ExportProgressEvent.Failed -> {
                                        _exportState.value = ExportUiState.Error(retryEvent.message)
                                    }
                                }
                            }
                        } else {
                            SelfHealingEngine.recordRecovery(
                                context = getApplication(),
                                category = "Export Error",
                                issue = event.message,
                                resolution = "Clean cache recommended in Self-Heal diagnostics",
                                autoFixed = false,
                            )
                            _exportState.value = ExportUiState.Error(event.message)
                        }
                    }
                }
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exporter.cancelActiveExport()
        _exportState.value = ExportUiState.Idle
    }

    fun saveExportToGallery(record: ExportRecord) {
        viewModelScope.launch {
            val result = exporter.saveToGallery(record)
            result.onSuccess {
                _toastMessage.emit("Saved to Movies/Cutmind in your Gallery.")
            }.onFailure { err ->
                _toastMessage.emit("Save failed: ${err.localizedMessage ?: "Storage error"}")
            }
        }
    }

    fun deleteExport(record: ExportRecord) {
        viewModelScope.launch {
            repository.deleteExport(record.id)
            runCatching { File(record.outputPath).delete() }
            _toastMessage.emit("Export removed.")
        }
    }

    // ---- NEW: AI SOUND DESIGNER ----
    fun applyAudioMixPreset(preset: AudioMixPreset) {
        applyEditChange(recordUndo = true) {
            it.copy(audio = it.audio.copy(mixPreset = preset, volume = preset.recommendedGain, muted = false))
        }
        viewModelScope.launch {
            learningEngine.recordMixUsed(preset.label)
            _toastMessage.emit("Sound mix: ${preset.label}")
        }
    }

    fun deleteSoundCue(id: String) {
        applyEditChange(recordUndo = true) {
            it.copy(soundCues = it.soundCues.filterNot { c -> c.id == id })
        }
    }

    fun previewSoundCue(type: SoundCueType) {
        viewModelScope.launch {
            AudioSfxEngine.previewCue(type)
        }
    }

    fun runAiSoundDesigner(moodDirective: String) {
        val project = _activeProject.value ?: return
        if (_aiState.value is AiTaskState.Thinking) return
        if (!entitlements.value.canRunAiPrompt) {
            openProSheet("Upgrade to Cutmind Pro for unlimited AI Sound Design.")
            return
        }
        _aiState.value = AiTaskState.Thinking("Designing sound cues, SFX & cinema mix…")
        viewModelScope.launch {
            proManager.recordAiPromptUsage()
            val keyframes = VideoMetadataHelper.extractTimelineFrames(
                context = getApplication(),
                uri = Uri.parse(project.sourceUri),
                durationMs = project.metadata.durationMs,
                count = 6,
                maxDimension = 320,
            )
            val outcome = aiExtras.designSoundPlan(
                moodDirective = moodDirective.ifBlank { "Balanced cinematic soundscape matching the footage" },
                metadata = project.metadata,
                keyframes = keyframes,
            )
            keyframes.forEach { if (!it.isRecycled) it.recycle() }
            val latest = _activeProject.value ?: return@launch
            if (latest.id != project.id) return@launch
            when (outcome) {
                is AiOutcome.Success -> {
                    val plan = outcome.data
                    pushUndoSnapshot(latest.editState)
                    _soundStrategyNote.value = plan.strategyNote
                    val updated = latest.copy(
                        editState = latest.editState.copy(
                            audio = latest.editState.audio.copy(
                                mixPreset = plan.mixPreset,
                                volume = plan.recommendedVolume,
                                muted = false,
                            ),
                            soundCues = plan.cues,
                        ),
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    _activeProject.value = updated
                    _aiState.value = AiTaskState.Idle
                    persistProject(updated)
                    _toastMessage.emit("Sound Designer added ${plan.cues.size} cues (${plan.mixPreset.label}).")
                }
                is AiOutcome.Error -> _aiState.value = AiTaskState.Error(outcome.message)
            }
        }
    }

    // ---- NEW: SMART SUBTITLE GENERATOR & .SRT EXPORT ----
    fun generateSmartSubtitles(
        language: SubtitleLanguage,
        style: OverlayStyle,
        density: SubtitleDensity,
        directive: String,
    ) {
        val project = _activeProject.value ?: return
        if (_aiState.value is AiTaskState.Thinking) return
        if (!entitlements.value.canRunAiPrompt) {
            openProSheet("Upgrade to Cutmind Pro for unlimited Smart Subtitles.")
            return
        }
        _aiState.value = AiTaskState.Thinking("Generating ${language.label} timed subtitles…")
        viewModelScope.launch {
            learningEngine.recordLanguageUsed(language.label)
            proManager.recordAiPromptUsage()
            val keyframes = VideoMetadataHelper.extractTimelineFrames(
                context = getApplication(),
                uri = Uri.parse(project.sourceUri),
                durationMs = project.metadata.durationMs,
                count = 6,
                maxDimension = 384,
            )
            val outcome = aiExtras.generateSmartSubtitles(
                language = language,
                style = style,
                density = density,
                directive = directive,
                metadata = project.metadata,
                keyframes = keyframes,
            )
            keyframes.forEach { if (!it.isRecycled) it.recycle() }
            val latest = _activeProject.value ?: return@launch
            if (latest.id != project.id) return@launch
            when (outcome) {
                is AiOutcome.Success -> {
                    pushUndoSnapshot(latest.editState)
                    val updated = latest.copy(
                        editState = latest.editState.copy(overlays = outcome.data),
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    _activeProject.value = updated
                    _aiState.value = AiTaskState.Idle
                    persistProject(updated)
                    _toastMessage.emit("Generated ${outcome.data.size} ${language.label} subtitles.")
                }
                is AiOutcome.Error -> _aiState.value = AiTaskState.Error(outcome.message)
            }
        }
    }

    fun buildSrtShareIntent(): Intent? {
        val project = _activeProject.value ?: return null
        return ThumbnailRenderer.buildSrtShareIntent(
            context = getApplication(),
            title = project.title,
            overlays = project.editState.overlays,
        )
    }

    // ---- NEW: AI MULTIPLE VERSIONS ----
    fun generateAiVersions() {
        val project = _activeProject.value ?: return
        if (_aiState.value is AiTaskState.Thinking) return
        if (!entitlements.value.canRunAiPrompt) {
            openProSheet("Upgrade to Cutmind Pro for unlimited AI Multiple Versions.")
            return
        }
        _aiState.value = AiTaskState.Thinking("Building 3 distinct studio cuts (Cinema, Viral, Broadcast)…")
        viewModelScope.launch {
            proManager.recordAiPromptUsage()
            val keyframes = VideoMetadataHelper.extractTimelineFrames(
                context = getApplication(),
                uri = Uri.parse(project.sourceUri),
                durationMs = project.metadata.durationMs,
                count = 6,
                maxDimension = 320,
            )
            val outcome = aiExtras.generateMultipleVersions(
                metadata = project.metadata,
                currentEdit = project.editState,
                keyframes = keyframes,
                allowProLuts = entitlements.value.isPro,
            )
            keyframes.forEach { if (!it.isRecycled) it.recycle() }
            val latest = _activeProject.value ?: return@launch
            if (latest.id != project.id) return@launch
            when (outcome) {
                is AiOutcome.Success -> {
                    _aiVersions.value = outcome.data
                    _aiState.value = AiTaskState.Idle
                    _toastMessage.emit("Ready: ${outcome.data.size} AI edit versions.")
                }
                is AiOutcome.Error -> _aiState.value = AiTaskState.Error(outcome.message)
            }
        }
    }

    fun applyAiVersion(version: AiEditVersion) {
        applyEditChange(recordUndo = true) { version.editState }
        viewModelScope.launch {
            _toastMessage.emit("Applied \"${version.title}\" (${version.targetPlatform})")
        }
    }

    // ---- NEW: AI THUMBNAIL STUDIO ----
    fun ensureThumbnailFramesLoaded() {
        val project = _activeProject.value ?: return
        if (_thumbnailFrames.value.isNotEmpty()) return
        viewModelScope.launch {
            val frames = VideoMetadataHelper.extractTimelineFrames(
                context = getApplication(),
                uri = Uri.parse(project.sourceUri),
                durationMs = project.metadata.durationMs,
                count = 6,
                maxDimension = 720,
            )
            if (_activeProject.value?.id == project.id) {
                _thumbnailFrames.value = frames
                if (_thumbnailConcepts.value.isEmpty() && frames.isNotEmpty()) {
                    val starter = ThumbnailConcept(
                        headline = project.title.take(18).uppercase(),
                        subheadline = "4K STUDIO MASTER",
                        badgeText = "4K",
                        frameIndex = frames.size / 2,
                        accentHex = "#00E5FF",
                        predictedCtr = 81,
                        rationale = "Instant draft using your sharpest midpoint frame.",
                        template = ThumbnailTemplate.YOUTUBE_BOLD,
                    )
                    _thumbnailConcepts.value = listOf(starter)
                    _selectedThumbnailId.value = starter.id
                }
                rerenderActiveThumbnail()
            }
        }
    }

    fun generateThumbnailConcepts() {
        val project = _activeProject.value ?: return
        if (_aiState.value is AiTaskState.Thinking) return
        if (!entitlements.value.canRunAiPrompt) {
            openProSheet("Upgrade to Cutmind Pro for unlimited AI Thumbnail Studio.")
            return
        }
        _aiState.value = AiTaskState.Thinking("Scoring best frames & designing high-CTR thumbnails…")
        viewModelScope.launch {
            proManager.recordAiPromptUsage()
            if (_thumbnailFrames.value.isEmpty()) {
                val loaded = VideoMetadataHelper.extractTimelineFrames(
                    context = getApplication(),
                    uri = Uri.parse(project.sourceUri),
                    durationMs = project.metadata.durationMs,
                    count = 6,
                    maxDimension = 720,
                )
                if (_activeProject.value?.id == project.id) _thumbnailFrames.value = loaded
            }
            val frames = _thumbnailFrames.value
            val outcome = aiExtras.generateThumbnailConcepts(
                videoTitle = project.title,
                keyframes = frames,
            )
            val latest = _activeProject.value ?: return@launch
            if (latest.id != project.id) return@launch
            when (outcome) {
                is AiOutcome.Success -> {
                    _thumbnailConcepts.value = outcome.data
                    _selectedThumbnailId.value = outcome.data.firstOrNull()?.id
                    _aiState.value = AiTaskState.Idle
                    rerenderActiveThumbnail()
                    _toastMessage.emit("Generated ${outcome.data.size} high-CTR thumbnail concepts!")
                }
                is AiOutcome.Error -> _aiState.value = AiTaskState.Error(outcome.message)
            }
        }
    }

    fun selectThumbnailConcept(id: String) {
        _selectedThumbnailId.value = id
        rerenderActiveThumbnail()
    }

    fun updateActiveThumbnailConcept(transform: (ThumbnailConcept) -> ThumbnailConcept) {
        val activeId = _selectedThumbnailId.value ?: return
        _thumbnailConcepts.value = _thumbnailConcepts.value.map {
            if (it.id == activeId) transform(it) else it
        }
        rerenderActiveThumbnail()
    }

    fun setThumbnailVertical(vertical: Boolean) {
        _thumbnailVertical.value = vertical
        rerenderActiveThumbnail()
    }

    fun rerenderActiveThumbnail() {
        val project = _activeProject.value ?: return
        val concept = _thumbnailConcepts.value.firstOrNull { it.id == _selectedThumbnailId.value } ?: return
        val frame = _thumbnailFrames.value.getOrNull(concept.frameIndex.coerceIn(0, (_thumbnailFrames.value.size - 1).coerceAtLeast(0)))
        val bmp = ThumbnailRenderer.renderThumbnail(
            context = getApplication(),
            sourceFrame = frame,
            concept = concept,
            grade = project.editState.colorGrade,
            vertical = _thumbnailVertical.value,
        )
        _renderedThumbnail.value = bmp
    }

    fun saveActiveThumbnailToGallery() {
        val project = _activeProject.value ?: return
        val bmp = _renderedThumbnail.value ?: return
        viewModelScope.launch {
            val res = ThumbnailRenderer.saveThumbnailToGallery(getApplication(), bmp, project.title)
            res.onSuccess {
                _toastMessage.emit("Thumbnail saved to Pictures/Cutmind.")
            }.onFailure { err ->
                _toastMessage.emit("Save failed: ${err.localizedMessage ?: "Storage error"}")
            }
        }
    }

    suspend fun buildActiveThumbnailShareIntent(): Intent? {
        val project = _activeProject.value ?: return null
        val bmp = _renderedThumbnail.value ?: return null
        return ThumbnailRenderer.buildThumbnailShareIntent(getApplication(), bmp, project.title)
    }

    // ---- NEW: MULTI-PLATFORM BATCH EXPORT ----
    fun startMultiPlatformBatchExport(
        presets: List<PlatformExportPreset>,
        includeWatermark: Boolean,
    ) {
        if (presets.isEmpty()) return
        val ent = entitlements.value
        val blockedPro = presets.firstOrNull { it.isPro && !ent.isPro }
        if (blockedPro != null) {
            openProSheet("Upgrade to Cutmind Pro to batch-export ${blockedPro.label}.")
            return
        }
        val project = _activeProject.value ?: return
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            val completedRecords = mutableListOf<ExportRecord>()
            presets.forEachIndexed { idx, preset ->
                val adjustedProject = project.copy(
                    editState = project.editState.copy(
                        transform = project.editState.transform.copy(aspectRatio = preset.aspectRatio)
                    )
                )
                val opts = ExportOptions(
                    resolution = preset.resolution,
                    codec = preset.codec,
                    quality = preset.quality,
                    includeWatermark = includeWatermark,
                )
                _exportState.value = ExportUiState.BatchRunning(
                    ExportBatchStatus(
                        currentLabel = preset.label,
                        completedCount = idx,
                        totalCount = presets.size,
                        currentPercent = 1,
                    )
                )
                var failedMsg: String? = null
                exporter.exportProject(adjustedProject, opts, exportTag = preset.label).collect { event ->
                    when (event) {
                        is ExportProgressEvent.Running -> {
                            _exportState.value = ExportUiState.BatchRunning(
                                ExportBatchStatus(
                                    currentLabel = preset.label,
                                    completedCount = idx,
                                    totalCount = presets.size,
                                    currentPercent = event.percent,
                                )
                            )
                        }
                        is ExportProgressEvent.Completed -> {
                            repository.saveExport(event.record)
                            completedRecords.add(event.record)
                        }
                        is ExportProgressEvent.Failed -> {
                            failedMsg = event.message
                        }
                    }
                }
                if (failedMsg != null) {
                    _exportState.value = ExportUiState.Error("${preset.label}: $failedMsg")
                    return@launch
                }
            }
            _exportState.value = ExportUiState.BatchDone(completedRecords)
            _toastMessage.emit("Rendered ${completedRecords.size} platform versions!")
        }
    }

    // ---- ZERO-TOUCH ONE-PROMPT AUTOPILOT ----
    fun dismissAutopilot() {
        if (_autopilotState.value !is AutopilotUiState.Running) {
            _autopilotState.value = AutopilotUiState.Idle
        }
    }

    fun cancelAutopilot() {
        autopilotJob?.cancel()
        exporter.cancelActiveExport()
        _autopilotState.value = AutopilotUiState.Idle
        viewModelScope.launch { _toastMessage.emit("Autopilot cancelled.") }
    }

    fun runFullAutopilot(rawPrompt: String) {
        val project = _activeProject.value ?: return
        val prompt = rawPrompt.trim().ifEmpty {
            "Automatically find topics, cut weak moments, apply cinema color grading, design sound cues, add crisp subtitles, design a thumbnail, and render the final video."
        }
        val ent = entitlements.value
        if (!ent.canRunAiPrompt) {
            openProSheet("Daily free limit reached (${ent.dailyFreePromptLimit}/day). Upgrade to Cutmind Pro for unlimited One-Prompt Autopilot.")
            return
        }

        autopilotJob?.cancel()
        val initialStages = listOf(
            AutopilotStageLog("Thinking & Topics", "Scanning footage & discovering chapters"),
            AutopilotStageLog("Auto-Cutting & Pacing", "Trimming, segmenting & speed curve"),
            AutopilotStageLog("Cinema Color Grading", "AI look + pixel white-balance calibration"),
            AutopilotStageLog("Sound Design & Mix", "Loudness calibration & SFX cue sheet"),
            AutopilotStageLog("Smart Subtitles", "Timed visual captions & .SRT track"),
            AutopilotStageLog("Thumbnail Studio", "High-CTR frame pick & cover render"),
            AutopilotStageLog("Final MP4 Render", "Encoding master video to storage"),
        )

        fun updateRunning(
            activeIdx: Int,
            percent: Int,
            stages: List<AutopilotStageLog>,
            topics: List<VideoTopicChapter> = emptyList(),
            note: String = "",
            platformLabel: String = "",
        ) {
            _autopilotState.value = AutopilotUiState.Running(
                prompt = prompt,
                activeStageIndex = activeIdx,
                overallPercent = percent.coerceIn(0, 100),
                stages = stages,
                discoveredTopics = topics,
                thinkingNote = note,
                targetPlatformLabel = platformLabel,
            )
        }

        fun mark(
            list: List<AutopilotStageLog>,
            index: Int,
            status: AutopilotStepStatus,
            subtitle: String? = null,
        ): List<AutopilotStageLog> = list.mapIndexed { idx, s ->
            if (idx == index) s.copy(status = status, subtitle = subtitle ?: s.subtitle) else s
        }

        autopilotJob = viewModelScope.launch {
            var stages = mark(initialStages, 0, AutopilotStepStatus.ACTIVE)
            updateRunning(0, 6, stages, note = "Extracting real keyframes from your video…")
            proManager.recordAiPromptUsage()

            val context = getApplication<Application>()
            val sourceUri = Uri.parse(project.sourceUri)
            val analysisFrames = VideoMetadataHelper.extractTimelineFrames(
                context = context,
                uri = sourceUri,
                durationMs = project.metadata.durationMs,
                count = 6,
                maxDimension = 384,
            )
            val thumbFrames = VideoMetadataHelper.extractTimelineFrames(
                context = context,
                uri = sourceUri,
                durationMs = project.metadata.durationMs,
                count = 6,
                maxDimension = 720,
            )

            // Stage 1: Autonomous Planning & Topic Discovery
            learningEngine.recordAutopilotPrompt(prompt)
            val planOutcome = autopilotEngine.planAutonomousEdit(
                userPrompt = prompt,
                metadata = project.metadata,
                keyframes = analysisFrames,
                allowProFeatures = ent.isPro,
                learnedStyleHint = learnedProfile.value.adaptiveHintForAi,
            )
            val plan = when (planOutcome) {
                is AiOutcome.Success -> planOutcome.data
                is AiOutcome.Error -> {
                    SelfHealingEngine.recordRecovery(
                        context = context,
                        category = "Autopilot Recovery",
                        issue = planOutcome.message,
                        resolution = "Freed extracted keyframes & kept project intact",
                        autoFixed = true,
                    )
                    analysisFrames.forEach { if (!it.isRecycled) it.recycle() }
                    thumbFrames.forEach { if (!it.isRecycled) it.recycle() }
                    _autopilotState.value = AutopilotUiState.Failed(prompt, planOutcome.message)
                    return@launch
                }
            }

            stages = mark(
                stages,
                0,
                AutopilotStepStatus.DONE,
                "${plan.topics.size} topics • ${plan.targetPlatform.label} • ${plan.subtitleLanguage.label}",
            )
            stages = mark(stages, 1, AutopilotStepStatus.ACTIVE)
            updateRunning(
                activeIdx = 1,
                percent = 20,
                stages = stages,
                topics = plan.topics,
                note = plan.directorThinking,
                platformLabel = plan.targetPlatform.label,
            )

            // Stage 2: Auto-Cutting & Pacing
            var workingEdit = project.editState.copy(
                trimStartMs = plan.trimStartMs,
                trimEndMs = plan.trimEndMs,
                playbackSpeed = plan.playbackSpeed,
                fadeInMs = plan.fadeInMs,
                fadeOutMs = plan.fadeOutMs,
                segments = plan.segments,
                transform = plan.transform,
            )
            val cutSummary = "Trim ${(plan.trimEndMs - plan.trimStartMs) / 1000}s • ${"%.2f".format(plan.playbackSpeed)}x • ${plan.transform.aspectRatio.label}"
            stages = mark(stages, 1, AutopilotStepStatus.DONE, cutSummary)
            stages = mark(stages, 2, AutopilotStepStatus.ACTIVE)
            updateRunning(2, 32, stages, plan.topics, "Applying ${plan.lutPreset.displayName} + calibrating frame luminance…", plan.targetPlatform.label)

            // Stage 3: Cinema Color Grading (AI LUT + real pixel auto-exposure/WB polish)
            val midFrame = analysisFrames.getOrNull(analysisFrames.size / 2)
            val pixelAuto = AutoGradeEngine.analyzeAndGrade(midFrame, AutoGradeMode.BALANCED)
            val calibratedGrade = plan.colorGrade.copy(
                exposure = ((plan.colorGrade.exposure * 0.65f) + (pixelAuto.grade.exposure * 0.35f)).coerceIn(-0.6f, 0.6f),
                temperature = ((plan.colorGrade.temperature * 0.72f) + (pixelAuto.grade.temperature * 0.28f)).coerceIn(-0.6f, 0.6f),
                contrast = ((plan.colorGrade.contrast * 0.72f) + (pixelAuto.grade.contrast * 0.28f)).coerceIn(-0.5f, 0.7f),
            )
            workingEdit = workingEdit.copy(colorGrade = calibratedGrade)
            _lastAutoGradeSummary.value = "Autopilot: ${plan.lutPreset.displayName} + ${pixelAuto.colorCastNote}"
            stages = mark(stages, 2, AutopilotStepStatus.DONE, "${plan.lutPreset.displayName} • Auto WB calibrated")
            stages = mark(stages, 3, AutopilotStepStatus.ACTIVE)
            updateRunning(3, 45, stages, plan.topics, "Designing mix loudness & timestamped SFX cues…", plan.targetPlatform.label)

            // Stage 4: AI Sound Design
            val soundOutcome = aiExtras.designSoundPlan(
                moodDirective = plan.soundMoodDirective,
                metadata = project.metadata,
                keyframes = analysisFrames,
            )
            when (soundOutcome) {
                is AiOutcome.Success -> {
                    val sd = soundOutcome.data
                    workingEdit = workingEdit.copy(
                        audio = workingEdit.audio.copy(
                            mixPreset = sd.mixPreset,
                            volume = sd.recommendedVolume,
                            muted = false,
                        ),
                        soundCues = sd.cues,
                    )
                    _soundStrategyNote.value = sd.strategyNote
                    stages = mark(stages, 3, AutopilotStepStatus.DONE, "${sd.mixPreset.label} • ${sd.cues.size} cues")
                }
                is AiOutcome.Error -> {
                    workingEdit = workingEdit.copy(
                        audio = workingEdit.audio.copy(mixPreset = AudioMixPreset.CINEMA_PUNCH, volume = 1.12f, muted = false)
                    )
                    stages = mark(stages, 3, AutopilotStepStatus.DONE, "Cinema Punch mix calibrated")
                }
            }

            stages = mark(stages, 4, AutopilotStepStatus.ACTIVE)
            updateRunning(4, 58, stages, plan.topics, "Generating ${plan.subtitleLanguage.label} smart subtitles…", plan.targetPlatform.label)

            // Stage 5: AI Smart Subtitles
            val subOutcome = aiExtras.generateSmartSubtitles(
                language = plan.subtitleLanguage,
                style = OverlayStyle.HOOK_BOLD,
                density = SubtitleDensity.STANDARD,
                directive = plan.subtitleDirective,
                metadata = project.metadata,
                keyframes = analysisFrames,
            )
            when (subOutcome) {
                is AiOutcome.Success -> {
                    workingEdit = workingEdit.copy(overlays = subOutcome.data)
                    stages = mark(stages, 4, AutopilotStepStatus.DONE, "${subOutcome.data.size} ${plan.subtitleLanguage.label} subtitles")
                }
                is AiOutcome.Error -> {
                    stages = mark(stages, 4, AutopilotStepStatus.SKIPPED, "Skipped (add subtitles anytime)")
                }
            }

            // Persist all AI edits onto the active project right away
            val userMsg = PromptChatMessage(role = "user", text = "Autopilot: $prompt")
            val assistantMsg = PromptChatMessage(
                role = "assistant",
                text = plan.executiveSummary,
                reasoning = plan.directorThinking,
                appliedSummary = plan.editDecisions,
            )
            val updatedProject = project.copy(
                title = plan.projectTitle,
                editState = workingEdit,
                chatHistory = project.chatHistory + userMsg + assistantMsg,
                updatedAtMs = System.currentTimeMillis(),
            )
            pushUndoSnapshot(project.editState)
            _activeProject.value = updatedProject
            persistProject(updatedProject)

            stages = mark(stages, 5, AutopilotStepStatus.ACTIVE)
            updateRunning(5, 70, stages, plan.topics, "Designing high-CTR cover art & compositing JPEG…", plan.targetPlatform.label)

            // Stage 6: AI Thumbnail Studio Render
            val isVertical = plan.targetPlatform.aspectRatio == com.example.data.model.AspectRatioPreset.RATIO_9_16 ||
                plan.targetPlatform.aspectRatio == com.example.data.model.AspectRatioPreset.RATIO_4_5
            _thumbnailFrames.value = thumbFrames
            _thumbnailVertical.value = isVertical
            val thumbOutcome = aiExtras.generateThumbnailConcepts(plan.projectTitle, thumbFrames)
            val chosenConcept = when (thumbOutcome) {
                is AiOutcome.Success -> {
                    _thumbnailConcepts.value = thumbOutcome.data
                    thumbOutcome.data.maxByOrNull { it.predictedCtr } ?: thumbOutcome.data.first()
                }
                is AiOutcome.Error -> ThumbnailConcept(
                    headline = plan.projectTitle.uppercase().take(20),
                    subheadline = plan.targetPlatform.label,
                    badgeText = if (ent.isPro) "4K" else "HD",
                    frameIndex = (thumbFrames.size / 2).coerceAtLeast(0),
                    accentHex = "#00E5FF",
                    predictedCtr = 82,
                    rationale = "Auto-generated cover frame.",
                    template = ThumbnailTemplate.YOUTUBE_BOLD,
                )
            }
            _selectedThumbnailId.value = chosenConcept.id
            val thumbBitmap = ThumbnailRenderer.renderThumbnail(
                context = context,
                sourceFrame = thumbFrames.getOrNull(chosenConcept.frameIndex.coerceIn(0, (thumbFrames.size - 1).coerceAtLeast(0))),
                concept = chosenConcept,
                grade = calibratedGrade,
                vertical = isVertical,
            )
            _renderedThumbnail.value = thumbBitmap
            analysisFrames.forEach { if (!it.isRecycled) it.recycle() }

            stages = mark(stages, 5, AutopilotStepStatus.DONE, "\"${chosenConcept.headline}\" • ${chosenConcept.predictedCtr}% CTR")
            stages = mark(stages, 6, AutopilotStepStatus.ACTIVE, "Rendering ${plan.targetPlatform.label}…")
            updateRunning(6, 76, stages, plan.topics, "Encoding final MP4 master with Media3…", plan.targetPlatform.label)

            // Stage 7: Real Final MP4 Rendering
            val exportOpts = ExportOptions(
                resolution = plan.targetPlatform.resolution,
                codec = plan.targetPlatform.codec,
                quality = plan.targetPlatform.quality,
                includeWatermark = ent.watermarkEnabled && !ent.isPro,
            )
            var renderedRecord: ExportRecord? = null
            var exportError: String? = null
            exporter.exportProject(updatedProject, exportOpts, exportTag = "Autopilot ${plan.targetPlatform.label}").collect { event ->
                when (event) {
                    is ExportProgressEvent.Running -> {
                        val overall = 76 + (event.percent * 24 / 100)
                        stages = mark(stages, 6, AutopilotStepStatus.ACTIVE, "${plan.targetPlatform.label} • ${event.percent}%")
                        updateRunning(6, overall, stages, plan.topics, "Encoding video & calibrated audio…", plan.targetPlatform.label)
                    }
                    is ExportProgressEvent.Completed -> {
                        repository.saveExport(event.record)
                        renderedRecord = event.record
                    }
                    is ExportProgressEvent.Failed -> {
                        exportError = event.message
                    }
                }
            }

            stages = if (renderedRecord != null) {
                val rec = renderedRecord!!
                mark(stages, 6, AutopilotStepStatus.DONE, "${rec.width}×${rec.height} • ${rec.codecLabel}")
            } else {
                mark(stages, 6, AutopilotStepStatus.SKIPPED, exportError ?: "Render skipped")
            }

            _autopilotState.value = AutopilotUiState.Completed(
                projectTitle = plan.projectTitle,
                prompt = prompt,
                executiveSummary = plan.executiveSummary,
                directorThinking = plan.directorThinking,
                topics = plan.topics,
                decisions = plan.editDecisions,
                stages = stages,
                exportRecord = renderedRecord,
                renderedThumbnail = thumbBitmap,
                targetPlatformLabel = plan.targetPlatform.label,
            )
            _toastMessage.emit(
                if (renderedRecord != null) "Autopilot master ready: ${plan.projectTitle}!"
                else "Autopilot edits applied to ${plan.projectTitle}!"
            )
        }
    }

    private fun persistProject(project: VideoProject) {
        viewModelScope.launch {
            repository.saveProject(project)
        }
    }

    override fun onCleared() {
        super.onCleared()
        autopilotJob?.cancel()
        exporter.cancelActiveExport()
    }
}

