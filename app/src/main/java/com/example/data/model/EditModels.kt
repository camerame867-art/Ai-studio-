package com.example.data.model

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class StudioTab(val label: String) {
    STUDIO("Studio"),
    PROJECTS("Projects"),
    EXPORTS("Exports"),
}

enum class EditorTool(val label: String) {
    AI_DIRECTOR("AI"),
    TIMELINE("Cut"),
    COLOR("Color"),
    TRANSFORM("Frame"),
    TEXT("Subs"),
    AUDIO("Sound"),
    THUMBNAIL("Thumb"),
    ANALYZE("Audit"),
}

enum class LutPreset(
    val displayName: String,
    val code: String,
    val swatchA: Color,
    val swatchB: Color,
    val isPro: Boolean = false,
) {
    NONE("Original", "REC709", Color(0xFF4B5563), Color(0xFF9CA3AF)),
    TEAL_ORANGE("Teal & Orange", "T&O", Color(0xFF00A8B5), Color(0xFFFF8C24)),
    KODAK_2383("Kodak 2383", "K2383", Color(0xFFC79B4D), Color(0xFF284B63)),
    NOIR_BW("Noir B&W", "NOIR", Color(0xFF1F2937), Color(0xFFE5E7EB)),
    CYBER_NEON("Cyber Neon", "CYBER", Color(0xFF00E5FF), Color(0xFFB33EFF)),
    GOLDEN_HOUR("Golden Hour", "GOLD", Color(0xFFFFB020), Color(0xFFFF6B35)),
    MATTE_FILM("Matte Film", "MATTE", Color(0xFF6B705C), Color(0xFFDDB892)),
    COOL_CINEMA("Cool Cinema", "COOL", Color(0xFF1D4E89), Color(0xFF7DCFB6)),
    VIVID_POP("Vivid Pop", "POP", Color(0xFFFF3366), Color(0xFF00E5FF)),
    BLEACH_BYPASS("Bleach Bypass", "BLCH", Color(0xFF495057), Color(0xFFA6A29A)),
    // Pro-Exclusive Cinema LUTs (inspired by DaVinci Resolve / ARRI / Fujifilm)
    ARRI_LOG_C("ARRI LogC Film", "ARRI", Color(0xFF334155), Color(0xFF94A3B8), isPro = true),
    FUJI_ETERNA("Fuji Eterna", "ETRNA", Color(0xFF2D6A4F), Color(0xFF95D5B2), isPro = true),
    MOODY_TEAL("Moody Teal", "MOODY", Color(0xFF0F2027), Color(0xFF2C5364), isPro = true),
    SCIFI_MATRIX("Sci-Fi Matrix", "SCIFI", Color(0xFF003B00), Color(0xFF00FF41), isPro = true),
    VINTAGE_70S("Vintage 70s", "70S", Color(0xFFD97706), Color(0xFF78350F), isPro = true),
    HIGH_KEY_CLEAN("High-Key Commercial", "HIKEY", Color(0xFFE0F2FE), Color(0xFFFDE68A), isPro = true),
}

enum class AutoGradeMode(val label: String, val subtitle: String) {
    BALANCED("Auto Balance", "True WB & dynamic range"),
    HOLLYWOOD("Blockbuster", "Teal-orange cinema punch"),
    WARM_CINEMA("Film Warm", "Kodak highlight roll-off"),
    MOODY_THRILLER("Moody", "Deep shadows & cool tone"),
    BROADCAST("Broadcast", "Crisp clean studio HDR"),
}

enum class StudioGradeCategory(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    FILM("Film Stock"),
    MOOD("Mood"),
    STUDIO("Studio"),
}

data class StudioGradeProfile(
    val id: String,
    val name: String,
    val studioRef: String,
    val category: StudioGradeCategory,
    val description: String,
    val swatchA: Color,
    val swatchB: Color,
    val grade: ColorGradeState,
    val isPro: Boolean = false,
)

