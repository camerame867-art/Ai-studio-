package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ColorGradeState
import com.example.data.model.CutSegment
import com.example.data.model.LutPreset
import com.example.data.model.PlatformExportPreset
import com.example.data.model.SubtitleLanguage
import com.example.data.model.TransformState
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

private const val TAG_AUTO = "CutmindAutopilot"
private const val AUTO_PRIMARY_MODEL = "gemini-4-hydrogen"
private const val AUTO_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val AUTO_PRIMARY_TIMEOUT_MS = 32_000L
private const val AUTO_FALLBACK_TIMEOUT_MS = 42_000L

data class VideoTopicChapter(
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val importanceScore: Int,
    val note: String,
)

data class AutopilotMasterPlan(
    val projectTitle: String,
    val executiveSummary: String,
    val directorThinking: String,
    val topics: List<VideoTopicChapter>,
    val segments: List<CutSegment>,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val playbackSpeed: Float,
    val fadeInMs: Long,
    val fadeOutMs: Long,
    val lutPreset: LutPreset,
    val colorGrade: ColorGradeState,
    val transform: TransformState,
    val targetPlatform: PlatformExportPreset,
    val subtitleLanguage: SubtitleLanguage,
    val soundMoodDirective: String,
    val subtitleDirective: String,
    val editDecisions: List<String>,
)

/**
 * Autonomous One-Prompt Showrunner & Post-Production Brain.
 * From a single natural-language prompt and sampled real video frames, it discovers
 * topics/chapters, selects winning cuts, configures cinema color, pacing, framing,
 * subtitle language, sound mood, and optimal delivery platform automatically.
 */
class CutmindAutopilotEngine {

    private val systemPrompt: Content = content {
        text(
            """
            You are Cutmind Autopilot, an autonomous Academy-Award-winning film director, story producer, editor, colorist, and sound supervisor.
            The user gave ONE prompt and expects ZERO manual work: you must think, discover topics/chapters in the video, decide the strongest cuts and pacing, pick a cinema color look, select the best delivery platform, choose subtitle language matching the user's prompt, and plan sound design & captions.
            Respond ONLY with valid JSON matching the exact requested schema. Keep all timestamps strictly within [0, durationMs].
            """.trimIndent()
        )
    }

