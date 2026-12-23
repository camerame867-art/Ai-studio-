package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AnalysisMarker
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ColorGradeState
import com.example.data.model.CutSegment
import com.example.data.model.LutPreset
import com.example.data.model.OverlayPosition
import com.example.data.model.OverlayStyle
import com.example.data.model.PromptChatMessage
import com.example.data.model.TextOverlayItem
import com.example.data.model.TransformState
import com.example.data.model.VideoAnalysisReport
import com.example.data.model.VideoEditState
import com.example.data.model.VideoMetadataInfo
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "CutmindAiEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiOutcome<out T> {
    data class Success<T>(val data: T) : AiOutcome<T>
    data class Error(val message: String) : AiOutcome<Nothing>
}

data class AiEditPlanResult(
    val assistantMessage: String,
    val directorReasoning: String,
    val updatedEditState: VideoEditState,
    val appliedChanges: List<String>,
    val analysis: VideoAnalysisReport?,
)

class CutmindAiEngine {

    private val directorSystemInstruction: Content = content {
        text(
            """
            You are Cutmind AI, an Academy-level film editor, senior DI colorist, sound designer, and viral pacing strategist.
            You inspect real keyframes sampled from the user's video plus technical metadata and the current edit state.
            Think carefully like a master editor before making decisions:
            - Analyze lighting, exposure, contrast ratio, color cast, subject framing, visual rhythm, and hook strength.
            - Return ONLY valid JSON matching the exact schema.
            - Only modify parameters that serve the user's prompt or genuinely elevate the footage. Preserve unmodified fields from the current edit state unless the prompt requests a reset or replacement.
            - Timestamps (trimStartMs, trimEndMs, startMs, endMs, timestampMs) MUST stay within [0, durationMs].
            - Keep playbackSpeed between 0.25 and 4.0, zoomScale between 1.0 and 2.5, volume between 0.0 and 1.5, color adjustments between -1.0 and 1.0, and RGB gains between 0.5 and 1.5.
            - Write concise, sharp, actionable director reasoning explaining WHY each edit was chosen.
            """.trimIndent()
        )
    }

    private val overlaySchema = Schema.obj(
        properties = mapOf(
            "text" to Schema.string(description = "Title or caption text to render over the video"),
            "startMs" to Schema.integer(description = "Overlay start timestamp in milliseconds"),
            "endMs" to Schema.integer(description = "Overlay end timestamp in milliseconds"),
            "position" to Schema.enumeration(OverlayPosition.entries.map { it.name }),
            "style" to Schema.enumeration(OverlayStyle.entries.map { it.name }),
            "colorHex" to Schema.string(description = "Hex color like #FFFFFF or #FFB020"),
        )
    )

    private val segmentSchema = Schema.obj(
        properties = mapOf(
            "startMs" to Schema.integer(description = "Segment start ms"),
            "endMs" to Schema.integer(description = "Segment end ms"),
            "label" to Schema.string(description = "Short segment title e.g. Opening Hook"),
            "reason" to Schema.string(description = "Why this cut improves pacing or storytelling"),
            "enabled" to Schema.boolean(description = "True to keep segment, false to mark as trim candidate"),
        )
    )

    private val markerSchema = Schema.obj(
        properties = mapOf(
            "timestampMs" to Schema.integer(description = "Exact ms timestamp referencing a key moment"),
            "category" to Schema.string(description = "Category: Hook, Lighting, Framing, Pacing, Color, or Audio"),
            "note" to Schema.string(description = "Specific director note at this timestamp"),
        )
    )

