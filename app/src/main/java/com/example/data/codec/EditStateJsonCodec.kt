package com.example.data.codec

import com.example.data.model.AnalysisMarker
import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioMixPreset
import com.example.data.model.AudioState
import com.example.data.model.ColorGradeState
import com.example.data.model.CutSegment
import com.example.data.model.LutPreset
import com.example.data.model.OverlayPosition
import com.example.data.model.OverlayStyle
import com.example.data.model.PromptChatMessage
import com.example.data.model.SoundCueItem
import com.example.data.model.SoundCueType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TransformState
import com.example.data.model.VideoAnalysisReport
import com.example.data.model.VideoEditState
import org.json.JSONArray
import org.json.JSONObject

object EditStateJsonCodec {

    fun encodeColorGrade(grade: ColorGradeState): String = JSONObject().apply {
        put("brightness", grade.brightness.toDouble())
        put("contrast", grade.contrast.toDouble())
        put("saturation", grade.saturation.toDouble())
        put("exposure", grade.exposure.toDouble())
        put("temperature", grade.temperature.toDouble())
        put("tint", grade.tint.toDouble())
        put("fade", grade.fade.toDouble())
        put("vignette", grade.vignette.toDouble())
        put("redGain", grade.redGain.toDouble())
        put("greenGain", grade.greenGain.toDouble())
        put("blueGain", grade.blueGain.toDouble())
        put("lutPreset", grade.lutPreset.name)
    }.toString()

    fun decodeColorGrade(raw: String): ColorGradeState {
        if (raw.isBlank()) return ColorGradeState()
        return runCatching {
            val c = JSONObject(raw)
            ColorGradeState(
                brightness = c.optDouble("brightness", 0.0).toFloat().coerceIn(-1f, 1f),
                contrast = c.optDouble("contrast", 0.0).toFloat().coerceIn(-1f, 1f),
                saturation = c.optDouble("saturation", 0.0).toFloat().coerceIn(-1f, 1f),
                exposure = c.optDouble("exposure", 0.0).toFloat().coerceIn(-1f, 1f),
                temperature = c.optDouble("temperature", 0.0).toFloat().coerceIn(-1f, 1f),
                tint = c.optDouble("tint", 0.0).toFloat().coerceIn(-1f, 1f),
                fade = c.optDouble("fade", 0.0).toFloat().coerceIn(0f, 0.4f),
                vignette = c.optDouble("vignette", 0.0).toFloat().coerceIn(0f, 1f),
                redGain = c.optDouble("redGain", 1.0).toFloat().coerceIn(0.5f, 1.5f),
                greenGain = c.optDouble("greenGain", 1.0).toFloat().coerceIn(0.5f, 1.5f),
                blueGain = c.optDouble("blueGain", 1.0).toFloat().coerceIn(0.5f, 1.5f),
                lutPreset = runCatching { LutPreset.valueOf(c.optString("lutPreset")) }
                    .getOrDefault(LutPreset.NONE),
            )
        }.getOrDefault(ColorGradeState())
    }

