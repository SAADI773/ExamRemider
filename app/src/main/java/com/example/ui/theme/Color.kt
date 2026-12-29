package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Theme — Academic Studio Canvas (Warm Ivory & Midnight Ink)
val IvoryCanvas = Color(0xFFF7F4EE)
val CrispSurface = Color(0xFFFFFFFF)
val SoftSurfaceVariant = Color(0xFFEDE8DE)
val SurfaceContainerHigh = Color(0xFFE5DFD3)
val MidnightInk = Color(0xFF14213D)
val MutedInk = Color(0xFF64748B)
val HairlineOutline = Color(0xFFD7D1C5)
val SubtleOutline = Color(0xFFE6E1D6)

// Dark Theme — Midnight Slate Studio
val DarkCanvas = Color(0xFF0A1120)
val DarkSurface = Color(0xFF121C30)
val DarkSurfaceVariant = Color(0xFF1B2842)
val DarkSurfaceHigh = Color(0xFF233454)
val DarkInk = Color(0xFFF1F5F9)
val DarkMutedInk = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF2B3D5E)
val DarkSubtleOutline = Color(0xFF1F2F4C)

// Secondary / Tertiary / Error anchors
val TealSecondary = Color(0xFF0F766E)
val TealContainer = Color(0xFFCCFBF1)
val OnTealContainer = Color(0xFF115E59)
val DarkTealSecondary = Color(0xFF2DD4BF)
val DarkTealContainer = Color(0xFF115E59)
val DarkOnTealContainer = Color(0xFFCCFBF1)

val AmberTertiary = Color(0xFFB45309)
val AmberContainer = Color(0xFFFEF3C7)
val OnAmberContainer = Color(0xFF92400E)
val DarkAmberTertiary = Color(0xFFFBBF24)
val DarkAmberContainer = Color(0xFF78350F)
val DarkOnAmberContainer = Color(0xFFFEF3C7)

val CrimsonError = Color(0xFFB91C1C)
val CrimsonContainer = Color(0xFFFEE2E2)
val OnCrimsonContainer = Color(0xFF991B1B)
val DarkCrimsonError = Color(0xFFF87171)
val DarkCrimsonContainer = Color(0xFF7F1D1D)
val DarkOnCrimsonContainer = Color(0xFFFEE2E2)

// 4-Stage Reminder Urgency Tokens
val Stage3dAccent = Color(0xFF4F46E5) // Calm Indigo
val Stage3dSoftLight = Color(0xFFEEF2FF)
val Stage3dSoftDark = Color(0xFF262356)

val Stage2dAccent = Color(0xFF0D9488) // Focused Teal
val Stage2dSoftLight = Color(0xFFF0FDFA)
val Stage2dSoftDark = Color(0xFF123B38)

val Stage1dAccent = Color(0xFFD97706) // Warm Amber
val Stage1dSoftLight = Color(0xFFFFFBEB)
val Stage1dSoftDark = Color(0xFF422C0A)

val Stage1hAccent = Color(0xFFDC2626) // Urgent Coral-Crimson
val Stage1hSoftLight = Color(0xFFFEF2F2)
val Stage1hSoftDark = Color(0xFF451616)

// Subject Accent Tokens
val SubjectMath = Color(0xFF4338CA)
val SubjectScience = Color(0xFF0F766E)
val SubjectCs = Color(0xFF0284C7)
val SubjectLanguage = Color(0xFFBE185D)
val SubjectHumanities = Color(0xFFB45309)
val SubjectBusiness = Color(0xFF1D4ED8)
val SubjectMedical = Color(0xFFDC2626)
val SubjectLaw = Color(0xFF6D28D9)
val SubjectGeneral = Color(0xFF334155)

// User-Selectable Accent Palette Swatches
enum class AppAccentPalette(
    val key: String,
    val label: String,
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
    val heroStart: Color,
    val heroEnd: Color
) {
    COBALT(
        key = "cobalt",
        label = "Cobalt",
        lightPrimary = Color(0xFF1D4ED8),
        lightContainer = Color(0xFFDBEAFE),
        lightOnContainer = Color(0xFF1E3A8A),
        darkPrimary = Color(0xFF60A5FA),
        darkContainer = Color(0xFF1E3A8A),
        darkOnContainer = Color(0xFFDBEAFE),
        heroStart = Color(0xFF0E1930),
        heroEnd = Color(0xFF1D4ED8)
    ),
    EMERALD(
        key = "emerald",
        label = "Emerald",
        lightPrimary = Color(0xFF047857),
        lightContainer = Color(0xFFD1FAE5),
        lightOnContainer = Color(0xFF065F46),
        darkPrimary = Color(0xFF34D399),
        darkContainer = Color(0xFF065F46),
        darkOnContainer = Color(0xFFD1FAE5),
        heroStart = Color(0xFF07231C),
        heroEnd = Color(0xFF047857)
    ),
    INDIGO(
        key = "indigo",
        label = "Indigo",
        lightPrimary = Color(0xFF4F46E5),
        lightContainer = Color(0xFFE0E7FF),
        lightOnContainer = Color(0xFF3730A3),
        darkPrimary = Color(0xFFA5B4FC),
        darkContainer = Color(0xFF312E81),
        darkOnContainer = Color(0xFFE0E7FF),
        heroStart = Color(0xFF16143A),
        heroEnd = Color(0xFF4F46E5)
    ),
    AMBER(
        key = "amber",
        label = "Amber",
        lightPrimary = Color(0xFFB45309),
        lightContainer = Color(0xFFFEF3C7),
        lightOnContainer = Color(0xFF92400E),
        darkPrimary = Color(0xFFFBBF24),
        darkContainer = Color(0xFF78350F),
        darkOnContainer = Color(0xFFFEF3C7),
        heroStart = Color(0xFF2B1806),
        heroEnd = Color(0xFFB45309)
    ),
    ROSE(
        key = "rose",
        label = "Rose",
        lightPrimary = Color(0xFFBE123C),
        lightContainer = Color(0xFFFFE4E6),
        lightOnContainer = Color(0xFF9F1239),
        darkPrimary = Color(0xFFFB7185),
        darkContainer = Color(0xFF881337),
        darkOnContainer = Color(0xFFFFE4E6),
        heroStart = Color(0xFF2D0D1A),
        heroEnd = Color(0xFFBE123C)
    ),
    TEAL(
        key = "teal",
        label = "Teal",
        lightPrimary = Color(0xFF0F766E),
        lightContainer = Color(0xFFCCFBF1),
        lightOnContainer = Color(0xFF115E59),
        darkPrimary = Color(0xFF2DD4BF),
        darkContainer = Color(0xFF115E59),
        darkOnContainer = Color(0xFFCCFBF1),
        heroStart = Color(0xFF072226),
        heroEnd = Color(0xFF0F766E)
    );

    companion object {
        fun fromKey(raw: String?): AppAccentPalette =
            entries.firstOrNull { it.key == raw } ?: COBALT
    }
}

enum class ThemeMode(val key: String, val label: String) {
    LIGHT("light", "Day"),
    DARK("dark", "Night"),
    SYSTEM("system", "Auto");

    companion object {
        fun fromKey(raw: String?): ThemeMode =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}