val StudioGradeProfiles = listOf(
    StudioGradeProfile(
        id = "dune_epic",
        name = "Dune Desert",
        studioRef = "SCI-FI EPIC",
        category = StudioGradeCategory.MOVIES,
        description = "Warm ochre sands, softened blacks, vast theatrical vignette.",
        swatchA = Color(0xFFD49A5A),
        swatchB = Color(0xFF4A3728),
        grade = ColorGradeState(
            exposure = 0.04f,
            contrast = 0.16f,
            saturation = -0.10f,
            temperature = 0.34f,
            tint = 0.05f,
            fade = 0.09f,
            vignette = 0.36f,
            redGain = 1.07f,
            greenGain = 1.01f,
            blueGain = 0.86f,
            lutPreset = LutPreset.GOLDEN_HOUR,
        ),
    ),
    StudioGradeProfile(
        id = "blockbuster_to",
        name = "Teal & Orange",
        studioRef = "HOLLYWOOD",
        category = StudioGradeCategory.MOVIES,
        description = "Classic cinema skin-tone warmth set against cool steel shadows.",
        swatchA = Color(0xFF0A8A9C),
        swatchB = Color(0xFFFF7A29),
        grade = ColorGradeState(
            exposure = 0.02f,
            contrast = 0.22f,
            saturation = 0.14f,
            temperature = 0.10f,
            tint = -0.02f,
            fade = 0.03f,
            vignette = 0.26f,
            redGain = 1.06f,
            greenGain = 1.0f,
            blueGain = 0.96f,
            lutPreset = LutPreset.TEAL_ORANGE,
        ),
    ),
    StudioGradeProfile(
        id = "oppenheimer_bw",
        name = "IMAX Silver B&W",
        studioRef = "70MM MONO",
        category = StudioGradeCategory.MOVIES,
        description = "High-density silver-gelatin monochrome with deep dramatic shadows.",
        swatchA = Color(0xFF1A1D24),
        swatchB = Color(0xFFE5E7EB),
        grade = ColorGradeState(
            exposure = -0.04f,
            contrast = 0.34f,
            saturation = -1f,
            fade = 0.04f,
            vignette = 0.42f,
            lutPreset = LutPreset.NOIR_BW,
        ),
    ),
    StudioGradeProfile(
        id = "fincher_thriller",
        name = "Fincher Green",
        studioRef = "THRILLER",
        category = StudioGradeCategory.MOVIES,
        description = "Cool emerald undertones, tight shadows, surgical suspense look.",
        swatchA = Color(0xFF1A3A3A),
        swatchB = Color(0xFF4F7A6E),
        isPro = true,
        grade = ColorGradeState(
            exposure = -0.14f,
            contrast = 0.26f,
            saturation = -0.22f,
            temperature = -0.20f,
            tint = -0.16f,
            fade = 0.04f,
            vignette = 0.44f,
            redGain = 0.92f,
            greenGain = 1.06f,
            blueGain = 0.98f,
            lutPreset = LutPreset.MOODY_TEAL,
        ),
    ),
    StudioGradeProfile(
        id = "blade_runner",
        name = "Neon Cyberpunk",
        studioRef = "ANAMORPHIC",
        category = StudioGradeCategory.MOVIES,
        description = "Electric cyan & magenta night contrast with luminous highlights.",
        swatchA = Color(0xFF00E5FF),
        swatchB = Color(0xFFC026D3),
        isPro = true,
        grade = ColorGradeState(
            exposure = -0.06f,
            contrast = 0.28f,
            saturation = 0.26f,
            temperature = -0.24f,
            tint = 0.22f,
            fade = 0.02f,
            vignette = 0.38f,
            redGain = 1.02f,
            greenGain = 0.94f,
            blueGain = 1.12f,
            lutPreset = LutPreset.CYBER_NEON,
        ),
    ),
    StudioGradeProfile(
        id = "kodak_theatrical",
        name = "Kodak 2383",
        studioRef = "35MM PRINT",
        category = StudioGradeCategory.FILM,
        description = "Iconic release-print film curve, rich contrast, golden midtones.",
        swatchA = Color(0xFFC79B4D),
        swatchB = Color(0xFF284B63),
        grade = ColorGradeState(
            exposure = 0.02f,
            contrast = 0.14f,
            saturation = 0.08f,
            temperature = 0.14f,
            fade = 0.06f,
            vignette = 0.22f,
            lutPreset = LutPreset.KODAK_2383,
        ),
    ),
    StudioGradeProfile(
        id = "fuji_eterna_studio",
        name = "Fuji Eterna",
        studioRef = "ARTHOUSE",
        category = StudioGradeCategory.FILM,
        description = "Soft pastel shadows, natural silky skin tones, understated elegance.",
        swatchA = Color(0xFF2D6A4F),
        swatchB = Color(0xFFA7F3D0),
        isPro = true,
        grade = ColorGradeState(
            exposure = 0.05f,
            contrast = -0.06f,
            saturation = -0.08f,
            temperature = 0.04f,
            tint = -0.04f,
            fade = 0.11f,
            vignette = 0.14f,
            lutPreset = LutPreset.FUJI_ETERNA,
        ),
    ),
    StudioGradeProfile(
        id = "portra_warm",
        name = "Portra 400",
        studioRef = "ANALOG",
        category = StudioGradeCategory.FILM,
        description = "Creamy sunlit warmth with lifted milky shadows and gentle grain mood.",
        swatchA = Color(0xFFF6C28B),
        swatchB = Color(0xFF8E6C5E),
        grade = ColorGradeState(
            exposure = 0.08f,
            brightness = 0.04f,
            contrast = -0.08f,
            saturation = 0.06f,
            temperature = 0.22f,
            tint = 0.06f,
            fade = 0.13f,
            vignette = 0.12f,
            lutPreset = LutPreset.MATTE_FILM,
        ),
    ),
    StudioGradeProfile(
        id = "arri_alexa_master",
        name = "ARRI Alexa",
        studioRef = "LOGC MASTER",
        category = StudioGradeCategory.STUDIO,
        description = "Flagship commercial color science with wide clean tonal latitude.",
        swatchA = Color(0xFF334155),
        swatchB = Color(0xFFCBD5E1),
        isPro = true,
        grade = ColorGradeState(
            exposure = 0.04f,
            contrast = 0.12f,
            saturation = -0.04f,
            temperature = 0.03f,
            fade = 0.07f,
            vignette = 0.16f,
            lutPreset = LutPreset.ARRI_LOG_C,
        ),
    ),
    StudioGradeProfile(
        id = "netflix_hdr",
        name = "Streaming HDR",
        studioRef = "BROADCAST",
        category = StudioGradeCategory.STUDIO,
        description = "Crisp, ultra-clean Rec.709 punch built for 4K TVs & OLED screens.",
        swatchA = Color(0xFFE11D48),
        swatchB = Color(0xFF1E293B),
        isPro = true,
        grade = ColorGradeState(
            exposure = 0.06f,
            contrast = 0.20f,
            saturation = 0.18f,
            temperature = 0.04f,
            fade = 0f,
            vignette = 0.10f,
            lutPreset = LutPreset.HIGH_KEY_CLEAN,
        ),
    ),
    StudioGradeProfile(
        id = "a24_indie",
        name = "A24 Indie",
        studioRef = "MATTE MOOD",
        category = StudioGradeCategory.MOOD,
        description = "Intimate faded shadows, nostalgic warmth, poetic cinema softness.",
        swatchA = Color(0xFF6B705C),
        swatchB = Color(0xFFDDB892),
        grade = ColorGradeState(
            exposure = -0.02f,
            contrast = -0.04f,
            saturation = -0.18f,
            temperature = 0.12f,
            tint = 0.04f,
            fade = 0.18f,
            vignette = 0.28f,
            lutPreset = LutPreset.MATTE_FILM,
        ),
    ),
    StudioGradeProfile(
        id = "bleach_war",
        name = "Bleach Bypass",
        studioRef = "GRITTY EPIC",
        category = StudioGradeCategory.MOOD,
        description = "Desaturated metallic grit with hard punchy contrast & raw texture.",
        swatchA = Color(0xFF374151),
        swatchB = Color(0xFF9CA3AF),
        grade = ColorGradeState(
            exposure = -0.06f,
            contrast = 0.30f,
            saturation = -0.34f,
            temperature = -0.08f,
            fade = 0.02f,
            vignette = 0.34f,
            lutPreset = LutPreset.BLEACH_BYPASS,
        ),
    ),
    StudioGradeProfile(
        id = "vintage_70s_studio",
        name = "70s Super 8",
        studioRef = "RETRO GOLD",
        category = StudioGradeCategory.FILM,
        description = "Sun-drenched amber tones, nostalgic softness, vintage film character.",
        swatchA = Color(0xFFD97706),
        swatchB = Color(0xFF78350F),
        isPro = true,
        grade = ColorGradeState(
            exposure = 0.06f,
            contrast = 0.06f,
            saturation = 0.12f,
            temperature = 0.28f,
            fade = 0.15f,
            vignette = 0.32f,
            lutPreset = LutPreset.VINTAGE_70S,
        ),
    ),
)

