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

        val isDark = ThemeModeState.shouldUseDarkTheme()

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = accentPreset.onPrimary,
            primaryContainer = container,
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = accentPreset.onSecondary,
            secondaryContainer = ObsidianSurfaceHigh,
            onSecondaryContainer = ObsidianTextPrimary,
            tertiary = StageOneshotColor,
            background = ObsidianBg,
            onBackground = ObsidianTextPrimary,
            surface = ObsidianSurface,
            onSurface = ObsidianTextPrimary,
            surfaceVariant = ObsidianSurfaceElevated,
            onSurfaceVariant = ObsidianTextMuted,
            surfaceContainerLowest = ObsidianBg,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianSurfaceElevated,
            surfaceContainerHigh = ObsidianSurfaceHigh,
            surfaceContainerHighest = Color(0xFF283044),
            outline = ObsidianBorder,
            outlineVariant = Color(0xFF1F2738),
            error = LakshyaDanger,
            onError = Color.White
        )
    } else {
        androidx.compose.material3.lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE2E8F0),
            onSecondaryContainer = Color(0xFF0F172A),
            tertiary = StageOneshotColor,
            background = Color(0xFFF8FAFC),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF475569),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF8FAFC),
            surfaceContainer = Color(0xFFF1F5F9),
            surfaceContainerHigh = Color(0xFFE2E8F0),
            surfaceContainerHighest = Color(0xFFCBD5E1),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = LakshyaDanger,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val extra = LakshyaExtraColors(
        accentPreset = accentPreset,
        primaryAccent = primary,
        secondaryAccent = secondary,
        cardBorder = if (isDark) ObsidianBorder else Color(0xFFE2E8F0),
        surfaceElevated = if (isDark) ObsidianSurfaceElevated else Color(0xFFFFFFFF),
        surfaceHigh = if (isDark) ObsidianSurfaceHigh else Color(0xFFF1F5F9),
        textMuted = if (isDark) ObsidianTextMuted else Color(0xFF64748B)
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
            shapes = LakshyaShapes,
            content = content
        )
    }
}
