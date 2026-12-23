package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Shared Obsidian Dark Neutrals
val ObsidianBg = Color(0xFF0B0D12)
val ObsidianSurface = Color(0xFF121621)
val ObsidianSurfaceElevated = Color(0xFF191F2E)
val ObsidianSurfaceHigh = Color(0xFF21293B)
val ObsidianBorder = Color(0xFF283248)
val ObsidianTextPrimary = Color(0xFFF4F6FB)
val ObsidianTextSecondary = Color(0xFF9AA5BD)
val ObsidianTextMuted = Color(0xFF6B7794)

// Semantic 4-Stage Mastery Colors
val StageOneshotColor = Color(0xFF38BDF8) // Sky Blue
val StageNotesColor = Color(0xFFA78BFA)   // Violet
val StageDppColor = Color(0xFFFBBF24)     // Amber
val StagePyqsColor = Color(0xFF34D399)    // Emerald

// Feedback Colors
val LakshyaSuccess = Color(0xFF22C55E)
val LakshyaWarning = Color(0xFFF59E0B)
val LakshyaDanger = Color(0xFFEF4444)

enum class AccentThemePreset(
    val id: String,
    val label: String,
    val primary: Color,
    val secondary: Color,
    val container: Color,
    val onPrimary: Color
) {
    ARCHER_GOLD(
        id = "ARCHER_GOLD",
        label = "Archer Gold",
        primary = Color(0xFFFFB020),
        secondary = Color(0xFFFF6B2C),
        container = Color(0xFF3A290D),
        onPrimary = Color(0xFF1A1100)
    ),
    ELECTRIC_CYAN(
        id = "ELECTRIC_CYAN",
        label = "Electric Cyan",
        primary = Color(0xFF22D3EE),
        secondary = Color(0xFF3B82F6),
        container = Color(0xFF0C2B36),
        onPrimary = Color(0xFF001C24)
    ),
    EMERALD_FOCUS(
        id = "EMERALD_FOCUS",
        label = "Emerald Focus",
        primary = Color(0xFF10B981),
        secondary = Color(0xFF06B6D4),
        container = Color(0xFF0B2E22),
        onPrimary = Color(0xFF002116)
    ),
    CRIMSON_DRIVE(
        id = "CRIMSON_DRIVE",
        label = "Crimson Drive",
        primary = Color(0xFFF43F5E),
        secondary = Color(0xFFFB923C),
        container = Color(0xFF3B131D),
        onPrimary = Color(0xFF2A0009)
    ),
    VIOLET_PULSE(
        id = "VIOLET_PULSE",
        label = "Violet Pulse",
        primary = Color(0xFFA78BFA),
        secondary = Color(0xFFEC4899),
        container = Color(0xFF241B40),
        onPrimary = Color(0xFF160B36)
    );

    companion object {
        fun fromId(id: String?): AccentThemePreset =
            entries.firstOrNull { it.id == id } ?: ARCHER_GOLD
    }
}

val SubjectPaletteColors = listOf(
    Color(0xFFFFB020),
    Color(0xFF22D3EE),
    Color(0xFFA78BFA),
    Color(0xFF34D399),
    Color(0xFFF43F5E),
    Color(0xFF60A5FA),
    Color(0xFFFB923C),
    Color(0xFFE879F9)
)