enum class AspectRatioPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_9_16("9:16", 9f / 16f),
    RATIO_1_1("1:1", 1f),
    RATIO_4_5("4:5", 4f / 5f),
    RATIO_239_1("2.39:1", 2.39f),
}

enum class OverlayPosition(val label: String) {
    TOP("Top"),
    CENTER("Center"),
    LOWER_THIRD("Lower 3rd"),
}

enum class OverlayStyle(val label: String) {
    CINEMA_TITLE("Cinema"),
    SUBTITLE("Subtitle"),
    HOOK_BOLD("Bold Hook"),
    MINIMAL_MONO("Mono"),
}

enum class GuideOverlayMode(val label: String) {
    NONE("Off"),
    RULE_OF_THIRDS("3×3 Grid"),
    REELS_SAFE("Safe Zone"),
    CINEMA_SCOPE("2.39 Scope"),
}

enum class SpeedRampPreset(
    val label: String,
    val speed: Float,
    val description: String,
    val isPro: Boolean = false,
) {
    NORMAL("Linear 1x", 1.0f, "Natural real-time pacing"),
    HERO_SLOW("Hero 0.5x", 0.5f, "Dramatic slow-motion reveal"),
    DREAMY("Cinema 0.8x", 0.8f, "Smooth filmic motion drag"),
    MONTAGE("Montage 1.35x", 1.35f, "Energetic social rhythm"),
    HYPER("Hyper 2.5x", 2.5f, "Fast-forward transition", isPro = true),
    BULLET("Bullet 0.3x", 0.3f, "Ultra slow-motion impact", isPro = true),
}

