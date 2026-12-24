package com.financas.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ==========================================
// Finflow Design System: Colors Specification
// ==========================================
data class FinflowColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val border: Color,
    val borderSubtle: Color,
    val outline: Color,
    val primary: Color,
    val primaryContainer: Color,
    val primaryLight: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val secondaryLight: Color,
    val coral: Color,
    val coralLight: Color,
    val amber: Color,
    val amberLight: Color,
    val purple: Color,
    val purpleLight: Color,
    val sky: Color,
    val skyLight: Color,
    val teal: Color,
    val tealLight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textInverse: Color
)

// Modo Diurno (Light Mode)
val LightFinflowColors = FinflowColors(
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDEBF0),
    surfaceContainer = Color(0xFFE0DDE5),
    surfaceContainerHigh = Color(0xFFE0DDE5),
    surfaceContainerHighest = Color(0xFFE0DDE5),
    border = Color(0xFFE0DDE5),
    borderSubtle = Color(0xFFEDEBF0),
    outline = Color(0xFFB8B3C0),
    primary = Color(0xFF1B1A1F),
    primaryContainer = Color(0xFF1B1A1F),
    primaryLight = Color(0xFFEDEBF0),
    secondary = Color(0xFF17694A),
    secondaryContainer = Color(0xFF8FD6B5),
    secondaryLight = Color(0xFFD8F1E5),
    coral = Color(0xFFB93A22),
    coralLight = Color(0xFFFBD3CA),
    amber = Color(0xFF805300),
    amberLight = Color(0xFFFCE4B4),
    purple = Color(0xFF4A1942),
    purpleLight = Color(0xFFE9DFF9),
    sky = Color(0xFF2A5C8A),
    skyLight = Color(0xFFD9E9FA),
    teal = Color(0xFF17694A),
    tealLight = Color(0xFFD8F1E5),
    textPrimary = Color(0xFF1B1A1F),
    textSecondary = Color(0xFF5B5862),
    textMuted = Color(0xFF6B6773),
    textInverse = Color(0xFFFFFFFF)
)

// Modo Noturno (Dark Mode)
val DarkFinflowColors = FinflowColors(
    isDark = true,
    background = Color(0xFF141317),
    surface = Color(0xFF1D1B22),
    surfaceContainerLow = Color(0xFF29272F),
    surfaceContainer = Color(0xFF3A3742),
    surfaceContainerHigh = Color(0xFF3A3742),
    surfaceContainerHighest = Color(0xFF3A3742),
    border = Color(0xFF35323C),
    borderSubtle = Color(0xFF29272F),
    outline = Color(0xFF5A5663),
    primary = Color(0xFFF4F2F7),
    primaryContainer = Color(0xFFF4F2F7),
    primaryLight = Color(0xFF29272F),
    secondary = Color(0xFF8FD6B5),
    secondaryContainer = Color(0xFF8FD6B5),
    secondaryLight = Color(0xFF20382E),
    coral = Color(0xFFFF9580),
    coralLight = Color(0xFF45231D),
    amber = Color(0xFFF7B32B),
    amberLight = Color(0xFF40321A),
    purple = Color(0xFFC9B6F2),
    purpleLight = Color(0xFF34293F),
    sky = Color(0xFFA9CDF0),
    skyLight = Color(0xFF22303F),
    teal = Color(0xFF8FD6B5),
    tealLight = Color(0xFF20382E),
    textPrimary = Color(0xFFF4F2F7),
    textSecondary = Color(0xFFB4B0BD),
    textMuted = Color(0xFFA09BAA),
    textInverse = Color(0xFF1B1A1F)
)

val LocalFinflowColors = staticCompositionLocalOf { DarkFinflowColors }

object FinflowTheme {
    val colors: FinflowColors
        @Composable
        get() = LocalFinflowColors.current
}

