package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalCutmindPalette = staticCompositionLocalOf<CutmindThemePreset> {
    CutmindThemes.Default
}

private val CutmindShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CutmindTheme(
    themePreset: CutmindThemePreset = CutmindThemes.Default,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalCutmindPalette provides themePreset) {
        MaterialTheme(
            colorScheme = themePreset.toColorScheme(),
            typography = CutmindTypography,
            shapes = CutmindShapes,
            content = content,
        )
    }
}