    fun encodeEditState(state: VideoEditState): String {
        val root = JSONObject()
        root.put("trimStartMs", state.trimStartMs)
        root.put("trimEndMs", state.trimEndMs)
        root.put("playbackSpeed", state.playbackSpeed.toDouble())
        root.put("fadeInMs", state.fadeInMs)
        root.put("fadeOutMs", state.fadeOutMs)
        root.put("colorGrade", JSONObject(encodeColorGrade(state.colorGrade)))

        val transform = JSONObject().apply {
            put("aspectRatio", state.transform.aspectRatio.name)
            put("rotationDegrees", state.transform.rotationDegrees)
            put("zoomScale", state.transform.zoomScale.toDouble())
            put("flipHorizontal", state.transform.flipHorizontal)
        }
        root.put("transform", transform)

        val audio = JSONObject().apply {
            put("volume", state.audio.volume.toDouble())
            put("muted", state.audio.muted)
            put("mixPreset", state.audio.mixPreset.name)
        }
        root.put("audio", audio)

        val overlaysArr = JSONArray()
        state.overlays.forEach { item ->
            overlaysArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("startMs", item.startMs)
                    put("endMs", item.endMs)
                    put("position", item.position.name)
                    put("style", item.style.name)
                    put("colorHex", item.colorHex)
                }
            )
        }
        root.put("overlays", overlaysArr)

        val segmentsArr = JSONArray()
        state.segments.forEach { seg ->
            segmentsArr.put(
                JSONObject().apply {
                    put("id", seg.id)
                    put("startMs", seg.startMs)
                    put("endMs", seg.endMs)
                    put("label", seg.label)
                    put("reason", seg.reason)
                    put("enabled", seg.enabled)
                }
            )
        }
        root.put("segments", segmentsArr)

        val cuesArr = JSONArray()
        state.soundCues.forEach { cue ->
            cuesArr.put(
                JSONObject().apply {
                    put("id", cue.id)
                    put("timestampMs", cue.timestampMs)
                    put("type", cue.type.name)
                    put("title", cue.title)
                    put("description", cue.description)
                    put("levelDb", cue.levelDb)
                    put("bpmOrKey", cue.bpmOrKey)
                }
            )
        }
        root.put("soundCues", cuesArr)
        return root.toString()
    }

    fun decodeEditState(raw: String): VideoEditState {
        if (raw.isBlank()) return VideoEditState()
        return runCatching {
            val root = JSONObject(raw)
            val colorJson = root.optJSONObject("colorGrade")
            val transformJson = root.optJSONObject("transform")
            val audioJson = root.optJSONObject("audio")

            val overlays = buildList {
                val arr = root.optJSONArray("overlays") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        TextOverlayItem(
                            id = o.optString("id"),
                            text = o.optString("text"),
                            startMs = o.optLong("startMs", 0L),
                            endMs = o.optLong("endMs", 4000L),
                            position = runCatching { OverlayPosition.valueOf(o.optString("position")) }
                                .getOrDefault(OverlayPosition.LOWER_THIRD),
                            style = runCatching { OverlayStyle.valueOf(o.optString("style")) }
                                .getOrDefault(OverlayStyle.SUBTITLE),
                            colorHex = o.optString("colorHex", "#FFFFFF"),
                        )
                    )
                }
            }

            val segments = buildList {
                val arr = root.optJSONArray("segments") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    add(
                        CutSegment(
                            id = s.optString("id"),
                            startMs = s.optLong("startMs", 0L),
                            endMs = s.optLong("endMs", 0L),
                            label = s.optString("label"),
                            reason = s.optString("reason"),
                            enabled = s.optBoolean("enabled", true),
                        )
                    )
                }
            }

            val soundCues = buildList {
                val arr = root.optJSONArray("soundCues") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    add(
                        SoundCueItem(
                            id = c.optString("id"),
                            timestampMs = c.optLong("timestampMs", 0L),
                            type = runCatching { SoundCueType.valueOf(c.optString("type")) }
                                .getOrDefault(SoundCueType.SFX),
                            title = c.optString("title", "Sound Cue"),
                            description = c.optString("description", ""),
                            levelDb = c.optInt("levelDb", -6),
                            bpmOrKey = c.optString("bpmOrKey", ""),
                        )
                    )
                }
            }

            VideoEditState(
                trimStartMs = root.optLong("trimStartMs", 0L),
                trimEndMs = root.optLong("trimEndMs", 0L),
                playbackSpeed = root.optDouble("playbackSpeed", 1.0).toFloat().coerceIn(0.25f, 4.0f),
                fadeInMs = root.optLong("fadeInMs", 0L).coerceIn(0L, 3000L),
                fadeOutMs = root.optLong("fadeOutMs", 0L).coerceIn(0L, 3000L),
                colorGrade = if (colorJson != null) decodeColorGrade(colorJson.toString()) else ColorGradeState(),
                transform = if (transformJson != null) TransformState(
                    aspectRatio = runCatching { AspectRatioPreset.valueOf(transformJson.optString("aspectRatio")) }
                        .getOrDefault(AspectRatioPreset.ORIGINAL),
                    rotationDegrees = transformJson.optInt("rotationDegrees", 0),
                    zoomScale = transformJson.optDouble("zoomScale", 1.0).toFloat().coerceIn(1f, 2.5f),
                    flipHorizontal = transformJson.optBoolean("flipHorizontal", false),
                ) else TransformState(),
                audio = if (audioJson != null) AudioState(
                    volume = audioJson.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1.5f),
                    muted = audioJson.optBoolean("muted", false),
                    mixPreset = runCatching { AudioMixPreset.valueOf(audioJson.optString("mixPreset")) }
                        .getOrDefault(AudioMixPreset.NATURAL),
                ) else AudioState(),
                overlays = overlays,
                segments = segments,
                soundCues = soundCues,
            )
        }.getOrDefault(VideoEditState())
    }

    fun encodeAnalysis(report: VideoAnalysisReport?): String {
        if (report == null) return ""
        val root = JSONObject().apply {
            put("summary", report.summary)
            put("pacingScore", report.pacingScore)
            put("lightingScore", report.lightingScore)
            put("framingScore", report.framingScore)
            put("hookScore", report.hookScore)
            put("colorCritique", report.colorCritique)
            put("audioStrategy", report.audioStrategy)
            put("directorThinking", report.directorThinking)
            put(
                "markers",
                JSONArray().apply {
                    report.markers.forEach { m ->
                        put(
                            JSONObject().apply {
                                put("timestampMs", m.timestampMs)
                                put("category", m.category)
                                put("note", m.note)
                            }
                        )
                    }
                }
            )
            put(
                "suggestedPrompts",
                JSONArray().apply { report.suggestedPrompts.forEach { put(it) } }
            )
        }
        return root.toString()
    }

    fun decodeAnalysis(raw: String): VideoAnalysisReport? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            val markers = buildList {
                val arr = root.optJSONArray("markers") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    add(
                        AnalysisMarker(
                            timestampMs = m.optLong("timestampMs", 0L),
                            category = m.optString("category", "Note"),
                            note = m.optString("note", ""),
                        )
                    )
                }
            }
            val prompts = buildList {
                val arr = root.optJSONArray("suggestedPrompts") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val p = arr.optString(i)
                    if (p.isNotBlank()) add(p)
                }
            }
            VideoAnalysisReport(
                summary = root.optString("summary"),
                pacingScore = root.optInt("pacingScore", 75),
                lightingScore = root.optInt("lightingScore", 75),
                framingScore = root.optInt("framingScore", 75),
                hookScore = root.optInt("hookScore", 70),
                colorCritique = root.optString("colorCritique"),
                audioStrategy = root.optString("audioStrategy"),
                directorThinking = root.optString("directorThinking"),
                markers = markers,
                suggestedPrompts = prompts,
            )
        }.getOrNull()
    }

    fun encodeChat(messages: List<PromptChatMessage>): String {
        val arr = JSONArray()
        messages.forEach { msg ->
            arr.put(
                JSONObject().apply {
                    put("id", msg.id)
                    put("role", msg.role)
                    put("text", msg.text)
                    put("reasoning", msg.reasoning)
                    put("appliedSummary", JSONArray().apply { msg.appliedSummary.forEach { put(it) } })
                    put("timestampMs", msg.timestampMs)
                }
            )
        }
        return arr.toString()
    }

    fun decodeChat(raw: String): List<PromptChatMessage> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val summaryArr = o.optJSONArray("appliedSummary") ?: JSONArray()
                    val summary = (0 until summaryArr.length()).mapNotNull {
                        summaryArr.optString(it).takeIf { s -> s.isNotBlank() }
                    }
                    add(
                        PromptChatMessage(
                            id = o.optString("id"),
                            role = o.optString("role", "user"),
                            text = o.optString("text"),
                            reasoning = o.optString("reasoning"),
                            appliedSummary = summary,
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