// Dynamic properties with @Composable getter for seamless theme reactivity
val FinflowBackground: Color @Composable get() = FinflowTheme.colors.background
val FinflowSurface: Color @Composable get() = FinflowTheme.colors.surface
val FinflowSurfaceContainerLow: Color @Composable get() = FinflowTheme.colors.surfaceContainerLow
val FinflowSurfaceContainer: Color @Composable get() = FinflowTheme.colors.surfaceContainer
val FinflowSurfaceContainerHigh: Color @Composable get() = FinflowTheme.colors.surfaceContainerHigh
val FinflowSurfaceContainerHighest: Color @Composable get() = FinflowTheme.colors.surfaceContainerHighest
val FinflowBorder: Color @Composable get() = FinflowTheme.colors.border
val FinflowBorderSubtle: Color @Composable get() = FinflowTheme.colors.borderSubtle
val FinflowOutline: Color @Composable get() = FinflowTheme.colors.outline

val FinflowPrimary: Color @Composable get() = FinflowTheme.colors.primary
val FinflowPrimaryContainer: Color @Composable get() = FinflowTheme.colors.primaryContainer
val FinflowPrimaryLight: Color @Composable get() = FinflowTheme.colors.primaryLight
val FinflowPrimaryFixed: Color @Composable get() = FinflowTheme.colors.primaryLight
val FinflowSecondary: Color @Composable get() = FinflowTheme.colors.secondary
val FinflowSecondaryContainer: Color @Composable get() = FinflowTheme.colors.secondaryContainer
val FinflowSecondaryLight: Color @Composable get() = FinflowTheme.colors.secondaryLight

val FinflowCoral: Color @Composable get() = FinflowTheme.colors.coral
val FinflowCoralLight: Color @Composable get() = FinflowTheme.colors.coralLight
val FinflowAmber: Color @Composable get() = FinflowTheme.colors.amber
val FinflowAmberLight: Color @Composable get() = FinflowTheme.colors.amberLight
val FinflowPurple: Color @Composable get() = FinflowTheme.colors.purple
val FinflowPurpleLight: Color @Composable get() = FinflowTheme.colors.purpleLight
val FinflowSky: Color @Composable get() = FinflowTheme.colors.sky
val FinflowSkyLight: Color @Composable get() = FinflowTheme.colors.skyLight
val FinflowTeal: Color @Composable get() = FinflowTheme.colors.teal
val FinflowTealLight: Color @Composable get() = FinflowTheme.colors.tealLight

val FinflowTextPrimary: Color @Composable get() = FinflowTheme.colors.textPrimary
val FinflowTextSecondary: Color @Composable get() = FinflowTheme.colors.textSecondary
val FinflowTextMuted: Color @Composable get() = FinflowTheme.colors.textMuted
val FinflowTextInverse: Color @Composable get() = FinflowTheme.colors.textInverse

// Legacy compatibility aliases
val DarkBackground: Color @Composable get() = FinflowTheme.colors.background
val DarkSurface: Color @Composable get() = FinflowTheme.colors.surface
val DarkSurfaceVariant: Color @Composable get() = FinflowTheme.colors.surfaceContainerLow
val DarkSurfaceHighlight: Color @Composable get() = FinflowTheme.colors.surfaceContainer
val DarkBorder: Color @Composable get() = FinflowTheme.colors.border

val AccentBlue: Color @Composable get() = FinflowTheme.colors.primaryContainer
val AccentBlueContainer: Color @Composable get() = FinflowTheme.colors.primaryLight
val AccentEmerald: Color @Composable get() = FinflowTheme.colors.secondary
val AccentEmeraldContainer: Color @Composable get() = FinflowTheme.colors.secondaryLight
val AccentCoral: Color @Composable get() = FinflowTheme.colors.coral
val AccentCoralContainer: Color @Composable get() = FinflowTheme.colors.coralLight
val AccentAmber: Color @Composable get() = FinflowTheme.colors.amber
val AccentAmberContainer: Color @Composable get() = FinflowTheme.colors.amberLight
val AccentPurple: Color @Composable get() = FinflowTheme.colors.purple

val TextPrimary: Color @Composable get() = FinflowTheme.colors.textPrimary
val TextSecondary: Color @Composable get() = FinflowTheme.colors.textSecondary
val TextMuted: Color @Composable get() = FinflowTheme.colors.textMuted
