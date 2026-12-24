package com.financas.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.financas.app.domain.model.AppDesign
import com.financas.app.ui.theme.LevelDepthColors
import com.financas.app.ui.theme.LocalBlockPalette
import com.financas.app.ui.theme.LocalFinflowColors
import com.financas.app.ui.theme.blockPaletteFor

@Composable
fun LevelWave(above: Color, below: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(24.dp).background(above)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h * 0.55f)
            cubicTo(w * 0.17f, -h * 0.18f, w * 0.33f, -h * 0.09f, w * 0.5f, h * 0.5f)
            cubicTo(w * 0.67f, h * 1.05f, w * 0.83f, h * 1.05f, w, h * 0.45f)
            lineTo(w, h + 1f)
            lineTo(0f, h + 1f)
            close()
        }
        drawPath(path, below)
    }
}

@Composable
fun LevelDepth(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalFinflowColors provides LevelDepthColors,
        LocalBlockPalette provides blockPaletteFor(AppDesign.LEVEL, true),
        content = content
    )
}
