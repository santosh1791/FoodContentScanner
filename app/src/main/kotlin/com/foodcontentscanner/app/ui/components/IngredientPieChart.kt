package com.foodcontentscanner.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.foodcontentscanner.app.model.IngredientAnalysis
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private data class PieSlice(
    val ingredient: IngredientAnalysis?,
    val label: String,
    val displayPercent: Double,
    val color: Color,
    val startAngle: Float,
    val sweepAngle: Float,
)

@Composable
fun IngredientPieChart(
    percentageIngredients: List<IngredientAnalysis>,
    selectedIngredientId: String?,
    onSliceTapped: (IngredientAnalysis) -> Unit,
    onUnlistedSliceTapped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slices = remember(percentageIngredients) {
        buildPieSlices(percentageIngredients)
    }

    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650),
        label = "pieSweepAnim",
    )

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f, 0f, 1f, android.graphics.Color.argb(140, 0, 0, 0))
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(276.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .size(276.dp)
                    .pointerInput(slices) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val radius = min(size.width, size.height) * 0.43f
                            val dist = hypot(dx, dy)
                            if (dist <= radius + 16f) {
                                // Convert to degrees starting at -90 (12 o'clock) clockwise
                                val rawDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                val clockDeg = ((rawDeg + 90f) % 360f + 360f) % 360f
                                val hit = slices.firstOrNull { slice ->
                                    val start = ((slice.startAngle + 90f) % 360f + 360f) % 360f
                                    clockDeg >= start && clockDeg < start + slice.sweepAngle
                                } ?: slices.lastOrNull()

                                if (hit != null) {
                                    if (hit.ingredient != null) {
                                        onSliceTapped(hit.ingredient)
                                    } else {
                                        onUnlistedSliceTapped()
                                    }
                                }
                            }
                        }
                    },
            ) {
                val baseRadius = min(size.width, size.height) * 0.42f
                val cx = size.width / 2f
                val cy = size.height / 2f
                labelPaint.textSize = (baseRadius * 0.13f).coerceAtLeast(24f)

                slices.forEach { slice ->
                    val animatedSweep = slice.sweepAngle * animProgress
                    if (animatedSweep <= 0.2f) return@forEach

                    val isSelected = slice.ingredient != null && slice.ingredient.id == selectedIngredientId
                    val popOffset = if (isSelected) 14f else 0f
                    val midAngleRad = Math.toRadians((slice.startAngle + slice.sweepAngle / 2f).toDouble())
                    val offsetX = (cos(midAngleRad) * popOffset).toFloat()
                    val offsetY = (sin(midAngleRad) * popOffset).toFloat()

                    val topLeft = Offset(cx - baseRadius + offsetX, cy - baseRadius + offsetY)
                    val arcSize = Size(baseRadius * 2f, baseRadius * 2f)

                    drawArc(
                        color = slice.color,
                        startAngle = slice.startAngle,
                        sweepAngle = animatedSweep,
                        useCenter = true,
                        topLeft = topLeft,
                        size = arcSize,
                    )

                    drawArc(
                        color = Color.White,
                        startAngle = slice.startAngle,
                        sweepAngle = animatedSweep,
                        useCenter = true,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = if (isSelected) 6f else 3.5f),
                    )

                    // Draw crisp percentage inside slices wide enough to fit text
                    if (slice.sweepAngle >= 22f && animProgress > 0.85f) {
                        val labelRadius = baseRadius * 0.64f
                        val lx = cx + offsetX + (cos(midAngleRad) * labelRadius).toFloat()
                        val ly = cy + offsetY + (sin(midAngleRad) * labelRadius).toFloat() + labelPaint.textSize * 0.35f
                        val pctText = if (slice.displayPercent % 1.0 == 0.0) {
                            "${slice.displayPercent.toInt()}%"
                        } else {
                            String.format("%.1f%%", slice.displayPercent)
                        }
                        drawContext.canvas.nativeCanvas.drawText(pctText, lx, ly, labelPaint)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Tap any pie slice to inspect chemical name, health impact & bans",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun buildPieSlices(items: List<IngredientAnalysis>): List<PieSlice> {
    if (items.isEmpty()) return emptyList()

    val rawTotal = items.sumOf { it.percentage ?: 0.0 }
    val hasRemainder = rawTotal < 99.0
    val scaleFactor = if (rawTotal > 100.0) 100.0 / rawTotal else 1.0

    val slices = mutableListOf<PieSlice>()
    var currentStart = -90f

    items.forEach { item ->
        val pct = item.percentage ?: return@forEach
        val sweep = ((pct * scaleFactor) / 100.0 * 360.0).toFloat()
        slices.add(
            PieSlice(
                ingredient = item,
                label = item.displayName,
                displayPercent = pct,
                color = item.tier.sliceColor,
                startAngle = currentStart,
                sweepAngle = sweep,
            ),
        )
        currentStart += sweep
    }

    if (hasRemainder) {
        val remainderPct = (100.0 - rawTotal).coerceAtLeast(0.5)
        val sweep = (remainderPct / 100.0 * 360.0).toFloat().coerceAtMost(270f - currentStart)
        if (sweep > 1f) {
            slices.add(
                PieSlice(
                    ingredient = null,
                    label = "Other Unlisted %",
                    displayPercent = remainderPct,
                    color = Color(0xFF94A3B8),
                    startAngle = currentStart,
                    sweepAngle = sweep,
                ),
            )
        }
    }

    return slices
}
