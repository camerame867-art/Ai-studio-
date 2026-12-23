package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiEditVersion
import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioMixPreset
import com.example.data.model.ColorGradeState
import com.example.data.model.LutPreset
import com.example.data.model.OverlayPosition
import com.example.data.model.OverlayStyle
import com.example.data.model.SoundCueItem
import com.example.data.model.SoundCueType
import com.example.data.model.SubtitleDensity
import com.example.data.model.SubtitleLanguage
import com.example.data.model.TextOverlayItem
import com.example.data.model.ThumbnailConcept
import com.example.data.model.ThumbnailTemplate
import com.example.data.model.TransformState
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

private const val TAG_EXTRAS = "CutmindStudioAiExtras"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 28_000L
private const val FALLBACK_TIMEOUT_MS = 38_000L

data class SoundDesignResult(
    val mixPreset: AudioMixPreset,
    val recommendedVolume: Float,
    val strategyNote: String,
    val cues: List<SoundCueItem>,
)

/**
 * Specialized Firebase AI Logic multimodal engines for:
 * - AI Sound Designer (timestamped SFX/ambience/music cue sheets + mix calibration)
 * - Smart Subtitle Generator (multi-language, style & density aware captions)
 * - AI Multiple Versions (3 distinct executable edit cuts in a single pass)
 * - AI Thumbnail Studio (frame scoring + high-CTR poster/thumbnail concepts)
 */
class CutmindStudioAiExtras {

    private val systemPrompt: Content = content {
        text(
            """
            You are Cutmind AI Studio's specialist post-production director, supervising sound designer, subtitle editor, and YouTube/cinema thumbnail strategist.
            You inspect real video keyframes and return ONLY valid JSON matching the exact requested schema.
            Every timestamp must stay strictly within [0, durationMs]. Be sharp, creative, concrete, and film-industry accurate.
            """.trimIndent()
        )
    }

