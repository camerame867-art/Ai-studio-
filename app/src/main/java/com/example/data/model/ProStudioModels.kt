package com.example.data.model

import java.util.UUID

enum class AudioMixPreset(
    val label: String,
    val description: String,
    val recommendedGain: Float,
    val badge: String,
) {
    NATURAL("Natural", "Original dynamic balance", 1.0f, "RAW"),
    DIALOGUE_CLARITY("Dialogue", "Boost voice presence", 1.25f, "VOICE"),
    CINEMA_PUNCH("Cinema", "Bold theatrical loudness", 1.18f, "FILM"),
    WARM_BROADCAST("Broadcast", "Even studio output level", 1.12f, "TV"),
    NIGHT_QUIET("Soft Bed", "Subtle background level", 0.55f, "SOFT"),
}

enum class SoundCueType(val label: String) {
    SFX("SFX"),
    AMBIENCE("Ambience"),
    MUSIC("Music"),
    RISER("Riser"),
    IMPACT("Impact"),
    DUCKING("Ducking"),
}

data class SoundCueItem(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long,
    val type: SoundCueType = SoundCueType.SFX,
    val title: String,
    val description: String = "",
    val levelDb: Int = -6,
    val bpmOrKey: String = "",
)

enum class SubtitleLanguage(val label: String, val instruction: String) {
    ENGLISH("English", "Write clear natural English captions."),
    HINGLISH("Hinglish", "Write punchy Hinglish captions (Hindi in Roman script mixed with English, creator style)."),
    HINDI("Hindi", "Write natural Hindi captions in Devanagari script."),
    SPANISH("Spanish", "Write natural Spanish captions."),
    FRENCH("French", "Write natural French captions."),
    JAPANESE("Japanese", "Write natural Japanese captions."),
}

enum class SubtitleDensity(val label: String, val countHint: String) {
    SNAPPY("Snappy", "2 to 3 crisp short hook lines"),
    STANDARD("Standard", "4 to 5 balanced timed captions"),
    DETAILED("Detailed", "5 to 7 story-complete timed subtitles"),
}

enum class PlatformExportPreset(
    val id: String,
    val label: String,
    val aspectLabel: String,
    val aspectRatio: AspectRatioPreset,
    val resolution: ExportResolution,
    val codec: ExportCodec,
    val quality: ExportQuality,
    val isPro: Boolean = false,
) {
    YOUTUBE_4K(
        id = "yt_4k",
        label = "YouTube 4K",
        aspectLabel = "16:9 • 2160p",
        aspectRatio = AspectRatioPreset.RATIO_16_9,
        resolution = ExportResolution.UHD_4K,
        codec = ExportCodec.HEVC,
        quality = ExportQuality.CINEMA,
        isPro = true,
    ),
    YOUTUBE_HD(
        id = "yt_hd",
        label = "YouTube HD",
        aspectLabel = "16:9 • 1080p",
        aspectRatio = AspectRatioPreset.RATIO_16_9,
        resolution = ExportResolution.P1080,
        codec = ExportCodec.H264,
        quality = ExportQuality.HIGH,
    ),
    INSTAGRAM_REELS(
        id = "ig_reels",
        label = "IG Reels",
        aspectLabel = "9:16 • 1080p",
        aspectRatio = AspectRatioPreset.RATIO_9_16,
        resolution = ExportResolution.P1080,
        codec = ExportCodec.H264,
        quality = ExportQuality.HIGH,
    ),
    TIKTOK_VERTICAL(
        id = "tiktok",
        label = "TikTok",
        aspectLabel = "9:16 • 1080p",
        aspectRatio = AspectRatioPreset.RATIO_9_16,
        resolution = ExportResolution.P1080,
        codec = ExportCodec.H264,
        quality = ExportQuality.HIGH,
    ),
    SHORTS_VERTICAL(
        id = "shorts",
        label = "YT Shorts",
        aspectLabel = "9:16 • 1080p",
        aspectRatio = AspectRatioPreset.RATIO_9_16,
        resolution = ExportResolution.P1080,
        codec = ExportCodec.H264,
        quality = ExportQuality.HIGH,
    ),
    IG_FEED_PORTRAIT(
        id = "ig_feed",
        label = "IG Feed",
        aspectLabel = "4:5 • 1080p",
        aspectRatio = AspectRatioPreset.RATIO_4_5,
        resolution = ExportResolution.P1080,
        codec = ExportCodec.H264,
        quality = ExportQuality.STANDARD,
    ),
    SQUARE_SOCIAL(
        id = "square",
        label = "Square",
        aspectLabel = "1:1 • 1080p",
        aspectRatio = AspectRatioPreset.RATIO_1_1,
        resolution = ExportResolution.P1080,
        codec = ExportCodec.H264,
        quality = ExportQuality.STANDARD,
    ),
    CINEMA_SCOPE(
        id = "cinema",
        label = "Cinema 2.39",
        aspectLabel = "2.39:1 • 4K",
        aspectRatio = AspectRatioPreset.RATIO_239_1,
        resolution = ExportResolution.UHD_4K,
        codec = ExportCodec.HEVC,
        quality = ExportQuality.CINEMA,
        isPro = true,
    ),
}

data class AiEditVersion(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val targetPlatform: String,
    val rationale: String,
    val hookScore: Int,
    val badge: String,
    val editState: VideoEditState,
)

enum class ThumbnailTemplate(val label: String) {
    YOUTUBE_BOLD("YouTube Bold"),
    CINEMA_POSTER("Cinema Poster"),
    MINIMAL_STUDIO("Minimal Studio"),
    NEON_CREATOR("Neon Creator"),
}

data class ThumbnailConcept(
    val id: String = UUID.randomUUID().toString(),
    val headline: String,
    val subheadline: String,
    val badgeText: String,
    val frameIndex: Int,
    val accentHex: String,
    val predictedCtr: Int,
    val rationale: String,
    val template: ThumbnailTemplate = ThumbnailTemplate.YOUTUBE_BOLD,
)

enum class PipelineStage(val label: String) {
    ANALYSIS("Analysis"),
    SCENES("Scenes"),
    AUTO_EDIT("Auto-Edit"),
    COLOR("Color"),
    SOUND("Sound"),
    RENDER("Render"),
}

data class ExportBatchStatus(
    val currentLabel: String,
    val completedCount: Int,
    val totalCount: Int,
    val currentPercent: Int,
)
