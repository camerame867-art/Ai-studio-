package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Full 30-theme UI design system directly reflecting the CutMind 30 UI Design Concepts PDF.
 * Each theme defines the four signature tokens (Base, Accent, Surface, Ink) and automatically
 * derives harmonious M3 surfaces, containers, borders, and accessible contrast pairs.
 */
data class CutmindThemePreset(
    val id: String,
    val index: Int,
    val name: String,
    val tagline: String,
    val isDark: Boolean,
    val base: Color,
    val accent: Color,
    val surface: Color,
    val ink: Color,
) {
    val elevated: Color
        get() = if (isDark) lerp(surface, Color.White, 0.06f) else lerp(surface, Color.White, 0.45f)

    val highest: Color
        get() = if (isDark) lerp(surface, Color.White, 0.12f) else lerp(surface, ink, 0.05f)

    val outline: Color
        get() = if (isDark) lerp(surface, Color.White, 0.16f) else lerp(surface, ink, 0.14f)

    val outlineSubtle: Color
        get() = if (isDark) lerp(surface, Color.White, 0.08f) else lerp(surface, ink, 0.07f)

    val inkPrimary: Color
        get() = if (isDark) Color(0xFFF3F6FA) else ink

    val inkSecondary: Color
        get() = if (isDark) lerp(Color(0xFFF3F6FA), base, 0.36f) else lerp(ink, base, 0.38f)

    val inkMuted: Color
        get() = if (isDark) lerp(Color(0xFFF3F6FA), base, 0.56f) else lerp(ink, base, 0.55f)

    val onAccent: Color
        get() = if (accent.luminance() > 0.46f) Color(0xFF101318) else Color(0xFFFFFFFF)

    val accentContainer: Color
        get() = if (isDark) lerp(base, accent, 0.24f) else lerp(base, accent, 0.16f)

    val onAccentContainer: Color
        get() = if (isDark) lerp(accent, Color.White, 0.55f) else lerp(accent, Color(0xFF0E1116), 0.35f)

    val secondary: Color
        get() = if (isDark) Color(0xFFFFB020) else lerp(accent, Color(0xFFD97706), 0.42f)

    val secondaryContainer: Color
        get() = if (isDark) lerp(base, secondary, 0.22f) else lerp(base, secondary, 0.16f)

    val onSecondary: Color
        get() = if (secondary.luminance() > 0.46f) Color(0xFF1F1400) else Color.White

    val onSecondaryContainer: Color
        get() = if (isDark) lerp(secondary, Color.White, 0.52f) else lerp(secondary, Color(0xFF1E1400), 0.35f)

    fun toColorScheme(): ColorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = lerp(accent, Color(0xFFA78BFA), 0.55f),
            onTertiary = Color(0xFF120C2B),
            tertiaryContainer = lerp(base, Color(0xFFA78BFA), 0.22f),
            onTertiaryContainer = Color(0xFFE5DEFF),
            background = base,
            onBackground = inkPrimary,
            surface = surface,
            onSurface = inkPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = inkSecondary,
            surfaceContainerLowest = base,
            surfaceContainerLow = lerp(base, surface, 0.65f),
            surfaceContainer = surface,
            surfaceContainerHigh = elevated,
            surfaceContainerHighest = highest,
            outline = outline,
            outlineVariant = outlineSubtle,
            error = Color(0xFFFF5A76),
            onError = Color.White,
            errorContainer = Color(0xFF47111D),
            onErrorContainer = Color(0xFFFFD9DF),
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = lerp(accent, Color(0xFF6366F1), 0.5f),
            onTertiary = Color.White,
            tertiaryContainer = lerp(base, Color(0xFF6366F1), 0.14f),
            onTertiaryContainer = Color(0xFF1E1B4B),
            background = base,
            onBackground = inkPrimary,
            surface = surface,
            onSurface = inkPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = inkSecondary,
            surfaceContainerLowest = lerp(base, Color.White, 0.6f),
            surfaceContainerLow = base,
            surfaceContainer = surface,
            surfaceContainerHigh = elevated,
            surfaceContainerHighest = highest,
            outline = outline,
            outlineVariant = outlineSubtle,
            error = Color(0xFFD92D4B),
            onError = Color.White,
            errorContainer = Color(0xFFFFE4E8),
            onErrorContainer = Color(0xFF4A0D18),
        )
    }
}

