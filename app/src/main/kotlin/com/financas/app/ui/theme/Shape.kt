package com.financas.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.financas.app.domain.model.AppDesign

data class DesignShapes(
    val card: RoundedCornerShape,
    val control: RoundedCornerShape,
    val chip: RoundedCornerShape,
    val button: RoundedCornerShape,
    val nav: RoundedCornerShape,
    val header: RoundedCornerShape,
    val sheet: RoundedCornerShape,
    val dialog: RoundedCornerShape,
    val cell: RoundedCornerShape,
    val small: RoundedCornerShape,
    val avatarPercent: Int
)

private fun shapes(card: Dp, control: Dp, chip: Dp, button: Dp, nav: Dp, sheet: Dp, dialog: Dp, cell: Dp, small: Dp, avatarPercent: Int) = DesignShapes(
    card = RoundedCornerShape(card),
    control = RoundedCornerShape(control),
    chip = RoundedCornerShape(chip),
    button = RoundedCornerShape(button),
    nav = RoundedCornerShape(nav),
    header = RoundedCornerShape(bottomStart = sheet, bottomEnd = sheet),
    sheet = RoundedCornerShape(topStart = sheet, topEnd = sheet),
    dialog = RoundedCornerShape(dialog),
    cell = RoundedCornerShape(cell),
    small = RoundedCornerShape(small),
    avatarPercent = avatarPercent
)

private val BlocksShapes = shapes(18.dp, 14.dp, 12.dp, 16.dp, 20.dp, 28.dp, 24.dp, 10.dp, 4.dp, 30)
private val ClassicShapes = shapes(12.dp, 8.dp, 8.dp, 8.dp, 8.dp, 12.dp, 12.dp, 8.dp, 4.dp, 50)
private val StatementShapes = shapes(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 50)
private val LevelShapes = shapes(24.dp, 20.dp, 22.dp, 28.dp, 0.dp, 32.dp, 28.dp, 22.dp, 6.dp, 50)

fun designShapesFor(design: AppDesign): DesignShapes = when (design) {
    AppDesign.BLOCKS -> BlocksShapes
    AppDesign.CLASSIC -> ClassicShapes
    AppDesign.STATEMENT -> StatementShapes
    AppDesign.LEVEL -> LevelShapes
}

val LocalDesignShapes = staticCompositionLocalOf { BlocksShapes }

object FinflowShapes {
    private val set: DesignShapes @Composable get() = LocalDesignShapes.current

    val Card: RoundedCornerShape @Composable get() = set.card
    val Control: RoundedCornerShape @Composable get() = set.control
    val Chip: RoundedCornerShape @Composable get() = set.chip
    val Button: RoundedCornerShape @Composable get() = set.button
    val Nav: RoundedCornerShape @Composable get() = set.nav
    val Header: RoundedCornerShape @Composable get() = set.header
    val Sheet: RoundedCornerShape @Composable get() = set.sheet
    val Dialog: RoundedCornerShape @Composable get() = set.dialog
    val Cell: RoundedCornerShape @Composable get() = set.cell
    val Small: RoundedCornerShape @Composable get() = set.small
    val Avatar: RoundedCornerShape @Composable get() = RoundedCornerShape(percent = set.avatarPercent)
}

fun materialShapesFor(design: AppDesign): Shapes = designShapesFor(design).let {
    Shapes(extraSmall = it.small, small = it.control, medium = it.card, large = it.card, extraLarge = it.dialog)
}