    private val soundDesignSchema = Schema.obj(
        properties = mapOf(
            "mixPreset" to Schema.enumeration(AudioMixPreset.entries.map { it.name }),
            "recommendedVolume" to Schema.double(description = "Recommended master volume between 0.3 and 1.4"),
            "strategyNote" to Schema.string(description = "Concise sound design & EQ/ducking direction"),
            "cues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timestampMs" to Schema.integer(),
                        "type" to Schema.enumeration(SoundCueType.entries.map { it.name }),
                        "title" to Schema.string(description = "Short cue title e.g. Low Sub Impact"),
                        "description" to Schema.string(description = "How this sound cue enhances the frame"),
                        "levelDb" to Schema.integer(description = "Suggested dB level e.g. -14 to -2"),
                        "bpmOrKey" to Schema.string(description = "Optional e.g. 110 BPM or D minor"),
                    )
                )
            ),
        )
    )

    private val smartSubtitleSchema = Schema.obj(
        properties = mapOf(
            "note" to Schema.string(),
            "overlays" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(),
                        "startMs" to Schema.integer(),
                        "endMs" to Schema.integer(),
                        "position" to Schema.enumeration(OverlayPosition.entries.map { it.name }),
                        "style" to Schema.enumeration(OverlayStyle.entries.map { it.name }),
                        "colorHex" to Schema.string(),
                    )
                )
            ),
        )
    )

    private val versionsSchema = Schema.obj(
        properties = mapOf(
            "versions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "e.g. Theatrical Cinema Cut"),
                        "targetPlatform" to Schema.string(description = "e.g. YouTube 4K, IG Reels, Broadcast"),
                        "badge" to Schema.string(description = "Short 1-2 word badge e.g. CINEMA, VIRAL, CLEAN"),
                        "rationale" to Schema.string(description = "Why this cut works for its target audience"),
                        "hookScore" to Schema.integer(description = "Predicted retention/hook score 0-100"),
                        "trimStartMs" to Schema.integer(),
                        "trimEndMs" to Schema.integer(),
                        "playbackSpeed" to Schema.double(),
                        "fadeInMs" to Schema.integer(),
                        "fadeOutMs" to Schema.integer(),
                        "lutPreset" to Schema.enumeration(LutPreset.entries.map { it.name }),
                        "aspectRatio" to Schema.enumeration(AspectRatioPreset.entries.map { it.name }),
                        "contrast" to Schema.double(),
                        "saturation" to Schema.double(),
                        "exposure" to Schema.double(),
                        "temperature" to Schema.double(),
                        "fade" to Schema.double(),
                        "vignette" to Schema.double(),
                        "headlineText" to Schema.string(description = "Opening title or hook overlay text"),
                    )
                )
            )
        )
    )

    private val thumbnailSchema = Schema.obj(
        properties = mapOf(
            "concepts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "headline" to Schema.string(description = "Ultra-short 2-4 word high-CTR headline"),
                        "subheadline" to Schema.string(description = "Short punchy subtitle line (3-6 words)"),
                        "badgeText" to Schema.string(description = "1 word badge like 4K, PRO, NEW, EPIC"),
                        "frameIndex" to Schema.integer(description = "0-based index of best visible keyframe"),
                        "accentHex" to Schema.string(description = "High-contrast hex like #00E5FF or #FFB020"),
                        "predictedCtr" to Schema.integer(description = "Estimated visual appeal / CTR score 60-99"),
                        "rationale" to Schema.string(description = "Why this frame + headline grabs clicks"),
                        "template" to Schema.enumeration(ThumbnailTemplate.entries.map { it.name }),
                    )
                )
            )
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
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

    private suspend fun stream(schema: Schema, maxTokens: Int, content: Content): String {
        suspend fun run(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(content).collect { chunk ->
                val t = chunk.text
                if (!t.isNullOrEmpty()) sb.append(t)
            }
            return sb.toString()
        }

        val primary = buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, schema, maxTokens)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { run(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG_EXTRAS, "Primary timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG_EXTRAS, "Primary transient failure; failing over to $FALLBACK_MODEL", e)
        }
        val fallback = buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, schema, maxTokens)
        return withTimeout(FALLBACK_TIMEOUT_MS) { run(fallback) }
    }

    suspend fun designSoundPlan(
        moodDirective: String,
        metadata: VideoMetadataInfo,
        keyframes: List<Bitmap>,
    ): AiOutcome<SoundDesignResult> = try {
        val durationMs = metadata.durationMs.coerceAtLeast(1000L)
        val req = content {
            text(
                """
                Design a complete Hollywood-level sound design & audio mix sheet for this video.
                Duration: ${durationMs}ms (${metadata.displayWidth}x${metadata.displayHeight}).
                Creative Mood Directive: "$moodDirective"
                Recommend the best AudioMixPreset, master gain, mix strategy note, and 4 to 6 timestamped sound cues (IMPACT, RISER, SFX, AMBIENCE, MUSIC, DUCKING) aligned to what actually happens in the frames.
                """.trimIndent()
            )
            keyframes.forEachIndexed { idx, bmp ->
                val ms = if (keyframes.size <= 1) 0L else (durationMs * idx / (keyframes.size - 1))
                text("Frame at ${ms}ms:")
                image(bmp)
            }
        }
        val raw = stream(soundDesignSchema, 4096, req)
        val json = JSONObject(raw)
        val preset = runCatching { AudioMixPreset.valueOf(json.optString("mixPreset")) }
            .getOrDefault(AudioMixPreset.CINEMA_PUNCH)
        val vol = json.optDouble("recommendedVolume", preset.recommendedGain.toDouble()).toFloat().coerceIn(0.3f, 1.4f)
        val arr = json.optJSONArray("cues") ?: JSONArray()
        val cues = buildList {
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val title = c.optString("title").trim()
                if (title.isEmpty()) continue
                add(
                    SoundCueItem(
                        timestampMs = c.optLong("timestampMs", 0L).coerceIn(0L, durationMs),
                        type = runCatching { SoundCueType.valueOf(c.optString("type")) }
                            .getOrDefault(SoundCueType.SFX),
                        title = title,
                        description = c.optString("description", ""),
                        levelDb = c.optInt("levelDb", -8).coerceIn(-36, 0),
                        bpmOrKey = c.optString("bpmOrKey", ""),
                    )
                )
            }
        }
        AiOutcome.Success(
            SoundDesignResult(
                mixPreset = preset,
                recommendedVolume = vol,
                strategyNote = json.optString("strategyNote", "Balanced cinema mix plan applied."),
                cues = cues,
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG_EXTRAS, "Sound design failed", e)
        AiOutcome.Error(e.localizedMessage ?: "AI Sound Designer request failed.")
    }

    suspend fun generateSmartSubtitles(
        language: SubtitleLanguage,
        style: OverlayStyle,
        density: SubtitleDensity,
        directive: String,
        metadata: VideoMetadataInfo,
        keyframes: List<Bitmap>,
    ): AiOutcome<List<TextOverlayItem>> = try {
        val durationMs = metadata.durationMs.coerceAtLeast(1000L)
        val req = content {
            text(
                """
                Create smart timed visual subtitles/captions based on what you SEE across these video keyframes.
                Language: ${language.label} — ${language.instruction}
                Style preference: ${style.name} (${style.label})
                Density: ${density.countHint}
                Topic/Tone directive: "$directive"
                Duration: ${durationMs}ms. Keep every startMs/endMs strictly inside [0, $durationMs] with clean reading duration.
                """.trimIndent()
            )
            keyframes.forEachIndexed { idx, bmp ->
                val ms = if (keyframes.size <= 1) 0L else (durationMs * idx / (keyframes.size - 1))
                text("Frame at ${ms}ms:")
                image(bmp)
            }
        }
        val raw = stream(smartSubtitleSchema, 4096, req)
        val arr = JSONObject(raw).optJSONArray("overlays") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val txt = o.optString("text").trim()
                if (txt.isEmpty()) continue
                val start = o.optLong("startMs", 0L).coerceIn(0L, durationMs)
                val end = o.optLong("endMs", (start + 2600L).coerceAtMost(durationMs))
                    .coerceIn((start + 500L).coerceAtMost(durationMs), durationMs)
                val hex = o.optString("colorHex", "#FFFFFF").let {
                    if (Regex("^#[0-9A-Fa-f]{6}$").matches(it)) it else "#FFFFFF"
                }
                add(
                    TextOverlayItem(
                        text = txt,
                        startMs = start,
                        endMs = end,
                        position = runCatching { OverlayPosition.valueOf(o.optString("position")) }
                            .getOrDefault(OverlayPosition.LOWER_THIRD),
                        style = runCatching { OverlayStyle.valueOf(o.optString("style")) }
                            .getOrDefault(style),
                        colorHex = hex,
                    )
                )
            }
        }
        if (items.isEmpty()) AiOutcome.Error("No subtitles generated. Try another tone.")
        else AiOutcome.Success(items)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG_EXTRAS, "Smart subtitle generation failed", e)
        AiOutcome.Error(e.localizedMessage ?: "Smart subtitle generator failed.")
    }

    suspend fun generateMultipleVersions(
        metadata: VideoMetadataInfo,
        currentEdit: VideoEditState,
        keyframes: List<Bitmap>,
        allowProLuts: Boolean,
    ): AiOutcome<List<AiEditVersion>> = try {
        val durationMs = metadata.durationMs.coerceAtLeast(1000L)
        val lutHint = if (allowProLuts) "any lutPreset" else "only standard LUTs (TEAL_ORANGE, KODAK_2383, NOIR_BW, GOLDEN_HOUR, MATTE_FILM, COOL_CINEMA, VIVID_POP, BLEACH_BYPASS)"
        val req = content {
            text(
                """
                Create EXACTLY 3 distinctly different, executable edit versions of this video:
                1. Theatrical Cinema Cut (moody/filmic, widescreen 2.39:1 or 16:9, gentle slow pacing, fade in/out, vignette)
                2. Viral Social Hook Cut (vertical 9:16, punchy contrast/pop, brisk pacing 1.1x-1.25x, bold hook headline)
                3. Clean Broadcast Master (16:9 neutral crisp look, natural speed 1.0x, polished balance)
                Duration: ${durationMs}ms. Allowed LUTs: $lutHint.
                Make every version feel genuinely tailored to the visible keyframes!
                """.trimIndent()
            )
            keyframes.forEachIndexed { idx, bmp ->
                val ms = if (keyframes.size <= 1) 0L else (durationMs * idx / (keyframes.size - 1))
                text("Frame at ${ms}ms:")
                image(bmp)
            }
        }
        val raw = stream(versionsSchema, 6144, req)
        val arr = JSONObject(raw).optJSONArray("versions") ?: JSONArray()
        val versions = buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optJSONObject(i) ?: continue
                val start = v.optLong("trimStartMs", 0L).coerceIn(0L, (durationMs - 500L).coerceAtLeast(0L))
                val end = v.optLong("trimEndMs", durationMs).coerceIn((start + 500L).coerceAtMost(durationMs), durationMs)
                val lut = runCatching { LutPreset.valueOf(v.optString("lutPreset")) }
                    .getOrDefault(LutPreset.KODAK_2383)
                    .let { if (!allowProLuts && it.isPro) LutPreset.KODAK_2383 else it }
                val headline = v.optString("headlineText").trim()
                val overlays = if (headline.isNotEmpty()) {
                    listOf(
                        TextOverlayItem(
                            text = headline,
                            startMs = start,
                            endMs = (start + 2800L).coerceAtMost(end),
                            position = if (i == 1) OverlayPosition.TOP else OverlayPosition.CENTER,
                            style = if (i == 1) OverlayStyle.HOOK_BOLD else OverlayStyle.CINEMA_TITLE,
                            colorHex = if (i == 1) "#FFB020" else "#FFFFFF",
                        )
                    )
                } else emptyList()

                val builtState = currentEdit.copy(
                    trimStartMs = start,
                    trimEndMs = end,
                    playbackSpeed = v.optDouble("playbackSpeed", 1.0).toFloat().coerceIn(0.4f, 2.5f),
                    fadeInMs = v.optLong("fadeInMs", 400L).coerceIn(0L, 1800L),
                    fadeOutMs = v.optLong("fadeOutMs", 500L).coerceIn(0L, 1800L),
                    colorGrade = ColorGradeState(
                        lutPreset = lut,
                        contrast = v.optDouble("contrast", 0.1).toFloat().coerceIn(-0.6f, 0.8f),
                        saturation = v.optDouble("saturation", 0.05).toFloat().coerceIn(-1f, 0.8f),
                        exposure = v.optDouble("exposure", 0.0).toFloat().coerceIn(-0.6f, 0.6f),
                        temperature = v.optDouble("temperature", 0.0).toFloat().coerceIn(-0.6f, 0.6f),
                        fade = v.optDouble("fade", 0.04).toFloat().coerceIn(0f, 0.35f),
                        vignette = v.optDouble("vignette", 0.2).toFloat().coerceIn(0f, 0.8f),
                    ),
                    transform = TransformState(
                        aspectRatio = runCatching { AspectRatioPreset.valueOf(v.optString("aspectRatio")) }
                            .getOrDefault(AspectRatioPreset.RATIO_16_9),
                    ),
                    overlays = overlays,
                )
                add(
                    AiEditVersion(
                        title = v.optString("title", "Version ${i + 1}"),
                        targetPlatform = v.optString("targetPlatform", "Multi-Platform"),
                        rationale = v.optString("rationale", ""),
                        hookScore = v.optInt("hookScore", 82).coerceIn(0, 100),
                        badge = v.optString("badge", "CUT ${i + 1}").uppercase(),
                        editState = builtState,
                    )
                )
            }
        }
        if (versions.isEmpty()) AiOutcome.Error("Could not generate edit versions. Retry.")
        else AiOutcome.Success(versions)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG_EXTRAS, "Multiple versions failed", e)
        AiOutcome.Error(e.localizedMessage ?: "AI Multiple Versions failed.")
    }

    suspend fun generateThumbnailConcepts(
        videoTitle: String,
        keyframes: List<Bitmap>,
    ): AiOutcome<List<ThumbnailConcept>> = try {
        val maxIdx = (keyframes.size - 1).coerceAtLeast(0)
        val req = content {
            text(
                """
                Act as a top YouTube & Netflix thumbnail art director for the video "$videoTitle".
                Inspect the ${keyframes.size} numbered frames below (index 0 to $maxIdx).
                Generate 3 high-CTR thumbnail concepts picking the strongest visual frameIndex, ultra-punchy 2-4 word headline, short subheadline, 1-word badge, vivid accentHex, template style, and predictedCtr (60-99).
                """.trimIndent()
            )
            keyframes.forEachIndexed { idx, bmp ->
                text("Frame index $idx:")
                image(bmp)
            }
        }
        val raw = stream(thumbnailSchema, 4096, req)
        val arr = JSONObject(raw).optJSONArray("concepts") ?: JSONArray()
        val concepts = buildList {
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val headline = c.optString("headline").trim()
                if (headline.isEmpty()) continue
                val hex = c.optString("accentHex", "#00E5FF").let {
                    if (Regex("^#[0-9A-Fa-f]{6}$").matches(it)) it else "#00E5FF"
                }
                add(
                    ThumbnailConcept(
                        headline = headline,
                        subheadline = c.optString("subheadline", ""),
                        badgeText = c.optString("badgeText", "4K"),
                        frameIndex = c.optInt("frameIndex", 0).coerceIn(0, maxIdx),
                        accentHex = hex,
                        predictedCtr = c.optInt("predictedCtr", 84).coerceIn(60, 99),
                        rationale = c.optString("rationale", ""),
                        template = runCatching { ThumbnailTemplate.valueOf(c.optString("template")) }
                            .getOrDefault(ThumbnailTemplate.YOUTUBE_BOLD),
                    )
                )
            }
        }
        if (concepts.isEmpty()) AiOutcome.Error("No thumbnail concepts generated.")
        else AiOutcome.Success(concepts)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG_EXTRAS, "Thumbnail generation failed", e)
        AiOutcome.Error(e.localizedMessage ?: "AI Thumbnail Studio failed.")
    }
}
