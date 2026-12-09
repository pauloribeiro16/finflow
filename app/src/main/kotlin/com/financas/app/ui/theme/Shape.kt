package com.financas.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object FinflowShapes {
    val Card = RoundedCornerShape(12.dp)
    val Control = RoundedCornerShape(8.dp)
    val Sheet = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
}

val FinflowMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = FinflowShapes.Control,
    medium = FinflowShapes.Card,
    large = FinflowShapes.Card,
    extraLarge = FinflowShapes.Card
)
