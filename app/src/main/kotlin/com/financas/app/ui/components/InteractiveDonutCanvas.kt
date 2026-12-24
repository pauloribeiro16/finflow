package com.financas.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.DarkSurfaceVariant
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sqrt

data class DonutSlice(
    val id: String,
    val name: String,
    val amountCents: Long,
    val percentage: Double,
    val color: Color
)

@Composable
fun InteractiveDonutCanvas(
    slices: List<DonutSlice>,
    selectedSliceId: String?,
    onSelectSlice: (String?) -> Unit,
    centerTitle: String,
    centerValue: String,
    centerSubtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val totalCents = slices.sumOf { it.amountCents }
    val emptyDonutColor = DarkSurfaceVariant

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(slices, selectedSliceId) {
                    detectTapGestures { tapOffset ->
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val dx = tapOffset.x - centerX
                        val dy = tapOffset.y - centerY
                        val dist = sqrt(dx * dx + dy * dy)

                        val radius = min(size.width, size.height) / 2f * 0.82f
                        val strokeWidth = radius * 0.28f
                        val innerRadius = radius - strokeWidth

                        if (dist < innerRadius * 0.65f) {
                            onSelectSlice(null)
                        } else if (dist in (innerRadius * 0.65f)..(radius * 1.35f)) {
                            if (totalCents > 0L && slices.isNotEmpty()) {
                                val rawAngle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                val normalizedAngle = (rawAngle + 90f + 360f) % 360f

                                var cumAngle = 0f
                                var clickedSliceId: String? = null
                                for (slice in slices) {
                                    val sweep = (slice.amountCents.toFloat() / totalCents.toFloat()) * 360f
                                    if (normalizedAngle >= cumAngle && normalizedAngle < cumAngle + sweep) {
                                        clickedSliceId = slice.id
                                        break
                                    }
                                    cumAngle += sweep
                                }

                                if (clickedSliceId != null) {
                                    if (clickedSliceId == selectedSliceId) {
                                        onSelectSlice(null)
                                    } else {
                                        onSelectSlice(clickedSliceId)
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            val canvasRadius = min(size.width, size.height) / 2f * 0.82f
            val baseStrokeWidth = canvasRadius * 0.28f
            val centerOffset = Offset(size.width / 2f, size.height / 2f)

            if (totalCents <= 0L || slices.isEmpty()) {
                drawCircle(
                    color = emptyDonutColor,
                    radius = canvasRadius,
                    center = centerOffset,
                    style = Stroke(width = baseStrokeWidth)
                )
            } else {
                var currentAngle = -90f
                val hasSelection = selectedSliceId != null
                val gap = if (slices.size > 1) 2f else 0f

                slices.forEach { slice ->
                    val sweep = (slice.amountCents.toFloat() / totalCents.toFloat()) * 360f
                    val sweepWithGap = (sweep - gap).coerceAtLeast(0.5f)
                    val isSelected = slice.id == selectedSliceId

                    val stroke = if (isSelected) baseStrokeWidth * 1.35f else baseStrokeWidth
                    val sliceRadius = if (isSelected) canvasRadius + 4.dp.toPx() else canvasRadius
                    val sliceColor = if (hasSelection && !isSelected) {
                        slice.color.copy(alpha = 0.40f)
                    } else {
                        slice.color
                    }

                    drawArc(
                        color = sliceColor,
                        startAngle = currentAngle + (gap / 2f),
                        sweepAngle = sweepWithGap,
                        useCenter = false,
                        topLeft = Offset(centerOffset.x - sliceRadius, centerOffset.y - sliceRadius),
                        size = Size(sliceRadius * 2f, sliceRadius * 2f),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    currentAngle += sweep
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = centerTitle,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = centerValue,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            if (!centerSubtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = centerSubtitle,
                    fontSize = 11.sp,
                    color = AccentBlue,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