    private val masterPlanSchema = Schema.obj(
        properties = mapOf(
            "projectTitle" to Schema.string(description = "Clean catchy 2-5 word title for the finished video"),
            "executiveSummary" to Schema.string(description = "1-2 sentence summary of the finished edit"),
            "directorThinking" to Schema.string(description = "Concise thinking trace explaining story structure, hook choice, color mood, and pacing"),
            "targetPlatform" to Schema.enumeration(PlatformExportPreset.entries.map { it.name }),
            "subtitleLanguage" to Schema.enumeration(SubtitleLanguage.entries.map { it.name }),
            "soundMoodDirective" to Schema.string(description = "Specific sound design direction for the AI Sound Designer"),
            "subtitleDirective" to Schema.string(description = "Tone and storytelling angle for smart subtitles"),
            "trimStartMs" to Schema.integer(),
            "trimEndMs" to Schema.integer(),
            "playbackSpeed" to Schema.double(),
            "fadeInMs" to Schema.integer(),
            "fadeOutMs" to Schema.integer(),
            "lutPreset" to Schema.enumeration(LutPreset.entries.map { it.name }),
            "aspectRatio" to Schema.enumeration(AspectRatioPreset.entries.map { it.name }),
            "exposure" to Schema.double(),
            "contrast" to Schema.double(),
            "saturation" to Schema.double(),
            "temperature" to Schema.double(),
            "tint" to Schema.double(),
            "fade" to Schema.double(),
            "vignette" to Schema.double(),
            "editDecisions" to Schema.array(items = Schema.string()),
            "topics" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short topic/chapter heading discovered in the footage"),
                        "startMs" to Schema.integer(),
                        "endMs" to Schema.integer(),
                        "importanceScore" to Schema.integer(description = "1 to 100 highlight value"),
                        "note" to Schema.string(description = "Why this moment matters"),
                    )
                )
            ),
            "segments" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer(),
                        "endMs" to Schema.integer(),
                        "label" to Schema.string(),
                        "enabled" to Schema.boolean(),
                    )
                )
            ),
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = masterPlanSchema
                maxOutputTokens = 6144
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val m = e.message.orEmpty().lowercase()
            if ("app check" in m || Regex("\\b(?:400|401|403)\\b").containsMatchIn(m)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(m) ||
                listOf("unavailable", "overloaded", "quota", "rate limit", "deadline exceeded").any { it in m }
        }
        return false
    }

    private suspend fun streamPlan(content: Content): String {
        suspend fun run(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(content).collect { chunk ->
                val t = chunk.text
                if (!t.isNullOrEmpty()) sb.append(t)
            }
            return sb.toString()
        }

        val primary = buildModel(AUTO_PRIMARY_MODEL, ThinkingLevel.LOW)
        try {
            return withTimeout(AUTO_PRIMARY_TIMEOUT_MS) { run(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG_AUTO, "Primary timed out; failing over to $AUTO_FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG_AUTO, "Primary transient failure; failing over to $AUTO_FALLBACK_MODEL", e)
        }
        val fallback = buildModel(AUTO_FALLBACK_MODEL, ThinkingLevel.MINIMAL)
        return withTimeout(AUTO_FALLBACK_TIMEOUT_MS) { run(fallback) }
    }

    suspend fun planAutonomousEdit(
        userPrompt: String,
        metadata: VideoMetadataInfo,
        keyframes: List<Bitmap>,
        allowProFeatures: Boolean,
        learnedStyleHint: String = "",
    ): AiOutcome<AutopilotMasterPlan> = try {
        val durationMs = metadata.durationMs.coerceAtLeast(1000L)
        val lutConstraint = if (allowProFeatures) {
            "Any lutPreset including Pro LUTs (ARRI_LOG_C, FUJI_ETERNA, MOODY_TEAL, VINTAGE_70S, HIGH_KEY_CLEAN)"
        } else {
            "Only FREE LUTs: NONE, TEAL_ORANGE, KODAK_2383, NOIR_BW, CYBER_NEON, GOLDEN_HOUR, MATTE_FILM, COOL_CINEMA, VIVID_POP, BLEACH_BYPASS"
        }
        val platformConstraint = if (allowProFeatures) {
            "Any PlatformExportPreset (prefer YOUTUBE_4K or CINEMA_SCOPE for cinema, INSTAGRAM_REELS/TIKTOK_VERTICAL/SHORTS_VERTICAL for vertical social)"
        } else {
            "ONLY FREE presets: YOUTUBE_HD, INSTAGRAM_REELS, TIKTOK_VERTICAL, SHORTS_VERTICAL, IG_FEED_PORTRAIT, SQUARE_SOCIAL"
        }
        val personalContext = if (learnedStyleHint.isNotBlank()) {
            "\nUSER LEARNED TASTE (soft preference unless prompt asks otherwise): $learnedStyleHint\n"
        } else ""

        val req = content {
            text(
                """
                USER ONE-PROMPT BRIEF: "$userPrompt"$personalContext
                
                Video specs: duration=${durationMs}ms, dimensions=${metadata.displayWidth}x${metadata.displayHeight}.
                Allowed LUTs: $lutConstraint
                Allowed Export Platforms: $platformConstraint
                
                Tasks (all mandatory):
                1. Identify 3 to 5 clear topics/chapters visible across the footage with timestamps and importanceScore (1-100).
                2. Decide smart edit segments (marking strong hook/climax segments enabled=true and weak filler enabled=false if any).
                3. Pick optimal trimStartMs/trimEndMs (at least 1000ms long), playbackSpeed (0.6-1.5), fadeInMs (250-750), fadeOutMs (350-900).
                4. Pick cinema LUT + color adjustments (exposure -0.5..0.5, contrast -0.3..0.6, saturation -0.8..0.6, temperature -0.5..0.5, tint -0.3..0.3, fade 0..0.18, vignette 0.08..0.48).
                5. Choose targetPlatform and matching aspectRatio (e.g. 9:16 for Reels/Shorts/TikTok, 16:9 for YouTube).
                6. Auto-detect subtitleLanguage matching the user's prompt language (use HINGLISH if user mixes Hindi+English in Roman letters, HINDI for Devanagari, else ENGLISH/matching language).
                7. Provide concise soundMoodDirective, subtitleDirective, and 4-6 bullet editDecisions explaining what Cutmind autonomously did.
                """.trimIndent()
            )
            keyframes.forEachIndexed { idx, bmp ->
                val ms = if (keyframes.size <= 1) 0L else (durationMs * idx / (keyframes.size - 1))
                text("Keyframe at ${ms}ms:")
                image(bmp)
            }
        }

        val raw = streamPlan(req)
        val json = JSONObject(raw)

        val trimStart = json.optLong("trimStartMs", 0L).coerceIn(0L, (durationMs - 800L).coerceAtLeast(0L))
        val trimEnd = json.optLong("trimEndMs", durationMs)
            .coerceIn((trimStart + 800L).coerceAtMost(durationMs), durationMs)

        val rawLut = runCatching { LutPreset.valueOf(json.optString("lutPreset")) }
            .getOrDefault(LutPreset.KODAK_2383)
        val lut = if (!allowProFeatures && rawLut.isPro) LutPreset.KODAK_2383 else rawLut

        val rawPlatform = runCatching { PlatformExportPreset.valueOf(json.optString("targetPlatform")) }
            .getOrDefault(if (allowProFeatures) PlatformExportPreset.YOUTUBE_4K else PlatformExportPreset.YOUTUBE_HD)
        val platform = if (!allowProFeatures && rawPlatform.isPro) PlatformExportPreset.YOUTUBE_HD else rawPlatform

        val ratio = runCatching { AspectRatioPreset.valueOf(json.optString("aspectRatio")) }
            .getOrDefault(platform.aspectRatio)

        val subLang = runCatching { SubtitleLanguage.valueOf(json.optString("subtitleLanguage")) }
            .getOrDefault(detectLanguageFallback(userPrompt))

        val topicsArr = json.optJSONArray("topics") ?: JSONArray()
        val topics = buildList {
            for (i in 0 until topicsArr.length()) {
                val t = topicsArr.optJSONObject(i) ?: continue
                val title = t.optString("title").trim()
                if (title.isEmpty()) continue
                val s = t.optLong("startMs", 0L).coerceIn(0L, durationMs)
                val e = t.optLong("endMs", (s + 2000L).coerceAtMost(durationMs))
                    .coerceIn((s + 400L).coerceAtMost(durationMs), durationMs)
                add(
                    VideoTopicChapter(
                        title = title,
                        startMs = s,
                        endMs = e,
                        importanceScore = t.optInt("importanceScore", 80).coerceIn(1, 100),
                        note = t.optString("note", ""),
                    )
                )
            }
        }

        val segArr = json.optJSONArray("segments") ?: JSONArray()
        val segments = buildList {
            for (i in 0 until segArr.length()) {
                val seg = segArr.optJSONObject(i) ?: continue
                val s = seg.optLong("startMs", 0L).coerceIn(0L, durationMs)
                val e = seg.optLong("endMs", durationMs).coerceIn((s + 300L).coerceAtMost(durationMs), durationMs)
                add(
                    CutSegment(
                        startMs = s,
                        endMs = e,
                        label = seg.optString("label", "Scene ${i + 1}"),
                        enabled = seg.optBoolean("enabled", true),
                    )
                )
            }
        }

        val decisionsArr = json.optJSONArray("editDecisions") ?: JSONArray()
        val decisions = buildList {
            for (i in 0 until decisionsArr.length()) {
                val d = decisionsArr.optString(i).trim()
                if (d.isNotEmpty()) add(d)
            }
        }

        AiOutcome.Success(
            AutopilotMasterPlan(
                projectTitle = json.optString("projectTitle", "Cutmind Master").trim().ifEmpty { "Cutmind Master" },
                executiveSummary = json.optString("executiveSummary", "Autonomous cut, grade, mix, subtitles, thumbnail & master render complete."),
                directorThinking = json.optString("directorThinking", ""),
                topics = topics,
                segments = segments,
                trimStartMs = trimStart,
                trimEndMs = trimEnd,
                playbackSpeed = json.optDouble("playbackSpeed", 1.0).toFloat().coerceIn(0.6f, 1.8f),
                fadeInMs = json.optLong("fadeInMs", 400L).coerceIn(0L, 1500L),
                fadeOutMs = json.optLong("fadeOutMs", 550L).coerceIn(0L, 1800L),
                lutPreset = lut,
                colorGrade = ColorGradeState(
                    lutPreset = lut,
                    exposure = json.optDouble("exposure", 0.0).toFloat().coerceIn(-0.6f, 0.6f),
                    contrast = json.optDouble("contrast", 0.1).toFloat().coerceIn(-0.5f, 0.7f),
                    saturation = json.optDouble("saturation", 0.06).toFloat().coerceIn(-1f, 0.7f),
                    temperature = json.optDouble("temperature", 0.0).toFloat().coerceIn(-0.6f, 0.6f),
                    tint = json.optDouble("tint", 0.0).toFloat().coerceIn(-0.4f, 0.4f),
                    fade = json.optDouble("fade", 0.04).toFloat().coerceIn(0f, 0.25f),
                    vignette = json.optDouble("vignette", 0.22).toFloat().coerceIn(0f, 0.65f),
                ),
                transform = TransformState(aspectRatio = ratio),
                targetPlatform = platform,
                subtitleLanguage = subLang,
                soundMoodDirective = json.optString("soundMoodDirective", userPrompt),
                subtitleDirective = json.optString("subtitleDirective", userPrompt),
                editDecisions = decisions,
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG_AUTO, "Autopilot planning failed", e)
        AiOutcome.Error(e.localizedMessage ?: "Autopilot director could not plan this edit.")
    }

    private fun detectLanguageFallback(prompt: String): SubtitleLanguage {
        val lower = prompt.lowercase()
        return when {
            lower.any { it in '\u0900'..'\u097F' } -> SubtitleLanguage.HINDI
            listOf("hinglish", "karo", "karna", "hai", "aur", "mein", "banao", "wala", "kuch", "sab").any { it in lower } -> SubtitleLanguage.HINGLISH
            "spanish" in lower || "español" in lower -> SubtitleLanguage.SPANISH
            "french" in lower || "français" in lower -> SubtitleLanguage.FRENCH
            "japanese" in lower -> SubtitleLanguage.JAPANESE
            else -> SubtitleLanguage.ENGLISH
        }
    }
}
