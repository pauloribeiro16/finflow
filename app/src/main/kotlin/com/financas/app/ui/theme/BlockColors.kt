package com.financas.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.domain.model.AppDesign

data class BlockColor(val container: Color, val content: Color)

val BlockInk = Color(0xFF1B1A1F)

data class BlockPaletteSet(
    val tomato: BlockColor,
    val sun: BlockColor,
    val sky: BlockColor,
    val pink: BlockColor,
    val mint: BlockColor,
    val lilac: BlockColor,
    val stone: BlockColor,
    val ink: BlockColor,
    val plum: BlockColor,
    val heatLow: BlockColor,
    val heatMedium: BlockColor,
    val heatHigh: BlockColor,
    val heatMax: BlockColor
) {
    val all: List<BlockColor>
        get() = listOf(tomato, sun, sky, pink, mint, lilac, stone, ink, plum, heatLow, heatMedium, heatHigh, heatMax)
}

private fun on(ink: Long, container: Long) = BlockColor(Color(container), Color(ink))

private const val INK = 0xFF1B1A1FL
private const val NAVY = 0xFF131B2EL
private const val NIGHT = 0xFF0F1318L
private const val BLACK = 0xFF111111L
private const val DEEP = 0xFF0C3B43L
private const val WHITE = 0xFFFFFFFFL

private val BlocksLight = BlockPaletteSet(
    tomato = on(INK, 0xFFF2644B),
    sun = on(INK, 0xFFF7B32B),
    sky = on(INK, 0xFFA9CDF0),
    pink = on(INK, 0xFFF5B8CF),
    mint = on(INK, 0xFF8FD6B5),
    lilac = on(INK, 0xFFC9B6F2),
    stone = on(INK, 0xFFD3CFDA),
    ink = on(WHITE, INK),
    plum = on(WHITE, 0xFF4A1942),
    heatLow = on(INK, 0xFFFBD3CA),
    heatMedium = on(INK, 0xFFF79C8A),
    heatHigh = on(INK, 0xFFF2644B),
    heatMax = on(WHITE, 0xFF4A1942)
)

private val BlocksDark = BlocksLight.copy(plum = on(WHITE, 0xFF7D3B72), heatMax = on(WHITE, 0xFF7D3B72))

private val ClassicLight = BlockPaletteSet(
    tomato = on(WHITE, 0xFF4F46E5),
    sun = on(NAVY, 0xFFF9C75A),
    sky = on(NAVY, 0xFF7CC4EE),
    pink = on(NAVY, 0xFFF8A3A3),
    mint = on(NAVY, 0xFF6ED8A8),
    lilac = on(NAVY, 0xFFB9A5F7),
    stone = on(NAVY, 0xFFC7C4D8),
    ink = on(WHITE, NAVY),
    plum = on(WHITE, 0xFF0F766E),
    heatLow = on(NAVY, 0xFFE2DFFF),
    heatMedium = on(NAVY, 0xFFB4ADFA),
    heatHigh = on(WHITE, 0xFF4F46E5),
    heatMax = on(WHITE, 0xFF2A1DA8)
)

private val ClassicDark = BlockPaletteSet(
    tomato = on(WHITE, 0xFF4A6E95),
    sun = on(NIGHT, 0xFFD8B871),
    sky = on(NIGHT, 0xFF7FB7C9),
    pink = on(NIGHT, 0xFFE2988A),
    mint = on(NIGHT, 0xFF9DC59A),
    lilac = on(NIGHT, 0xFFC996A9),
    stone = on(NIGHT, 0xFFA3A9B0),
    ink = on(WHITE, NIGHT),
    plum = on(NIGHT, 0xFF86BFB3),
    heatLow = on(0xFFE8E3D9, 0xFF26384C),
    heatMedium = on(WHITE, 0xFF36526F),
    heatHigh = on(WHITE, 0xFF4A6E95),
    heatMax = on(NIGHT, 0xFF8FB0D3)
)

private val StatementLight = BlockPaletteSet(
    tomato = on(WHITE, 0xFFC93400),
    sun = on(BLACK, 0xFFFFC9B5),
    sky = on(BLACK, 0xFFD4D4D4),
    pink = on(BLACK, 0xFFFFE1D6),
    mint = on(BLACK, 0xFFA9D3BA),
    lilac = on(BLACK, 0xFFBDBDBD),
    stone = on(BLACK, 0xFFE6E6E6),
    ink = on(WHITE, BLACK),
    plum = on(WHITE, BLACK),
    heatLow = on(BLACK, 0xFFFFE1D6),
    heatMedium = on(BLACK, 0xFFFFB599),
    heatHigh = on(WHITE, 0xFFC93400),
    heatMax = on(WHITE, BLACK)
)