enum class ExportResolution(
    val label: String,
    val shortBadge: String,
    val targetHeight: Int?,
    val isPro: Boolean = false,
) {
    UHD_4K("4K UHD", "2160p", 2160, isPro = true),
    QHD_2K("2K QHD", "1440p", 1440, isPro = true),
    P1080("1080p HD", "FHD", 1080, isPro = false),
    P720("720p HD", "HD", 720, isPro = false),
    P480("480p Fast", "SD", 480, isPro = false),
    SOURCE("Source", "RAW", null, isPro = false),
}

enum class ExportCodec(val label: String, val mimeType: String, val isPro: Boolean = false) {
    H264("H.264 Universal", "video/avc", isPro = false),
    HEVC("HEVC / H.265", "video/hevc", isPro = true),
}

enum class ExportQuality(val label: String, val bitrateFactor: Float, val isPro: Boolean = false) {
    STANDARD("Standard", 1.0f, isPro = false),
    HIGH("High Master", 1.65f, isPro = false),
    CINEMA("Cinema Max", 2.6f, isPro = true),
}

enum class SubscriptionTier(
    val displayName: String,
    val priceLabel: String,
    val billingNote: String,
    val badge: String?,
    val isPro: Boolean,
) {
    FREE(
        displayName = "Free Studio",
        priceLabel = "$0",
        billingNote = "Forever free",
        badge = null,
        isPro = false,
    ),
    PRO_MONTHLY(
        displayName = "Pro Monthly",
        priceLabel = "$9.99",
        billingNote = "per month",
        badge = "POPULAR",
        isPro = true,
    ),
    PRO_ANNUAL(
        displayName = "Pro Annual",
        priceLabel = "$79.99",
        billingNote = "$6.66/mo • 7-day free trial",
        badge = "SAVE 33%",
        isPro = true,
    ),
    PRO_LIFETIME(
        displayName = "Founder Lifetime",
        priceLabel = "$149.99",
        billingNote = "one-time unlock",
        badge = "BEST VALUE",
        isPro = true,
    ),
}

data class ProEntitlementState(
    val tier: SubscriptionTier = SubscriptionTier.FREE,
    val aiPromptsUsedToday: Int = 0,
    val dailyFreePromptLimit: Int = 5,
    val watermarkEnabled: Boolean = true,
    val autoExportAfterMaster: Boolean = false,
    val trialActivated: Boolean = false,
    val isLaunchPromoActive: Boolean = false,
    val launchPromoDaysRemaining: Int = 0,
    val launchPromoEndLabel: String = "May 22, 2027",
) {
    val isPro: Boolean get() = tier.isPro || isLaunchPromoActive
    val hasPaidPlan: Boolean get() = tier.isPro
    val remainingFreePrompts: Int get() = (dailyFreePromptLimit - aiPromptsUsedToday).coerceAtLeast(0)
    val canRunAiPrompt: Boolean get() = isPro || remainingFreePrompts > 0
}

