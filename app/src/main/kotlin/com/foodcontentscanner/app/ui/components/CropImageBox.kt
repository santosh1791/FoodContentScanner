package com.foodcontentscanner.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

data class NormalizedCropRect(
    val left: Float = 0.05f,
    val top: Float = 0.20f,
    val right: Float = 0.95f,
    val bottom: Float = 0.80f,
) {
    companion object {
        val Full = NormalizedCropRect(0f, 0f, 1f, 1f)
        val DefaultIngredients = NormalizedCropRect(0.06f, 0.20f, 0.94f, 0.78f)
    }

    val isFullImage: Boolean
        get() = left <= 0.01f && top <= 0.01f && right >= 0.99f && bottom >= 0.99f
}

private enum class DragHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    TOP_EDGE,
    BOTTOM_EDGE,
    LEFT_EDGE,
    RIGHT_EDGE,
    MOVE_BOX,
    NONE,
}

@Composable
fun CropImageBox(
    bitmap: Bitmap,
    cropRect: NormalizedCropRect,
    onCropRectChange: (NormalizedCropRect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val latestCrop by rememberUpdatedState(cropRect)
    val latestOnChange by rememberUpdatedState(onCropRectChange)
    val density = LocalDensity.current
    val cornerHitRadiusPx = with(density) { 36.dp.toPx() }
    val edgeHitRadiusPx = with(density) { 26.dp.toPx() }

    BoxWithConstraints(modifier = modifier) {
        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
        val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)

        val scale = min(containerW / bmpW, containerH / bmpH)
        val dispW = (bmpW * scale).coerceAtLeast(1f)
        val dispH = (bmpH * scale).coerceAtLeast(1f)
        val imgLeft = (containerW - dispW) / 2f
        val imgTop = (containerH - dispH) / 2f
        val imageRect = Rect(imgLeft, imgTop, imgLeft + dispW, imgTop + dispH)

        Image(
            bitmap = imageBitmap,
            contentDescription = "Captured Food Label",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        var activeHandle = remember { DragHandle.NONE }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .pointerInput(imageRect) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val c = latestCrop
                            val l = imageRect.left + c.left * dispW
                            val t = imageRect.top + c.top * dispH
                            val r = imageRect.left + c.right * dispW
                            val b = imageRect.top + c.bottom * dispH

                            activeHandle = when {
                                hypot(start.x - l, start.y - t) <= cornerHitRadiusPx -> DragHandle.TOP_LEFT
                                hypot(start.x - r, start.y - t) <= cornerHitRadiusPx -> DragHandle.TOP_RIGHT
                                hypot(start.x - l, start.y - b) <= cornerHitRadiusPx -> DragHandle.BOTTOM_LEFT
                                hypot(start.x - r, start.y - b) <= cornerHitRadiusPx -> DragHandle.BOTTOM_RIGHT
                                abs(start.y - t) <= edgeHitRadiusPx && start.x in l..r -> DragHandle.TOP_EDGE
                                abs(start.y - b) <= edgeHitRadiusPx && start.x in l..r -> DragHandle.BOTTOM_EDGE
                                abs(start.x - l) <= edgeHitRadiusPx && start.y in t..b -> DragHandle.LEFT_EDGE
                                abs(start.x - r) <= edgeHitRadiusPx && start.y in t..b -> DragHandle.RIGHT_EDGE
                                start.x in l..r && start.y in t..b -> DragHandle.MOVE_BOX
                                else -> DragHandle.NONE
                            }
                        },
                        onDragEnd = { activeHandle = DragHandle.NONE },
                        onDragCancel = { activeHandle = DragHandle.NONE },
                        onDrag = { change, dragAmount ->
                            if (activeHandle == DragHandle.NONE) return@detectDragGestures
                            change.consume()

                            val dx = dragAmount.x / dispW
                            val dy = dragAmount.y / dispH
                            val minSpan = 0.10f
                            val c = latestCrop

                            val next = when (activeHandle) {
                                DragHandle.TOP_LEFT -> c.copy(
                                    left = (c.left + dx).coerceIn(0f, c.right - minSpan),
                                    top = (c.top + dy).coerceIn(0f, c.bottom - minSpan),
                                )
                                DragHandle.TOP_RIGHT -> c.copy(
                                    right = (c.right + dx).coerceIn(c.left + minSpan, 1f),
                                    top = (c.top + dy).coerceIn(0f, c.bottom - minSpan),
                                )
                                DragHandle.BOTTOM_LEFT -> c.copy(
                                    left = (c.left + dx).coerceIn(0f, c.right - minSpan),
                                    bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f),
                                )
                                DragHandle.BOTTOM_RIGHT -> c.copy(
                                    right = (c.right + dx).coerceIn(c.left + minSpan, 1f),
                                    bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f),
                                )
                                DragHandle.TOP_EDGE -> c.copy(
                                    top = (c.top + dy).coerceIn(0f, c.bottom - minSpan),
                                )
                                DragHandle.BOTTOM_EDGE -> c.copy(
                                    bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f),
                                )
                                DragHandle.LEFT_EDGE -> c.copy(
                                    left = (c.left + dx).coerceIn(0f, c.right - minSpan),
                                )
                                DragHandle.RIGHT_EDGE -> c.copy(
                                    right = (c.right + dx).coerceIn(c.left + minSpan, 1f),
                                )
                                DragHandle.MOVE_BOX -> {
                                    val w = c.right - c.left
                                    val h = c.bottom - c.top
                                    val nl = (c.left + dx).coerceIn(0f, 1f - w)
                                    val nt = (c.top + dy).coerceIn(0f, 1f - h)
                                    NormalizedCropRect(nl, nt, nl + w, nt + h)
                                }
                                DragHandle.NONE -> c
                            }
                            latestOnChange(next)
                        },
                    )
                },
        ) {
            // Dim full image rect outside the crop selection
            drawRect(
                color = Color.Black.copy(alpha = 0.56f),
                topLeft = Offset(imageRect.left, imageRect.top),
                size = Size(dispW, dispH),
            )

            val cl = imageRect.left + cropRect.left * dispW
            val ct = imageRect.top + cropRect.top * dispH
            val cr = imageRect.left + cropRect.right * dispW
            val cb = imageRect.top + cropRect.bottom * dispH
            val cw = cr - cl
            val ch = cb - ct

            // Clear inside the crop rectangle so ingredients stay sharp and bright
            drawRect(
                color = Color.Transparent,
                topLeft = Offset(cl, ct),
                size = Size(cw, ch),
                blendMode = BlendMode.Clear,
            )

            // Crisp green border
            val accent = Color(0xFF4ADE80)
            drawRect(
                color = accent,
                topLeft = Offset(cl, ct),
                size = Size(cw, ch),
                style = Stroke(width = 4f),
            )

            // Subtle 3x3 guide grid
            val gridColor = Color.White.copy(alpha = 0.28f)
            for (i in 1..2) {
                val x = cl + cw * (i / 3f)
                val y = ct + ch * (i / 3f)
                drawLine(gridColor, Offset(x, ct), Offset(x, cb), strokeWidth = 1.5f)
                drawLine(gridColor, Offset(cl, y), Offset(cr, y), strokeWidth = 1.5f)
            }

            // Bold L-shaped corner handles + edge bars for easy thumb grabbing
            val arm = min(38f, min(cw, ch) * 0.25f)
            val handleStroke = 10f
            // Top-Left
            drawLine(accent, Offset(cl, ct), Offset(cl + arm, ct), strokeWidth = handleStroke, cap = StrokeCap.Round)
            drawLine(accent, Offset(cl, ct), Offset(cl, ct + arm), strokeWidth = handleStroke, cap = StrokeCap.Round)
            // Top-Right
            drawLine(accent, Offset(cr, ct), Offset(cr - arm, ct), strokeWidth = handleStroke, cap = StrokeCap.Round)
            drawLine(accent, Offset(cr, ct), Offset(cr, ct + arm), strokeWidth = handleStroke, cap = StrokeCap.Round)
            // Bottom-Left
            drawLine(accent, Offset(cl, cb), Offset(cl + arm, cb), strokeWidth = handleStroke, cap = StrokeCap.Round)
            drawLine(accent, Offset(cl, cb), Offset(cl, cb - arm), strokeWidth = handleStroke, cap = StrokeCap.Round)
            // Bottom-Right
            drawLine(accent, Offset(cr, cb), Offset(cr - arm, cb), strokeWidth = handleStroke, cap = StrokeCap.Round)
            drawLine(accent, Offset(cr, cb), Offset(cr, cb - arm), strokeWidth = handleStroke, cap = StrokeCap.Round)

            // Edge grab pills (midpoints)
            val midX = (cl + cr) / 2f
            val midY = (ct + cb) / 2f
            val barHalf = min(24f, min(cw, ch) * 0.16f)
            drawLine(Color.White, Offset(midX - barHalf, ct), Offset(midX + barHalf, ct), strokeWidth = 8f, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(midX - barHalf, cb), Offset(midX + barHalf, cb), strokeWidth = 8f, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(cl, midY - barHalf), Offset(cl, midY + barHalf), strokeWidth = 8f, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(cr, midY - barHalf), Offset(cr, midY + barHalf), strokeWidth = 8f, cap = StrokeCap.Round)
        }
    }
}
