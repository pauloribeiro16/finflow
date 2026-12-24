package com.financas.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.financas.app.domain.model.AppDesign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignContrastTest {
    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }

    private fun problems(name: String, colors: FinflowColors, palette: BlockPaletteSet): List<String> {
        val surfaces = mapOf("background" to colors.background, "surface" to colors.surface, "low" to colors.surfaceContainerLow)
        val texts = mapOf(
            "primary" to colors.textPrimary,
            "secondary" to colors.textSecondary,
            "muted" to colors.textMuted,
            "coral" to colors.coral,
            "green" to colors.secondary
        )
        val textPairs = surfaces.flatMap { (s, surface) -> texts.map { (t, text) -> "$name $t on $s" to contrast(text, surface) } }
        val blockPairs = palette.all.mapIndexed { index, block -> "$name block $index" to contrast(block.content, block.container) }
        val strong = "$name strong" to contrast(colors.textInverse, colors.primary)
        return (textPairs + blockPairs + strong).filter { it.second < 4.5 }.map { "${it.first}: ${"%.2f".format(it.second)}" }
    }

    @Test
    fun everyDesign_isReadable_inLightAndDark() {
        val found = AppDesign.entries.flatMap { design ->
            listOf(false, true).flatMap { dark -> problems("$design dark=$dark", finflowColorsFor(design, dark), blockPaletteFor(design, dark)) }
        } + problems("LEVEL depth", LevelDepthColors, blockPaletteFor(AppDesign.LEVEL, true))
        assertTrue(found.joinToString("\n"), found.isEmpty())
    }

    @Test
    fun everyDesign_followsTheRequestedMode() {
        AppDesign.entries.forEach { design ->
            assertEquals(false, finflowColorsFor(design, false).isDark)
            assertEquals(true, finflowColorsFor(design, true).isDark)
        }
    }
}
