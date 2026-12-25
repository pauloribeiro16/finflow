package com.financas.app.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.domain.model.AppDesign
import com.financas.app.ui.components.DesignLogo
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.theme.LocalAppDesign
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

private const val ENTER_MS = 900
private const val HOLD_MS = 140
private const val EXIT_MS = 420

@Composable
fun FinflowStartupSplash(onAnimationComplete: () -> Unit, modifier: Modifier = Modifier) {
    val enter = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    val onComplete by rememberUpdatedState(onAnimationComplete)

    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(ENTER_MS, easing = LinearEasing))
        exit.animateTo(1f, tween(EXIT_MS, delayMillis = HOLD_MS, easing = LinearEasing))
        onComplete()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = { onComplete() })
    ) {
        when (LocalAppDesign.current) {
            AppDesign.BLOCKS -> BlocksOpening({ enter.value }, { exit.value })
            AppDesign.CLASSIC -> ClassicOpening({ enter.value }, { exit.value })
            AppDesign.STATEMENT -> StatementOpening({ enter.value }, { exit.value })
            AppDesign.LEVEL -> LevelOpening({ enter.value }, { exit.value })
        }
    }
}

@Composable
private fun BlocksOpening(enter: () -> Float, exit: () -> Float) {
    val colors = FinflowTheme.colors
    val tiles = listOf(
        colors.textPrimary, BlockPalette.Tomato.container, BlockPalette.Pink.container, BlockPalette.Sun.container, BlockPalette.Mint.container,
        BlockPalette.Lilac.container, BlockPalette.Plum.container, BlockPalette.Sky.container, BlockPalette.Stone.container
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val leaving = exit()
            drawRect(colors.background, alpha = 1f - stage(leaving, 0f, 0.25f))
            val gap = 4.dp.toPx()
            OpeningTiles.forEachIndexed { index, tile ->
                val shown = easeOutBack(stage(enter(), index * 0.075f, index * 0.075f + 0.4f))
                val gone = easeIn(stage(leaving, 0f, 1f))
                val center = Offset(tile.center.x * size.width, tile.center.y * size.height)
                val size = shown * if (index == 0) 1f - gone else 1f - 0.5f * gone
                if (size <= 0f) return@forEachIndexed
                translate((center.x - this.size.width / 2) * 2.6f * gone, (center.y - this.size.height / 2) * 2.6f * gone) {
                    scale(size, size, center) {
                        drawRoundRect(
                            color = tiles[index],
                            topLeft = Offset(tile.left * this.size.width + gap, tile.top * this.size.height + gap),
                            size = Size(tile.width * this.size.width - 2 * gap, tile.height * this.size.height - 2 * gap),
                            cornerRadius = CornerRadius(24.dp.toPx())
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = maxHeight * 0.01f)
                .graphicsLayer {
                    val shown = easeOutBack(stage(enter(), 0.25f, 0.6f)) * (1f - stage(exit(), 0f, 0.5f))
                    alpha = shown.coerceIn(0f, 1f)
                    scaleX = shown
                    scaleY = shown
                },
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DesignLogo(AppDesign.BLOCKS, 72.dp)
            Text("Finflow", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = colors.background)
        }
    }
}

@Composable
private fun ClassicOpening(enter: () -> Float, exit: () -> Float) {
    val isDark = FinflowTheme.colors.isDark
    val background = if (isDark) listOf(Color(0xFF26384C), Color(0xFF0F1318)) else listOf(Color(0xFF4F46E5), Color(0xFF3525CD))
    val hole = remember { Path() }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val leaving = exit()
            hole.reset()
            if (leaving > 0f) hole.addOval(Rect(center, hypot(size.width, size.height) / 2 * easeIn(leaving) + 1f))
            clipPath(hole, ClipOp.Difference) {
                drawRect(Brush.verticalGradient(background))
                drawWallet(enter(), background.last())
            }
        }
        Text(
            "Finflow",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 92.dp)
                .graphicsLayer {
                    val shown = easeOut(stage(enter(), 0.6f, 0.95f))
                    alpha = shown * (1f - stage(exit(), 0f, 0.35f))
                    translationY = (1f - shown) * 18.dp.toPx()
                }
        )
    }
}

private fun DrawScope.drawWallet(progress: Float, dotColor: Color) {
    val unit = 3.4.dp.toPx()
    val wallet = easeOut(stage(progress, 0f, 0.35f))
    fun card(color: Color, x: Float, y: Float, width: Float, height: Float, radius: Float, alpha: Float = 1f) = drawRoundRect(
        color = color,
        topLeft = Offset(center.x + (x - 54f) * unit, center.y - 30.dp.toPx() + (y - 53f) * unit),
        size = Size(width * unit, height * unit),
        cornerRadius = CornerRadius(radius * unit),
        alpha = alpha
    )
    val lift = (1f - wallet) * 24f
    if (wallet >= 1f) {
        card(Color(0xFF6CF8BB), 36f, 30.24f + 14f * (1f - easeOutBack(stage(progress, 0.35f, 0.68f))), 24.48f, 15.84f, 2.16f)
        card(Color(0xFFB4ADFA), 51.84f, 35.28f + 9f * (1f - easeOutBack(stage(progress, 0.45f, 0.78f))), 20.16f, 14.4f, 2.16f)
    }
    card(Color.White, 29.52f, 41.76f + lift, 48.96f, 33.84f, 5.04f, wallet)
    val clasp = easeOut(stage(progress, 0.6f, 0.88f))
    val slide = (1f - clasp) * 16f
    card(Color(0xFFB4ADFA), 59.76f + slide, 52.56f, 23.04f, 12.96f, 5.04f, clasp)
    card(dotColor, 64.08f + slide, 56.16f, 5.76f, 5.76f, 2.88f, clasp)
}

