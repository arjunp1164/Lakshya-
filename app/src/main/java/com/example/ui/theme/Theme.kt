package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class LakshyaExtraColors(
    val accentPreset: AccentThemePreset,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val cardBorder: Color,
    val surfaceElevated: Color,
    val surfaceHigh: Color,
    val textMuted: Color,
    val stageOneshot: Color = StageOneshotColor,
    val stageNotes: Color = StageNotesColor,
    val stageDpp: Color = StageDppColor,
    val stagePyqs: Color = StagePyqsColor,
    val success: Color = LakshyaSuccess,
    val warning: Color = LakshyaWarning,
    val danger: Color = LakshyaDanger
)

val LocalLakshyaColors = staticCompositionLocalOf {
    LakshyaExtraColors(
        accentPreset = AccentThemePreset.ARCHER_GOLD,
        primaryAccent = AccentThemePreset.ARCHER_GOLD.primary,
        secondaryAccent = AccentThemePreset.ARCHER_GOLD.secondary,
        cardBorder = ObsidianBorder,
        surfaceElevated = ObsidianSurfaceElevated,
        surfaceHigh = ObsidianSurfaceHigh,
        textMuted = ObsidianTextMuted
    )
}

val LakshyaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LakshyaTheme(
    accentPreset: AccentThemePreset = AccentThemePreset.ARCHER_GOLD,
    content: @Composable () -> Unit
) {
    val primary by animateColorAsState(accentPreset.primary, tween(350), label = "primary")
    val secondary by animateColorAsState(accentPreset.secondary, tween(350), label = "secondary")
    val container by animateColorAsState(accentPreset.container, tween(350), label = "container")

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = accentPreset.onPrimary,
        primaryContainer = container,
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = accentPreset.onPrimary,
        secondaryContainer = ObsidianSurfaceHigh,
        onSecondaryContainer = ObsidianTextPrimary,
        tertiary = StageOneshotColor,
        background = ObsidianBg,
        onBackground = ObsidianTextPrimary,
        surface = ObsidianSurface,
        onSurface = ObsidianTextPrimary,
        surfaceVariant = ObsidianSurfaceElevated,
        onSurfaceVariant = ObsidianTextSecondary,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = ObsidianSurface,
        surfaceContainer = ObsidianSurfaceElevated,
        surfaceContainerHigh = ObsidianSurfaceHigh,
        surfaceContainerHighest = Color(0xFF283248),
        outline = ObsidianBorder,
        outlineVariant = Color(0xFF1F2739),
        error = LakshyaDanger,
        onError = Color.White
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    val extra = LakshyaExtraColors(
        accentPreset = accentPreset,
        primaryAccent = primary,
        secondaryAccent = secondary,
        cardBorder = ObsidianBorder,
        surfaceElevated = ObsidianSurfaceElevated,
        surfaceHigh = ObsidianSurfaceHigh,
        textMuted = ObsidianTextMuted
    )

    CompositionLocalProvider(LocalLakshyaColors provides extra) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LakshyaTypography,
            shapes = LakshyaShapes,
            content = content
        )
    }
}