object CutmindThemes {
    val All: List<CutmindThemePreset> = listOf(
        CutmindThemePreset(
            id = "midnight_luxe", index = 1, name = "Midnight Luxe",
            tagline = "Premium dark studio", isDark = true,
            base = Color(0xFF111214), accent = Color(0xFFCCA35B),
            surface = Color(0xFF1E1F22), ink = Color(0xFF1F2430),
        ),
        CutmindThemePreset(
            id = "lavender_dream", index = 2, name = "Lavender Dream",
            tagline = "Soft creative workspace", isDark = false,
            base = Color(0xFFF6F3FF), accent = Color(0xFF8B63CE),
            surface = Color(0xFFEAE2FA), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "electric_pulse", index = 3, name = "Electric Pulse",
            tagline = "Futuristic editing suite", isDark = true,
            base = Color(0xFF0A1019), accent = Color(0xFF16B8FF),
            surface = Color(0xFF142131), ink = Color(0xFF222832),
        ),
        CutmindThemePreset(
            id = "neo_pop", index = 4, name = "Neo Pop",
            tagline = "Colourful creator playground", isDark = false,
            base = Color(0xFFFFF5EC), accent = Color(0xFFFF6647),
            surface = Color(0xFFFCE2CD), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "pure_canvas", index = 5, name = "Pure Canvas",
            tagline = "Minimal professional editor", isDark = false,
            base = Color(0xFFF7F7F5), accent = Color(0xFF292927),
            surface = Color(0xFFE9E9E3), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "sunset_soul", index = 6, name = "Sunset Soul",
            tagline = "Warm and expressive", isDark = false,
            base = Color(0xFFFFF3EC), accent = Color(0xFFE86F4D),
            surface = Color(0xFFFDE0D0), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "forest_flow", index = 7, name = "Forest Flow",
            tagline = "Natural, calm workspace", isDark = false,
            base = Color(0xFFF1F7F1), accent = Color(0xFF4F7456),
            surface = Color(0xFFDDEADD), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "glass_house", index = 8, name = "Glass House",
            tagline = "Light glass-inspired UI", isDark = false,
            base = Color(0xFFEEF6FC), accent = Color(0xFF3982BD),
            surface = Color(0xFFD7E8F5), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "cyber_noir", index = 9, name = "Cyber Noir",
            tagline = "Neon creative lab", isDark = true,
            base = Color(0xFF120C16), accent = Color(0xFFEC48B0),
            surface = Color(0xFF271B2E), ink = Color(0xFF222832),
        ),
        CutmindThemePreset(
            id = "cherry_crush", index = 10, name = "Cherry Crush",
            tagline = "Bold and energetic", isDark = false,
            base = Color(0xFFFFF2F4), accent = Color(0xFFD42C4E),
            surface = Color(0xFFFADDE2), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "ocean_blue", index = 11, name = "Ocean Blue",
            tagline = "Trustworthy blue studio", isDark = false,
            base = Color(0xFFF0F5FC), accent = Color(0xFF1E5EA0),
            surface = Color(0xFFD9E6F4), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "retro_club", index = 12, name = "Retro Club",
            tagline = "Retro creative desk", isDark = false,
            base = Color(0xFFFAF2E3), accent = Color(0xFFC2721F),
            surface = Color(0xFFEEDDC0), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "nordic_space", index = 13, name = "Nordic Space",
            tagline = "Quiet Scandinavian design", isDark = false,
            base = Color(0xFFF5F3EE), accent = Color(0xFF8C7E6B),
            surface = Color(0xFFE7E2D8), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "candy_cloud", index = 14, name = "Candy Cloud",
            tagline = "Playful pastel studio", isDark = false,
            base = Color(0xFFFFF3F9), accent = Color(0xFFD96EA3),
            surface = Color(0xFFFCE0ED), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "editorial", index = 15, name = "Editorial",
            tagline = "Magazine-inspired editor", isDark = false,
            base = Color(0xFFF7F5F0), accent = Color(0xFFC12A27),
            surface = Color(0xFFEBE6DF), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "royal_velvet", index = 16, name = "Royal Velvet",
            tagline = "Rich luxury workspace", isDark = true,
            base = Color(0xFF170D14), accent = Color(0xFFB36682),
            surface = Color(0xFF311F2A), ink = Color(0xFF222832),
        ),
        CutmindThemePreset(
            id = "digital_garden", index = 17, name = "Digital Garden",
            tagline = "Fresh growth-inspired UI", isDark = false,
            base = Color(0xFFF3F8EC), accent = Color(0xFF5D9A3A),
            surface = Color(0xFFDFEBD0), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "soft_tech", index = 18, name = "Soft Tech",
            tagline = "Friendly modern technology", isDark = false,
            base = Color(0xFFF3F3FC), accent = Color(0xFF6F6CCB),
            surface = Color(0xFFE3E3F7), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "monochrome", index = 19, name = "Monochrome",
            tagline = "Timeless black and white", isDark = false,
            base = Color(0xFFF6F6F6), accent = Color(0xFF474747),
            surface = Color(0xFFE6E6E6), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "tropical_pop", index = 20, name = "Tropical Pop",
            tagline = "Fresh summer energy", isDark = false,
            base = Color(0xFFEEFAF6), accent = Color(0xFF009684),
            surface = Color(0xFFD2EFE6), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "aurora", index = 21, name = "Aurora",
            tagline = "Atmospheric gradient studio", isDark = true,
            base = Color(0xFF121024), accent = Color(0xFF937AF2),
            surface = Color(0xFF262343), ink = Color(0xFF222832),
        ),
        CutmindThemePreset(
            id = "coffee_house", index = 22, name = "Coffee House",
            tagline = "Warm earthy workspace", isDark = false,
            base = Color(0xFFF8F1E9), accent = Color(0xFF8C5A34),
            surface = Color(0xFFE8DACB), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "kawaii_studio", index = 23, name = "Kawaii Studio",
            tagline = "Cute and approachable", isDark = false,
            base = Color(0xFFFFF3F7), accent = Color(0xFFEB7FA3),
            surface = Color(0xFFFCDFE8), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "swiss_grid", index = 24, name = "Swiss Grid",
            tagline = "Precise structured layout", isDark = false,
            base = Color(0xFFF6F6F6), accent = Color(0xFFE02B25),
            surface = Color(0xFFE7E7E7), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "chrome_future", index = 25, name = "Chrome Future",
            tagline = "Metallic modern interface", isDark = false,
            base = Color(0xFFEEF2F6), accent = Color(0xFF64829E),
            surface = Color(0xFFD8E1EA), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "desert_bloom", index = 26, name = "Desert Bloom",
            tagline = "Earthy editorial elegance", isDark = false,
            base = Color(0xFFF8F0E8), accent = Color(0xFFB36640),
            surface = Color(0xFFEADACB), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "digital_arcade", index = 27, name = "Digital Arcade",
            tagline = "Playful achievement-led UI", isDark = true,
            base = Color(0xFF101311), accent = Color(0xFFB2EA37),
            surface = Color(0xFF232B24), ink = Color(0xFF222832),
        ),
        CutmindThemePreset(
            id = "glass_pastel", index = 28, name = "Glass Pastel",
            tagline = "Airy translucent interface", isDark = false,
            base = Color(0xFFF0F8F6), accent = Color(0xFF4F9F90),
            surface = Color(0xFFD7EBE7), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "bold_brutalist", index = 29, name = "Bold Brutalist",
            tagline = "Experimental graphic design", isDark = false,
            base = Color(0xFFF8F4E6), accent = Color(0xFF244CD9),
            surface = Color(0xFFE9E2CC), ink = Color(0xFF20222A),
        ),
        CutmindThemePreset(
            id = "signature_cut", index = 30, name = "Signature Cut",
            tagline = "Distinctive CutMind identity", isDark = true,
            base = Color(0xFF101424), accent = Color(0xFFFF6D5A),
            surface = Color(0xFF212842), ink = Color(0xFF222832),
        ),
    )

    val Default: CutmindThemePreset = All.first { it.id == "electric_pulse" }

    fun findById(id: String?): CutmindThemePreset =
        All.firstOrNull { it.id == id } ?: Default
}