data class ExportOptions(
    val resolution: ExportResolution = ExportResolution.P1080,
    val codec: ExportCodec = ExportCodec.H264,
    val quality: ExportQuality = ExportQuality.HIGH,
    val includeWatermark: Boolean = false,
)

data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long = 0L,
    val endMs: Long = 4000L,
    val position: OverlayPosition = OverlayPosition.LOWER_THIRD,
    val style: OverlayStyle = OverlayStyle.SUBTITLE,
    val colorHex: String = "#FFFFFF",
)

data class CutSegment(
    val id: String = UUID.randomUUID().toString(),
    val startMs: Long,
    val endMs: Long,
    val label: String,
    val reason: String = "",
    val enabled: Boolean = true,
)

data class ColorGradeState(
    val brightness: Float = 0f,    // -1..1
    val contrast: Float = 0f,      // -1..1
    val saturation: Float = 0f,    // -1..1
    val exposure: Float = 0f,      // -1..1
    val temperature: Float = 0f,   // -1..1 (negative cool, positive warm)
    val tint: Float = 0f,          // -1..1 (negative green, positive magenta)
    val fade: Float = 0f,          // 0..0.4 (lifted blacks / film matte)
    val vignette: Float = 0f,      // 0..1 (cinema edge darkening)
    val redGain: Float = 1f,       // 0.5..1.5
    val greenGain: Float = 1f,     // 0.5..1.5
    val blueGain: Float = 1f,      // 0.5..1.5
    val lutPreset: LutPreset = LutPreset.NONE,
) {
    val isDefault: Boolean
        get() = brightness == 0f &&
            contrast == 0f &&
            saturation == 0f &&
            exposure == 0f &&
            temperature == 0f &&
            tint == 0f &&
            fade == 0f &&
            vignette == 0f &&
            redGain == 1f &&
            greenGain == 1f &&
            blueGain == 1f &&
            lutPreset == LutPreset.NONE
}

data class CustomLutPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val grade: ColorGradeState,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class TransformState(
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.ORIGINAL,
    val rotationDegrees: Int = 0, // 0, 90, 180, 270
    val zoomScale: Float = 1f,    // 1.0..2.5
    val flipHorizontal: Boolean = false,
) {
    val isDefault: Boolean
        get() = aspectRatio == AspectRatioPreset.ORIGINAL &&
            rotationDegrees == 0 &&
            zoomScale == 1f &&
            !flipHorizontal
}

data class AudioState(
    val volume: Float = 1f, // 0..1.5
    val muted: Boolean = false,
    val mixPreset: AudioMixPreset = AudioMixPreset.NATURAL,
)

data class VideoEditState(
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L, // 0 means full duration until initialized
    val playbackSpeed: Float = 1f, // 0.25..4.0
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val colorGrade: ColorGradeState = ColorGradeState(),
    val transform: TransformState = TransformState(),
    val audio: AudioState = AudioState(),
    val overlays: List<TextOverlayItem> = emptyList(),
    val segments: List<CutSegment> = emptyList(),
    val soundCues: List<SoundCueItem> = emptyList(),
) {
    fun hasActiveEdits(sourceDurationMs: Long): Boolean {
        val trimmed = trimStartMs > 100L || (sourceDurationMs > 0L && trimEndMs in 1L until (sourceDurationMs - 100L))
        return trimmed ||
            playbackSpeed != 1f ||
            fadeInMs > 0L ||
            fadeOutMs > 0L ||
            !colorGrade.isDefault ||
            !transform.isDefault ||
            audio.muted ||
            audio.volume != 1f ||
            audio.mixPreset != AudioMixPreset.NATURAL ||
            overlays.isNotEmpty() ||
            soundCues.isNotEmpty()
    }

    fun activeBadgeCount(sourceDurationMs: Long): Int {
        var count = 0
        if (trimStartMs > 100L || (sourceDurationMs > 0L && trimEndMs in 1L until (sourceDurationMs - 100L))) count++
        if (playbackSpeed != 1f) count++
        if (fadeInMs > 0L || fadeOutMs > 0L) count++
        if (!colorGrade.isDefault) count++
        if (!transform.isDefault) count++
        if (audio.muted || audio.volume != 1f || audio.mixPreset != AudioMixPreset.NATURAL) count++
        if (overlays.isNotEmpty()) count++
        if (soundCues.isNotEmpty()) count++
        return count
    }
}