@Composable
private fun StatementOpening(enter: () -> Float, exit: () -> Float) {
    val colors = FinflowTheme.colors
    val desk = BlockPalette.Tomato.container
    val title = rememberTextMeasurer().measure(
        "FINFLOW",
        LocalTextStyle.current.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp, color = colors.textPrimary)
    )
    val upper = remember { Path() }
    val lower = remember { Path() }
    Canvas(Modifier.fillMaxSize()) {
        val fed = stepped(stage(enter(), 0f, 0.9f), 6)
        val scene: DrawScope.() -> Unit = {
            drawRect(desk)
            val paper = Size(280.dp.toPx(), 380.dp.toPx())
            val left = (size.width - paper.width) / 2
            val restingTop = (size.height - paper.height) / 2
            translate(left, restingTop - (1f - fed) * (restingTop + paper.height)) {
                drawRect(colors.surface, topLeft = Offset(0f, -restingTop), size = Size(paper.width, paper.height + restingTop))
                val margin = 24.dp.toPx()
                val inner = paper.width - 2 * margin
                drawText(title, topLeft = Offset((paper.width - title.size.width) / 2, 40.dp.toPx()))
                drawRect(colors.textPrimary, Offset(margin, 108.dp.toPx()), Size(inner, 3.dp.toPx()))
                listOf(0.52f to 0.2f, 0.38f to 0.26f, 0.6f to 0.16f, 0.44f to 0.22f).forEachIndexed { row, (label, amount) ->
                    val y = (132 + row * 26).dp.toPx()
                    drawRect(colors.outline, Offset(margin, y), Size(inner * label, 8.dp.toPx()), alpha = 0.35f)
                    drawRect(colors.outline, Offset(margin + inner * (1f - amount), y), Size(inner * amount, 8.dp.toPx()), alpha = 0.75f)
                }
                drawRect(colors.textPrimary, Offset(margin, 246.dp.toPx()), Size(inner, 3.dp.toPx()))
                drawRect(desk, Offset(margin, 264.dp.toPx()), Size(inner, 26.dp.toPx()))
                val bars = 34
                repeat(bars) { bar ->
                    val width = inner / bars
                    drawRect(colors.textPrimary, Offset(margin + bar * width, 312.dp.toPx()), Size(width * if (bar % 3 == 0) 0.75f else 0.35f, 40.dp.toPx()))
                }
            }
        }
        val torn = exit()
        if (torn <= 0f) {
            scene()
            return@Canvas
        }
        val teeth = 18
        val middle = size.height / 2
        val tooth = 9.dp.toPx()
        fun half(path: Path, edge: Float) {
            path.reset()
            path.moveTo(0f, edge)
            path.lineTo(0f, middle)
            repeat(teeth) { index -> path.lineTo(size.width * (index + 1) / teeth, middle + if (index % 2 == 0) tooth else -tooth) }
            path.lineTo(size.width, edge)
            path.close()
        }
        half(upper, 0f)
        half(lower, size.height)
        val apart = easeIn(torn) * (middle + tooth * 2)
        translate(top = -apart) { clipPath(upper) { scene() } }
        translate(top = apart) { clipPath(lower) { scene() } }
    }
}

@Composable
private fun LevelOpening(enter: () -> Float, exit: () -> Float) {
    val colors = FinflowTheme.colors
    val front = if (colors.isDark) Color(0xFF1F6B76) else Color(0xFF0C3B43)
    val back = Color(0xFF2F7F8A)
    val water = remember { Path() }

    fun surface(height: Float, wave: Float): Float {
        val full = height + 2 * wave
        val risen = easeOut(stage(enter(), 0f, 0.85f))
        return height + wave - full * risen + full * easeIn(exit())
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = constraints.maxHeight.toFloat()
        Canvas(Modifier.fillMaxSize()) {
            val wave = 16.dp.toPx()
            val top = surface(size.height, wave)
            val phase = (enter() + exit() * 0.5f) * 2f * PI.toFloat()
            if (exit() <= 0f) drawRect(colors.background)
            fun fill(color: Color, lift: Float, shift: Float, alpha: Float) {
                water.reset()
                water.moveTo(0f, size.height)
                val steps = 36
                for (step in 0..steps) {
                    val x = size.width * step / steps
                    water.lineTo(x, top - lift + wave * sin(phase + shift + 2f * PI.toFloat() * step / steps))
                }
                water.lineTo(size.width, size.height)
                water.close()
                drawPath(water, color, alpha)
            }
            fill(back, 22.dp.toPx(), 1.8f, 0.6f)
            fill(front, 0f, 0f, 1f)
        }
        val afloat = Modifier.graphicsLayer {
            val wave = 16.dp.toPx()
            translationY = max(0f, surface(height, wave) - height / 2)
        }
        DesignLogo(
            AppDesign.LEVEL,
            112.dp,
            Modifier.align(Alignment.Center).then(afloat).graphicsLayer {
                rotationZ = 9f * sin(enter() * 3f * PI.toFloat()) * (1f - enter())
                alpha = 1f - stage(exit(), 0.3f, 0.7f)
            }
        )
        Text(
            "Finflow",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.align(Alignment.Center).padding(top = 200.dp).graphicsLayer {
                alpha = stage(enter(), 0.72f, 0.95f) * (1f - stage(exit(), 0f, 0.3f))
            }
        )
    }
}
