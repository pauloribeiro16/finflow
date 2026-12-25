package com.financas.app.ui.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.financas.app.domain.model.AppDesign
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.theme.LocalAppDesign
import kotlin.math.absoluteValue

private const val PASSAGE_MS = 280
private val AvatarCorner = TransformOrigin(1f, 0f)

internal fun overlayEnter(design: AppDesign): EnterTransition = when (design) {
    AppDesign.BLOCKS -> scaleIn(tween(PASSAGE_MS, easing = FastOutSlowInEasing), 0.7f, AvatarCorner) + fadeIn(tween(140))
    AppDesign.CLASSIC -> slideInHorizontally(tween(PASSAGE_MS)) { it / 4 } + fadeIn(tween(PASSAGE_MS))
    AppDesign.STATEMENT -> slideInVertically(tween(320)) { -it }
    AppDesign.LEVEL -> slideInVertically(tween(320)) { it }
}

internal fun overlayExit(design: AppDesign): ExitTransition = when (design) {
    AppDesign.BLOCKS -> scaleOut(tween(200), 0.7f, AvatarCorner) + fadeOut(tween(180))
    AppDesign.CLASSIC -> slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(200))
    AppDesign.STATEMENT -> slideOutVertically(tween(260)) { -it }
    AppDesign.LEVEL -> slideOutVertically(tween(260)) { it }
}

internal fun pagePassage(design: AppDesign, forward: Boolean): ContentTransform {
    val side = if (forward) 1 else -1
    val passage = when (design) {
        AppDesign.BLOCKS -> (scaleIn(tween(PASSAGE_MS), 0.88f) + fadeIn(tween(200))) togetherWith (scaleOut(tween(160), 0.94f) + fadeOut(tween(120)))
        AppDesign.CLASSIC -> (slideInHorizontally(tween(PASSAGE_MS)) { side * it / 5 } + fadeIn(tween(PASSAGE_MS))) togetherWith
            (slideOutHorizontally(tween(PASSAGE_MS)) { -side * it / 5 } + fadeOut(tween(160)))
        AppDesign.STATEMENT -> slideInHorizontally(tween(PASSAGE_MS)) { side * it } togetherWith slideOutHorizontally(tween(PASSAGE_MS)) { -side * it }
        AppDesign.LEVEL -> (slideInVertically(tween(320)) { side * it / 6 } + fadeIn(tween(PASSAGE_MS))) togetherWith
            (slideOutVertically(tween(PASSAGE_MS)) { side * it / 12 } + fadeOut(tween(160)))
    }
    return ContentTransform(passage.targetContentEnter, passage.initialContentExit, sizeTransform = SizeTransform(clip = false))
}

@Composable
internal fun Modifier.tabPassage(distance: () -> Float): Modifier {
    val line = FinflowTheme.colors.outline
    return when (LocalAppDesign.current) {
        AppDesign.BLOCKS -> graphicsLayer {
            val away = distance().absoluteValue.coerceAtMost(1f)
            scaleX = 1f - 0.12f * away
            scaleY = scaleX
            shape = RoundedCornerShape(28.dp)
            clip = away > 0.001f
        }
        AppDesign.CLASSIC -> graphicsLayer {
            val offset = distance().coerceIn(-1f, 1f)
            translationX = -offset * size.width * 0.35f
            alpha = 1f - offset.absoluteValue
        }
        AppDesign.STATEMENT -> drawWithContent {
            drawContent()
            if (distance().absoluteValue > 0.001f) {
                drawLine(line, Offset.Zero, Offset(0f, size.height), 3.dp.toPx())
            }
        }
        AppDesign.LEVEL -> graphicsLayer {
            val away = distance().absoluteValue.coerceAtMost(1f)
            translationY = away * size.height * 0.10f
            alpha = 1f - 0.7f * away
        }
    }
}

private class LastMonth(var value: Int = 0)

@Composable
internal fun Modifier.monthPassage(yearMonth: Int): Modifier {
    val last = remember { LastMonth() }
    val passage = remember(yearMonth) {
        val from = if (last.value == 0 || yearMonth == 0) 0f else yearMonth.compareTo(last.value).toFloat()
        last.value = yearMonth
        Animatable(from)
    }
    LaunchedEffect(passage) { passage.animateTo(0f, tween(PASSAGE_MS, easing = FastOutSlowInEasing)) }

    val design = LocalAppDesign.current
    return graphicsLayer {
        val offset = passage.value
        val away = offset.absoluteValue
        when (design) {
            AppDesign.BLOCKS -> {
                scaleX = 1f - 0.08f * away
                scaleY = scaleX
                alpha = 1f - 0.6f * away
            }
            AppDesign.CLASSIC -> {
                translationX = offset * size.width * 0.12f
                alpha = 1f - 0.6f * away
            }
            AppDesign.STATEMENT -> translationX = offset * size.width * 0.5f
            AppDesign.LEVEL -> {
                translationY = away * size.height * 0.06f
                alpha = 1f - 0.6f * away
            }
        }
    }
}
