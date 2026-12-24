package com.financas.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import com.financas.app.domain.model.AppDesign
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalAppDesign = staticCompositionLocalOf { AppDesign.DEFAULT }

private fun createDarkColorScheme(colors: FinflowColors) = darkColorScheme(
    primary = colors.primary,
    onPrimary = colors.textInverse,
    primaryContainer = colors.primaryContainer,
    onPrimaryContainer = colors.textInverse,
    secondary = colors.secondary,
    onSecondary = colors.textInverse,
    secondaryContainer = colors.secondaryLight,
    onSecondaryContainer = colors.secondary,
    error = colors.coral,
    onError = colors.textInverse,
    errorContainer = colors.coralLight,
    onErrorContainer = colors.coral,
    background = colors.background,
    onBackground = colors.textPrimary,
    surface = colors.surface,
    onSurface = colors.textPrimary,
    surfaceVariant = colors.surfaceContainerLow,
    onSurfaceVariant = colors.textSecondary,
    outline = colors.border
)

private fun createLightColorScheme(colors: FinflowColors) = lightColorScheme(
    primary = colors.primary,
    onPrimary = colors.textInverse,
    primaryContainer = colors.primaryLight,
    onPrimaryContainer = colors.primary,
    secondary = colors.secondary,
    onSecondary = colors.textInverse,
    secondaryContainer = colors.secondaryLight,
    onSecondaryContainer = colors.secondary,
    error = colors.coral,
    onError = colors.textInverse,
    errorContainer = colors.coralLight,
    onErrorContainer = colors.coral,
    background = colors.background,
    onBackground = colors.textPrimary,
    surface = colors.surface,
    onSurface = colors.textPrimary,
    surfaceVariant = colors.surfaceContainerLow,
    onSurfaceVariant = colors.textSecondary,
    outline = colors.border
)

@Composable
fun FinancasTheme(
    darkTheme: Boolean = true,
    design: AppDesign = AppDesign.DEFAULT,
    content: @Composable () -> Unit
) {
    val colors = finflowColorsFor(design, darkTheme)
    val colorScheme = if (darkTheme) createDarkColorScheme(colors) else createLightColorScheme(colors)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colors.background.toArgb()
                window.navigationBarColor = (if (design == AppDesign.LEVEL) LevelNavColor else colors.background).toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme && design != AppDesign.LEVEL
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalAppDesign provides design,
        LocalFinflowColors provides colors,
        LocalBlockPalette provides blockPaletteFor(design, darkTheme),
        LocalDesignShapes provides designShapesFor(design)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyFor(design),
            shapes = materialShapesFor(design),
            content = content
        )
    }
}
