package com.financas.app.ui.motion

import androidx.compose.ui.geometry.Rect
import kotlin.math.pow

internal fun stage(progress: Float, from: Float, to: Float): Float = ((progress - from) / (to - from)).coerceIn(0f, 1f)

internal fun easeOut(value: Float): Float = 1f - (1f - value).pow(3)

internal fun easeIn(value: Float): Float = value.pow(3)

internal fun easeOutBack(value: Float): Float {
    val overshoot = 1.4f
    val shifted = value - 1f
    return 1f + (overshoot + 1f) * shifted.pow(3) + overshoot * shifted.pow(2)
}

internal fun stepped(value: Float, steps: Int): Float {
    val scaled = value * steps
    val done = scaled.toInt().coerceAtMost(steps)
    return ((done + easeOut(((scaled - done) * 1.6f).coerceIn(0f, 1f))) / steps).coerceIn(0f, 1f)
}

internal val OpeningTiles: List<Rect> = listOf(
    Rect(0f, 0.40f, 1f, 0.62f),
    Rect(0f, 0f, 0.60f, 0.28f),
    Rect(0.35f, 0.62f, 1f, 0.82f),
    Rect(0.60f, 0.18f, 1f, 0.40f),
    Rect(0f, 0.62f, 0.35f, 1f),
    Rect(0f, 0.28f, 0.60f, 0.40f),
    Rect(0.65f, 0.82f, 1f, 1f),
    Rect(0.60f, 0f, 1f, 0.18f),
    Rect(0.35f, 0.82f, 0.65f, 1f)
)