private val StatementDark = BlockPaletteSet(
    tomato = on(BLACK, 0xFFFF7A4D),
    sun = on(BLACK, 0xFFFFBFA6),
    sky = on(BLACK, 0xFFA6A6A6),
    pink = on(BLACK, 0xFFE8A58E),
    mint = on(BLACK, 0xFF9CCBAF),
    lilac = on(BLACK, 0xFFC4C4C4),
    stone = on(BLACK, 0xFF8C8C8C),
    ink = on(WHITE, BLACK),
    plum = on(BLACK, 0xFFF5F5F5),
    heatLow = on(WHITE, 0xFF4A2416),
    heatMedium = on(WHITE, 0xFF8A3A1C),
    heatHigh = on(BLACK, 0xFFFF7A4D),
    heatMax = on(BLACK, 0xFFF5F5F5)
)

private val LevelLight = BlockPaletteSet(
    tomato = on(DEEP, 0xFFFFB38A),
    sun = on(DEEP, 0xFFF6D58A),
    sky = on(DEEP, 0xFF9CCDE6),
    pink = on(DEEP, 0xFFF5C3BA),
    mint = on(DEEP, 0xFF74C7B2),
    lilac = on(DEEP, 0xFFC3CDEB),
    stone = on(DEEP, 0xFF93BFC0),
    ink = on(WHITE, DEEP),
    plum = on(WHITE, DEEP),
    heatLow = on(DEEP, 0xFFE3F4F2),
    heatMedium = on(DEEP, 0xFF7DB9BB),
    heatHigh = on(WHITE, 0xFF1F6B76),
    heatMax = on(WHITE, DEEP)
)

private val LevelDark = LevelLight.copy(
    plum = on(WHITE, 0xFF1F6B76),
    heatLow = on(WHITE, 0xFF1A4F59),
    heatMedium = on(WHITE, 0xFF1F6B76),
    heatHigh = on(DEEP, 0xFF7DB9BB),
    heatMax = on(DEEP, 0xFFFFB38A)
)

fun blockPaletteFor(design: AppDesign, isDark: Boolean): BlockPaletteSet = when (design) {
    AppDesign.BLOCKS -> if (isDark) BlocksDark else BlocksLight
    AppDesign.CLASSIC -> if (isDark) ClassicDark else ClassicLight
    AppDesign.STATEMENT -> if (isDark) StatementDark else StatementLight
    AppDesign.LEVEL -> if (isDark) LevelDark else LevelLight
}

val LocalBlockPalette = staticCompositionLocalOf { BlocksDark }

object BlockPalette {
    private val set: BlockPaletteSet @Composable get() = LocalBlockPalette.current

    val Tomato: BlockColor @Composable get() = set.tomato
    val Sun: BlockColor @Composable get() = set.sun
    val Sky: BlockColor @Composable get() = set.sky
    val Pink: BlockColor @Composable get() = set.pink
    val Mint: BlockColor @Composable get() = set.mint
    val Lilac: BlockColor @Composable get() = set.lilac
    val Stone: BlockColor @Composable get() = set.stone
    val Ink: BlockColor @Composable get() = set.ink
    val Plum: BlockColor @Composable get() = set.plum
    val Neutral: BlockColor
        @Composable get() = BlockColor(FinflowTheme.colors.surfaceContainerLow, FinflowTheme.colors.textPrimary)
    val Strong: BlockColor
        @Composable get() = BlockColor(FinflowTheme.colors.primary, FinflowTheme.colors.textInverse)

    @Composable
    fun heat(level: Int): BlockColor = when (level) {
        0 -> Neutral
        1 -> set.heatLow
        2 -> set.heatMedium
        3 -> set.heatHigh
        else -> set.heatMax
    }

    @Composable
    fun byIndex(index: Int): BlockColor = when (Math.floorMod(index, 8)) {
        0 -> Sky
        1 -> Lilac
        2 -> Sun
        3 -> Mint
        4 -> Pink
        5 -> Tomato
        6 -> Stone
        else -> Plum
    }

    @Composable
    fun forCategory(rootCategoryId: String?): BlockColor = when (rootCategoryId) {
        null -> Neutral
        "exp_housing" -> Plum
        "exp_food" -> Tomato
        "exp_transport" -> Sky
        "exp_health" -> Mint
        "exp_leisure" -> Pink
        "exp_shopping" -> Sun
        "exp_travel" -> Lilac
        "exp_financial" -> Stone
        "inc_fixed", "inc_extra" -> Mint
        else -> byIndex(rootCategoryId.hashCode())
    }

    @Composable
    fun forCategory(category: CategoryEntity?): BlockColor = forCategory(category?.let { it.parentId ?: it.id })
}