    private val editPlanSchema = Schema.obj(
        properties = mapOf(
            "assistantMessage" to Schema.string(description = "Concise pro summary of what you edited and analyzed"),
            "directorReasoning" to Schema.string(description = "Step-by-step editor thinking and creative rationale"),
            "appliedChanges" to Schema.array(
                items = Schema.string(),
                description = "Short crisp labels listing each change made, e.g. 'LUT: Kodak 2383'"
            ),
            "trimStartMs" to Schema.integer(description = "Start trim in milliseconds"),
            "trimEndMs" to Schema.integer(description = "End trim in milliseconds"),
            "playbackSpeed" to Schema.double(description = "Speed multiplier from 0.25 to 4.0"),
            "brightness" to Schema.double(description = "Brightness offset -1.0 to 1.0"),
            "contrast" to Schema.double(description = "Contrast offset -1.0 to 1.0"),
            "saturation" to Schema.double(description = "Saturation offset -1.0 to 1.0"),
            "exposure" to Schema.double(description = "Exposure offset -1.0 to 1.0"),
            "temperature" to Schema.double(description = "Temperature offset -1.0 (cool) to 1.0 (warm)"),
            "tint" to Schema.double(description = "Tint offset -1.0 (green) to 1.0 (magenta)"),
            "fade" to Schema.double(description = "Matte lifted blacks film fade 0.0 to 0.4"),
            "vignette" to Schema.double(description = "Cinema edge darkening vignette 0.0 to 1.0"),
            "fadeInMs" to Schema.integer(description = "Smooth fade from black at start (0 to 2000 ms)"),
            "fadeOutMs" to Schema.integer(description = "Smooth fade to black at end (0 to 2000 ms)"),
            "redGain" to Schema.double(description = "Red channel multiplier 0.5 to 1.5"),
            "greenGain" to Schema.double(description = "Green channel multiplier 0.5 to 1.5"),
            "blueGain" to Schema.double(description = "Blue channel multiplier 0.5 to 1.5"),
            "lutPreset" to Schema.enumeration(LutPreset.entries.map { it.name }),
            "aspectRatio" to Schema.enumeration(AspectRatioPreset.entries.map { it.name }),
            "rotationDegrees" to Schema.integer(description = "0, 90, 180, or 270"),
            "zoomScale" to Schema.double(description = "Crop zoom factor from 1.0 to 2.5"),
            "flipHorizontal" to Schema.boolean(description = "Mirror video horizontally"),
            "volume" to Schema.double(description = "Audio gain from 0.0 to 1.5"),
            "muted" to Schema.boolean(description = "True to remove audio"),
            "replaceOverlays" to Schema.boolean(description = "True if overlays array replaces existing overlays"),
            "overlays" to Schema.array(items = overlaySchema, description = "Text titles or captions"),
            "segments" to Schema.array(items = segmentSchema, description = "Proposed edit breakdown segments"),
            "includeAnalysis" to Schema.boolean(description = "True if analysis report is populated"),
            "summary" to Schema.string(description = "High-level video critique summary"),
            "pacingScore" to Schema.integer(description = "0-100 score"),
            "lightingScore" to Schema.integer(description = "0-100 score"),
            "framingScore" to Schema.integer(description = "0-100 score"),
            "hookScore" to Schema.integer(description = "0-100 score"),
            "colorCritique" to Schema.string(description = "Technical color balance critique"),
            "audioStrategy" to Schema.string(description = "Recommended audio mix, EQ, or music strategy"),
            "markers" to Schema.array(items = markerSchema, description = "Timestamped director markers"),
            "suggestedPrompts" to Schema.array(
                items = Schema.string(),
                description = "3-4 follow-up pro editing prompts the user can run next"
            ),
        )
    )