data class AnalysisMarker(
    val timestampMs: Long,
    val category: String,
    val note: String,
)

data class VideoAnalysisReport(
    val summary: String,
    val pacingScore: Int,
    val lightingScore: Int,
    val framingScore: Int,
    val hookScore: Int,
    val colorCritique: String,
    val audioStrategy: String,
    val directorThinking: String,
    val markers: List<AnalysisMarker>,
    val suggestedPrompts: List<String>,
)

data class PromptChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" or "assistant"
    val text: String,
    val reasoning: String = "",
    val appliedSummary: List<String> = emptyList(),
    val timestampMs: Long = System.currentTimeMillis(),
)

data class VideoMetadataInfo(
    val durationMs: Long = 0L,
    val width: Int = 1920,
    val height: Int = 1080,
    val bitrateBps: Long = 0L,
    val rotationDegrees: Int = 0,
    val mimeType: String = "video/mp4",
    val fileSizeBytes: Long = 0L,
) {
    val displayWidth: Int
        get() = if (rotationDegrees % 180 != 0) height else width

    val displayHeight: Int
        get() = if (rotationDegrees % 180 != 0) width else height
}

data class VideoProject(
    val id: String,
    val title: String,
    val sourceUri: String,
    val thumbnailPath: String?,
    val metadata: VideoMetadataInfo,
    val editState: VideoEditState,
    val analysis: VideoAnalysisReport?,
    val chatHistory: List<PromptChatMessage>,
    val updatedAtMs: Long,
    val createdAtMs: Long,
)

data class ExportRecord(
    val id: String,
    val projectId: String,
    val title: String,
    val outputPath: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val lutCode: String,
    val codecLabel: String = "H.264",
    val createdAtMs: Long,
)

data class PromptRecipe(
    val id: String,
    val title: String,
    val category: String,
    val badge: String,
    val prompt: String,
    val isPro: Boolean = false,
)

val DefaultPromptRecipes = listOf(
    PromptRecipe(
        id = "cinema_kodak",
        title = "Kodak 2383 Cinema",
        category = "Grade",
        badge = "FILM",
        prompt = "Give this video a rich Kodak 2383 theatrical film grade with slightly lifted contrast, warm golden highlights, 2.39:1 cinemascope framing, subtle 0.9x pacing, and a centered opening title.",
    ),
    PromptRecipe(
        id = "reels_viral",
        title = "9:16 Viral Hook",
        category = "Social",
        badge = "REELS",
        prompt = "Optimize this video for vertical 9:16 Reels: trim off dead opening air, boost vibrancy and crispness, add a bold high-impact hook caption for the first 3 seconds, and pace it at 1.15x.",
    ),
    PromptRecipe(
        id = "arri_cinema_4k",
        title = "ARRI Commercial Master",
        category = "Pro",
        badge = "PRO 4K",
        isPro = true,
        prompt = "Grade this like a flagship ARRI LogC commercial master: crisp exposure balance, subtle film fade, gentle vignette, 16:9 framing, clean 0.85x motion drag, minimal lower-third title, and full director critique.",
    ),
    PromptRecipe(
        id = "noir_doc",
        title = "Noir Documentary",
        category = "Mood",
        badge = "B&W",
        prompt = "Transform this into a dramatic high-contrast Noir black-and-white documentary cut with slightly lowered exposure, 16:9 framing, subtle vignette, and a clean minimal mono lower-third caption.",
    ),
    PromptRecipe(
        id = "fuji_travel",
        title = "Fuji Eterna Film",
        category = "Pro",
        badge = "PRO LUT",
        isPro = true,
        prompt = "Apply a soft Fujifilm Eterna cinema grade with gentle matte fade, balanced skin tones, smooth 0.85x pacing, subtle fade-in/fade-out, and write a poetic travel lower-third caption.",
    ),
    PromptRecipe(
        id = "director_audit",
        title = "Full Director Critique",
        category = "Think",
        badge = "AI",
        prompt = "Act as a senior film editor and colorist. Analyze every visible frame for lighting, framing, pacing, hook strength, and color balance, give clickable timestamps, and apply your best balanced pro polish.",
    ),
)
