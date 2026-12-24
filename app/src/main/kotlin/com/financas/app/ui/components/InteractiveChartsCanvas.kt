package com.financas.app.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.ChartScale
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.AccentAmber
import com.financas.app.ui.theme.DarkBorder
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private fun DrawScope.drawYAxisLabels(
    ticks: List<Double>,
    scaleMax: Double,
    topPadding: Float,
    chartHeight: Float,
    labelRightX: Float,
    labelColor: Color,
    format: (Double) -> String
) {
    if (ticks.isEmpty()) return
    val paint = Paint().apply {
        color = labelColor.toArgb()
        textSize = 12.sp.toPx()
        isAntiAlias = true
        textAlign = Paint.Align.RIGHT
    }
    val baselineOffset = paint.textSize / 3f
    ticks.forEach { tick ->
        val ratio = (tick / scaleMax).coerceIn(0.0, 1.0)
        val y = topPadding + chartHeight * (1f - ratio.toFloat())
        drawContext.canvas.nativeCanvas.drawText(
            format(tick),
            labelRightX,
            y + baselineOffset,
            paint
        )
    }
}

data class LinePoint(
    val label: String,
    val value: Double,
    val formattedValue: String
)

@Composable
fun InteractiveLineChart(
    points: List<LinePoint>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    averageValue: Double?,
    averageLabel: String?,
    referenceValue: Double? = null,
    referenceLabel: String? = null,
    tickFormatter: ((Double) -> String)? = null,
    targetTickCount: Int = 3,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val showAverageLegend = averageValue != null && averageLabel != null
        val showReferenceLegend = referenceValue != null && referenceLabel != null
        if (showAverageLegend || showReferenceLegend) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showAverageLegend) {
                    val avgLegendLineColor = TextSecondary
                    Canvas(modifier = Modifier.size(width = 16.dp, height = 2.dp)) {
                        drawLine(
                            color = avgLegendLineColor,
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(averageLabel, fontSize = 13.sp, color = TextSecondary)
                }
                if (showReferenceLegend) {
                    val refLegendLineColor = AccentAmber
                    Spacer(modifier = Modifier.width(12.dp))
                    Canvas(modifier = Modifier.size(width = 16.dp, height = 2.dp)) {
                        drawLine(
                            color = refLegendLineColor,
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(referenceLabel, fontSize = 13.sp, color = AccentAmber)
                }
            }
        }

        val avgLineColor = TextSecondary.copy(alpha = 0.6f)
        val refLineColor = AccentAmber.copy(alpha = 0.8f)
        val dotCenterColor = TextPrimary
        val gridLineColor = DarkBorder
        val axisLabelColor = TextSecondary
        val axisGutter = if (tickFormatter != null) 48.dp else 0.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(points, tickFormatter) {
                        detectTapGestures { tapOffset ->
                            val gutterPx = axisGutter.toPx()
                            val plotLeft = gutterPx + 6.dp.toPx()
                            val plotWidth = size.width - gutterPx - 12.dp.toPx()
                            onSelectIndex(nearestLineIndex(tapOffset.x, plotLeft, plotWidth, points.size))
                        }
                    }
                    .pointerInput(points, tickFormatter) {
                        detectDragGestures { change, _ ->
                            val gutterPx = axisGutter.toPx()
                            val plotLeft = gutterPx + 6.dp.toPx()
                            val plotWidth = size.width - gutterPx - 12.dp.toPx()
                            onSelectIndex(nearestLineIndex(change.position.x, plotLeft, plotWidth, points.size))
                        }
                    }
            ) {
                val maxValue = maxOf(
                    points.maxOfOrNull { it.value } ?: 0.0,
                    averageValue ?: 0.0,
                    referenceValue ?: 0.0
                )
                val maxSafe = if (maxValue > 0.0) maxValue else 1.0
                val ticks = tickFormatter
                    ?.let { ChartScale.computeTicks(maxSafe, targetTickCount) }
                    ?: emptyList()
                val scaleMax = ticks.lastOrNull() ?: maxSafe

                val gutterPx = axisGutter.toPx()
                val topPadding = 12.dp.toPx()
                val bottomPadding = 12.dp.toPx()
                val chartHeight = size.height - topPadding - bottomPadding
                val horizontalPadding = 6.dp.toPx()
                val plotLeft = gutterPx + horizontalPadding
                val spanWidth = size.width - gutterPx - horizontalPadding * 2f

                fun yFor(value: Double): Float {
                    val ratio = (value / scaleMax).coerceIn(0.0, 1.0)
                    return (topPadding + chartHeight * (1f - ratio.toFloat()))
                }

                fun xFor(index: Int): Float {
                    if (points.size <= 1) return plotLeft + spanWidth / 2f
                    val step = spanWidth / (points.size - 1).toFloat()
                    return plotLeft + index * step
                }

                if (ticks.isNotEmpty()) {
                    ticks.forEach { tick ->
                        val gridY = yFor(tick)
                        drawLine(
                            color = gridLineColor,
                            start = Offset(gutterPx, gridY),
                            end = Offset(size.width, gridY),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    tickFormatter?.let { formatter ->
                        drawYAxisLabels(
                            ticks = ticks,
                            scaleMax = scaleMax,
                            topPadding = topPadding,
                            chartHeight = chartHeight,
                            labelRightX = gutterPx - 6.dp.toPx(),
                            labelColor = axisLabelColor,
                            format = formatter
                        )
                    }
                }

                if (averageValue != null && averageValue > 0.0) {
                    val avgY = yFor(averageValue)
                    drawLine(
                        color = avgLineColor,
                        start = Offset(gutterPx, avgY),
                        end = Offset(size.width, avgY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                if (referenceValue != null && referenceValue > 0.0) {
                    val refY = yFor(referenceValue)
                    drawLine(
                        color = refLineColor,
                        start = Offset(gutterPx, refY),
                        end = Offset(size.width, refY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                val linePath = Path()
                points.forEachIndexed { index, point ->
                    val x = xFor(index)
                    val y = yFor(point.value)
                    if (index == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                }
                drawPath(
                    color = lineColor,
                    path = linePath,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                points.forEachIndexed { index, point ->
                    val center = Offset(xFor(index), yFor(point.value))
                    val isSelected = index == selectedIndex
                    if (isSelected) {
                        drawCircle(
                            color = lineColor.copy(alpha = 0.3f),
                            radius = 8.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = lineColor,
                            radius = 5.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = dotCenterColor,
                            radius = 2.5.dp.toPx(),
                            center = center
                        )
                    } else if (point.value > 0.0) {
                        drawCircle(
                            color = lineColor,
                            radius = 3.dp.toPx(),
                            center = center
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { index, point ->
                val isSelected = index == selectedIndex
                Text(
                    text = point.label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) TextPrimary else TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun nearestLineIndex(positionX: Float, plotLeft: Float, plotWidth: Float, pointCount: Int): Int {
    if (pointCount <= 1) return 0
    val step = plotWidth / (pointCount - 1).toFloat()
    return ((positionX - plotLeft) / step).roundToInt().coerceIn(0, pointCount - 1)
}

data class YearlyBarData(
    val year: Int,
    val monthlyExpenseCents: List<Long>,
    val totalExpenseCents: Long,
    val color: Color = Color.Unspecified
)

@Composable
fun InteractiveYearComparisonChart(
    years: List<YearlyBarData>,
    modifier: Modifier = Modifier
) {
    if (years.isEmpty()) return

    val isPrivacy = LocalPrivacyMode.current
    val monthLabels = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            years.forEachIndexed { index, yearData ->
                if (index > 0) Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(yearData.color)
                )
                Spacer(modifier = Modifier.width(4.dp))
                val isPrivacy = LocalPrivacyMode.current
                Text(
                    text = "${yearData.year}: ${if (isPrivacy) MoneyCents.MASKED_STRING else MoneyCents.formatCents(yearData.totalExpenseCents, false)}",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val gridLineColor = DarkBorder
            val axisLabelColor = TextSecondary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val globalMax = years.maxOfOrNull { yearData ->
                    yearData.monthlyExpenseCents.maxOfOrNull { it } ?: 0L
                } ?: 0L
                val maxCents = maxOf(globalMax, 1L)
                val ticks = ChartScale.computeTicks(maxCents.toDouble(), 3)
                val scaleMax = (ticks.lastOrNull() ?: maxCents.toDouble()).coerceAtLeast(1.0)
                val scaleMaxF = scaleMax.toFloat()

                val gutterPx = 48.dp.toPx()
                val topPadding = 12.dp.toPx()
                val bottomPadding = 4.dp.toPx()
                val chartHeight = size.height - topPadding - bottomPadding
                val slotWidth = (size.width - gutterPx) / 12f
                val barWidth = (slotWidth / (years.size + 1).toFloat()).coerceAtLeast(2f)
                val barGap = if (years.size > 1) 1.dp.toPx() else 0f
                val groupWidth = barWidth * years.size + barGap * (years.size - 1)

                ticks.forEach { tick ->
                    val ratio = (tick / scaleMax).coerceIn(0.0, 1.0)
                    val gridY = topPadding + chartHeight * (1f - ratio.toFloat())
                    drawLine(
                        color = gridLineColor,
                        start = Offset(gutterPx, gridY),
                        end = Offset(size.width, gridY),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                drawYAxisLabels(
                    ticks = ticks,
                    scaleMax = scaleMax,
                    topPadding = topPadding,
                    chartHeight = chartHeight,
                    labelRightX = gutterPx - 6.dp.toPx(),
                    labelColor = axisLabelColor,
                    format = { ChartScale.formatCompactCents(it.roundToLong(), isPrivacy) }
                )

                years.forEachIndexed { seriesIndex, yearData ->
                    for (monthIdx in 0..11) {
                        val cents = yearData.monthlyExpenseCents.getOrNull(monthIdx) ?: 0L
                        if (cents <= 0L) continue
                        val ratio = (cents.toFloat() / scaleMaxF).coerceIn(0f, 1f)
                        val barHeight = chartHeight * ratio
                        val slotLeft = gutterPx + monthIdx * slotWidth
                        val barLeft = slotLeft + (slotWidth - groupWidth) / 2f + seriesIndex * (barWidth + barGap)

                        drawRoundRect(
                            color = yearData.color,
                            topLeft = Offset(barLeft, topPadding + chartHeight - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            monthLabels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