    private val analysisOnlySchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(),
            "pacingScore" to Schema.integer(),
            "lightingScore" to Schema.integer(),
            "framingScore" to Schema.integer(),
            "hookScore" to Schema.integer(),
            "colorCritique" to Schema.string(),
            "audioStrategy" to Schema.string(),
            "directorThinking" to Schema.string(),
            "markers" to Schema.array(items = markerSchema),
            "suggestedPrompts" to Schema.array(items = Schema.string()),
        )
    )

    private val captionsSchema = Schema.obj(
        properties = mapOf(
            "directorNote" to Schema.string(),
            "overlays" to Schema.array(items = overlaySchema),
        )
    )

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 8192,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = directorSystemInstruction,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryEditModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, editPlanSchema, 8192)
    }
    private val fallbackEditModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, editPlanSchema, 8192)
    }

    private val primaryAnalysisModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, analysisOnlySchema, 6144)
    }
    private val fallbackAnalysisModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, analysisOnlySchema, 6144)
    }

    private val primaryCaptionModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, captionsSchema, 4096)
    }
    private val fallbackCaptionModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, captionsSchema, 4096)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun streamWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content,
    ): String {
        suspend fun runStream(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) {
                    sb.append(text)
                }
            }
            return sb.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallback) }
    }

    suspend fun executeEditPrompt(
        userPrompt: String,
        metadata: VideoMetadataInfo,
        currentEdit: VideoEditState,
        keyframes: List<Bitmap>,
        recentHistory: List<PromptChatMessage>,
    ): AiOutcome<AiEditPlanResult> {
        return try {
            val durationMs = metadata.durationMs.coerceAtLeast(1000L)
            val contextPrompt = buildString {
                appendLine("USER EDITING PROMPT: \"$userPrompt\"")
                appendLine()
                appendLine("VIDEO SPECS:")
                appendLine("- durationMs: $durationMs")
                appendLine("- resolution: ${metadata.displayWidth}x${metadata.displayHeight}")
                appendLine("- mimeType: ${metadata.mimeType}")
                appendLine("- bitrateKbps: ${metadata.bitrateBps / 1000}")
                appendLine()
                appendLine("CURRENT EDIT STATE:")
                appendLine("- trimStartMs: ${currentEdit.trimStartMs}, trimEndMs: ${if (currentEdit.trimEndMs > 0) currentEdit.trimEndMs else durationMs}")
                appendLine("- playbackSpeed: ${currentEdit.playbackSpeed}")
                appendLine("- lutPreset: ${currentEdit.colorGrade.lutPreset.name}")
                appendLine("- color: brightness=${currentEdit.colorGrade.brightness}, contrast=${currentEdit.colorGrade.contrast}, saturation=${currentEdit.colorGrade.saturation}, exposure=${currentEdit.colorGrade.exposure}, temperature=${currentEdit.colorGrade.temperature}, tint=${currentEdit.colorGrade.tint}, rgb=(${currentEdit.colorGrade.redGain}, ${currentEdit.colorGrade.greenGain}, ${currentEdit.colorGrade.blueGain})")
                appendLine("- transform: aspectRatio=${currentEdit.transform.aspectRatio.name}, rotation=${currentEdit.transform.rotationDegrees}, zoom=${currentEdit.transform.zoomScale}, flipH=${currentEdit.transform.flipHorizontal}")
                appendLine("- audio: volume=${currentEdit.audio.volume}, muted=${currentEdit.audio.muted}")
                appendLine("- overlaysCount: ${currentEdit.overlays.size}")
                if (recentHistory.isNotEmpty()) {
                    appendLine()
                    appendLine("RECENT EDIT CONVERSATION:")
                    recentHistory.takeLast(4).forEach { msg ->
                        appendLine("${msg.role.uppercase()}: ${msg.text}")
                    }
                }
                appendLine()
                appendLine("Below are ${keyframes.size} evenly spaced keyframes from the actual video (from 0ms to ${durationMs}ms). Inspect them closely and execute the user's editing request with pro-grade precision. Populate full analysis too if helpful.")
            }

            val reqContent = content {
                text(contextPrompt)
                keyframes.forEachIndexed { idx, bmp ->
                    val frameMs = if (keyframes.size <= 1) 0L else (durationMs * idx / (keyframes.size - 1))
                    text("Keyframe at ${frameMs}ms:")
                    image(bmp)
                }
            }

            val rawJson = streamWithFallback(primaryEditModel, fallbackEditModel, reqContent)
            if (rawJson.isBlank()) {
                return AiOutcome.Error("AI Director returned an empty plan. Please try again.")
            }

            val parsed = parseEditPlan(rawJson, currentEdit, durationMs)
            AiOutcome.Success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI edit prompt timed out", e)
            AiOutcome.Error("AI analysis timed out. Please try a shorter prompt or retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI edit prompt failed", e)
            AiOutcome.Error(e.localizedMessage ?: "AI edit request failed.")
        }
    }

    suspend fun analyzeVideo(
        metadata: VideoMetadataInfo,
        currentEdit: VideoEditState,
        keyframes: List<Bitmap>,
    ): AiOutcome<VideoAnalysisReport> {
        return try {
            val durationMs = metadata.durationMs.coerceAtLeast(1000L)
            val promptText = buildString {
                appendLine("Perform a deep professional film editor & colorist audit of this video.")
                appendLine("Specs: durationMs=$durationMs, ${metadata.displayWidth}x${metadata.displayHeight}, currentLUT=${currentEdit.colorGrade.lutPreset.name}, speed=${currentEdit.playbackSpeed}x.")
                appendLine("Score pacing, lighting, framing, and opening hook (0-100). Provide timestamped director markers referencing the visible keyframes, color critique, audio strategy, detailed editor thinking, and 4 actionable one-tap prompts.")
            }
            val reqContent = content {
                text(promptText)
                keyframes.forEachIndexed { idx, bmp ->
                    val frameMs = if (keyframes.size <= 1) 0L else (durationMs * idx / (keyframes.size - 1))
                    text("Frame ${idx + 1} at ${frameMs}ms:")
                    image(bmp)
                }
            }

            val rawJson = streamWithFallback(primaryAnalysisModel, fallbackAnalysisModel, reqContent)
            if (rawJson.isBlank()) {
                return AiOutcome.Error("Analysis returned an empty response.")
            }
            val json = JSONObject(rawJson)
            AiOutcome.Success(parseAnalysisObject(json, durationMs))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Video analysis timed out", e)
            AiOutcome.Error("Video analysis timed out. Please retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Video analysis failed", e)
            AiOutcome.Error(e.localizedMessage ?: "Video analysis failed.")
        }
    }

    suspend fun generateVisualCaptions(
        styleDirective: String,
        metadata: VideoMetadataInfo,
        keyframes: List<Bitmap>,
    ): AiOutcome<List<TextOverlayItem>> {
        return try {
            val durationMs = metadata.durationMs.coerceAtLeast(1000L)
            val promptText = buildString {
                appendLine("Write compelling, frame-accurate visual title cards or storytelling captions for this video based on what you actually SEE in the keyframes.")
                appendLine("Directive: \"$styleDirective\"")
                appendLine("Video duration: ${durationMs}ms. Create 2 to 5 punchy, well-timed overlays strictly within [0, $durationMs].")
            }
            val reqContent = content {
                text(promptText)
                keyframes.forEachIndexed { idx, bmp ->
                    val frameMs = if (keyframes.size <= 1) 0L else (durationMs * idx / (keyframes.size - 1))
                    text("Frame at ${frameMs}ms:")
                    image(bmp)
                }
            }
            val rawJson = streamWithFallback(primaryCaptionModel, fallbackCaptionModel, reqContent)
            if (rawJson.isBlank()) {
                return AiOutcome.Error("Caption generator returned empty output.")
            }
            val json = JSONObject(rawJson)
            val overlays = parseOverlays(json.optJSONArray("overlays"), durationMs)
            if (overlays.isEmpty()) {
                AiOutcome.Error("No captions were generated. Try another directive.")
            } else {
                AiOutcome.Success(overlays)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Caption generation timed out", e)
            AiOutcome.Error("Caption generation timed out. Please retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Caption generation failed", e)
            AiOutcome.Error(e.localizedMessage ?: "Caption generation failed.")
        }
    }

    private fun parseEditPlan(
        rawJson: String,
        fallbackState: VideoEditState,
        durationMs: Long,
    ): AiEditPlanResult {
        val json = JSONObject(rawJson)
        val trimStart = json.optLong("trimStartMs", fallbackState.trimStartMs)
            .coerceIn(0L, (durationMs - 500L).coerceAtLeast(0L))
        val rawEnd = json.optLong("trimEndMs", if (fallbackState.trimEndMs > 0L) fallbackState.trimEndMs else durationMs)
        val trimEnd = rawEnd.coerceIn((trimStart + 500L).coerceAtMost(durationMs), durationMs)

        val rawRot = json.optInt("rotationDegrees", fallbackState.transform.rotationDegrees)
        val snappedRot = (((rawRot % 360) + 360) % 360).let {
            when {
                it < 45 || it >= 315 -> 0
                it < 135 -> 90
                it < 225 -> 180
                else -> 270
            }
        }

        val replaceOverlays = json.optBoolean("replaceOverlays", false)
        val newOverlays = parseOverlays(json.optJSONArray("overlays"), durationMs)
        val finalOverlays = when {
            replaceOverlays -> newOverlays
            newOverlays.isNotEmpty() -> fallbackState.overlays + newOverlays
            else -> fallbackState.overlays
        }

        val segmentsArr = json.optJSONArray("segments")
        val segments = if (segmentsArr != null && segmentsArr.length() > 0) {
            buildList {
                for (i in 0 until segmentsArr.length()) {
                    val s = segmentsArr.optJSONObject(i) ?: continue
                    val start = s.optLong("startMs", 0L).coerceIn(0L, durationMs)
                    val end = s.optLong("endMs", durationMs).coerceIn(start, durationMs)
                    add(
                        CutSegment(
                            startMs = start,
                            endMs = end,
                            label = s.optString("label", "Segment ${i + 1}"),
                            reason = s.optString("reason", ""),
                            enabled = s.optBoolean("enabled", true),
                        )
                    )
                }
            }
        } else fallbackState.segments

        val colorGrade = ColorGradeState(
            brightness = json.optDouble("brightness", fallbackState.colorGrade.brightness.toDouble()).toFloat().coerceIn(-1f, 1f),
            contrast = json.optDouble("contrast", fallbackState.colorGrade.contrast.toDouble()).toFloat().coerceIn(-1f, 1f),
            saturation = json.optDouble("saturation", fallbackState.colorGrade.saturation.toDouble()).toFloat().coerceIn(-1f, 1f),
            exposure = json.optDouble("exposure", fallbackState.colorGrade.exposure.toDouble()).toFloat().coerceIn(-1f, 1f),
            temperature = json.optDouble("temperature", fallbackState.colorGrade.temperature.toDouble()).toFloat().coerceIn(-1f, 1f),
            tint = json.optDouble("tint", fallbackState.colorGrade.tint.toDouble()).toFloat().coerceIn(-1f, 1f),
            fade = json.optDouble("fade", fallbackState.colorGrade.fade.toDouble()).toFloat().coerceIn(0f, 0.4f),
            vignette = json.optDouble("vignette", fallbackState.colorGrade.vignette.toDouble()).toFloat().coerceIn(0f, 1f),
            redGain = json.optDouble("redGain", fallbackState.colorGrade.redGain.toDouble()).toFloat().coerceIn(0.5f, 1.5f),
            greenGain = json.optDouble("greenGain", fallbackState.colorGrade.greenGain.toDouble()).toFloat().coerceIn(0.5f, 1.5f),
            blueGain = json.optDouble("blueGain", fallbackState.colorGrade.blueGain.toDouble()).toFloat().coerceIn(0.5f, 1.5f),
            lutPreset = runCatching { LutPreset.valueOf(json.optString("lutPreset")) }
                .getOrDefault(fallbackState.colorGrade.lutPreset),
        )

        val transform = TransformState(
            aspectRatio = runCatching { AspectRatioPreset.valueOf(json.optString("aspectRatio")) }
                .getOrDefault(fallbackState.transform.aspectRatio),
            rotationDegrees = snappedRot,
            zoomScale = json.optDouble("zoomScale", fallbackState.transform.zoomScale.toDouble()).toFloat().coerceIn(1f, 2.5f),
            flipHorizontal = json.optBoolean("flipHorizontal", fallbackState.transform.flipHorizontal),
        )

        val updatedState = VideoEditState(
            trimStartMs = trimStart,
            trimEndMs = trimEnd,
            playbackSpeed = json.optDouble("playbackSpeed", fallbackState.playbackSpeed.toDouble()).toFloat().coerceIn(0.25f, 4.0f),
            fadeInMs = json.optLong("fadeInMs", fallbackState.fadeInMs).coerceIn(0L, 2500L),
            fadeOutMs = json.optLong("fadeOutMs", fallbackState.fadeOutMs).coerceIn(0L, 2500L),
            colorGrade = colorGrade,
            transform = transform,
            audio = fallbackState.audio.copy(
                volume = json.optDouble("volume", fallbackState.audio.volume.toDouble()).toFloat().coerceIn(0f, 1.5f),
                muted = json.optBoolean("muted", fallbackState.audio.muted),
            ),
            overlays = finalOverlays,
            segments = segments,
        )

        val changesArr = json.optJSONArray("appliedChanges") ?: JSONArray()
        val appliedChanges = (0 until changesArr.length()).mapNotNull {
            changesArr.optString(it).takeIf { s -> s.isNotBlank() }
        }

        val includeAnalysis = json.optBoolean("includeAnalysis", false)
        val analysis = if (includeAnalysis || json.optString("summary").isNotBlank()) {
            parseAnalysisObject(json, durationMs)
        } else null

        return AiEditPlanResult(
            assistantMessage = json.optString("assistantMessage", "Applied AI edit plan."),
            directorReasoning = json.optString("directorReasoning", ""),
            updatedEditState = updatedState,
            appliedChanges = appliedChanges,
            analysis = analysis,
        )
    }

    private fun parseOverlays(arr: JSONArray?, durationMs: Long): List<TextOverlayItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val text = o.optString("text").trim()
                if (text.isEmpty()) continue
                val start = o.optLong("startMs", 0L).coerceIn(0L, durationMs)
                val end = o.optLong("endMs", (start + 3000L).coerceAtMost(durationMs))
                    .coerceIn((start + 400L).coerceAtMost(durationMs), durationMs)
                val hex = o.optString("colorHex", "#FFFFFF").let {
                    if (Regex("^#[0-9A-Fa-f]{6}$").matches(it)) it else "#FFFFFF"
                }
                add(
                    TextOverlayItem(
                        text = text,
                        startMs = start,
                        endMs = end,
                        position = runCatching { OverlayPosition.valueOf(o.optString("position")) }
                            .getOrDefault(OverlayPosition.LOWER_THIRD),
                        style = runCatching { OverlayStyle.valueOf(o.optString("style")) }
                            .getOrDefault(OverlayStyle.SUBTITLE),
                        colorHex = hex,
                    )
                )
            }
        }
    }

    private fun parseAnalysisObject(json: JSONObject, durationMs: Long): VideoAnalysisReport {
        val markersArr = json.optJSONArray("markers") ?: JSONArray()
        val markers = buildList {
            for (i in 0 until markersArr.length()) {
                val m = markersArr.optJSONObject(i) ?: continue
                val note = m.optString("note").trim()
                if (note.isEmpty()) continue
                add(
                    AnalysisMarker(
                        timestampMs = m.optLong("timestampMs", 0L).coerceIn(0L, durationMs),
                        category = m.optString("category", "Note"),
                        note = note,
                    )
                )
            }
        }
        val promptsArr = json.optJSONArray("suggestedPrompts") ?: JSONArray()
        val prompts = (0 until promptsArr.length()).mapNotNull {
            promptsArr.optString(it).takeIf { s -> s.isNotBlank() }
        }
        return VideoAnalysisReport(
            summary = json.optString("summary", "Analysis completed."),
            pacingScore = json.optInt("pacingScore", 76).coerceIn(0, 100),
            lightingScore = json.optInt("lightingScore", 74).coerceIn(0, 100),
            framingScore = json.optInt("framingScore", 78).coerceIn(0, 100),
            hookScore = json.optInt("hookScore", 70).coerceIn(0, 100),
            colorCritique = json.optString("colorCritique", ""),
            audioStrategy = json.optString("audioStrategy", ""),
            directorThinking = json.optString("directorThinking", json.optString("directorReasoning", "")),
            markers = markers,
            suggestedPrompts = prompts,
        )
    }
}
