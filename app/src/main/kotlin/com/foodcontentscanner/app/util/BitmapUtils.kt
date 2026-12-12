package com.foodcontentscanner.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.camera.core.ImageProxy
import kotlin.math.max
import kotlin.math.roundToInt

data class PixelCropBounds(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)

object BitmapUtils {

    fun imageProxyToUprightBitmap(imageProxy: ImageProxy): Bitmap {
        val rawBitmap = imageProxy.toBitmap()
        val rotation = imageProxy.imageInfo.rotationDegrees
        val rotated = if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                if (it !== rawBitmap) rawBitmap.recycle()
            }
        } else {
            rawBitmap
        }
        return downscaleIfNeeded(rotated, maxDimension = 1920)
    }

    fun uriToBitmap(context: Context, uri: Uri): Bitmap? {
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } ?: return null

        return downscaleIfNeeded(bitmap, maxDimension = 1920)
    }

    fun computeNormalizedCropBounds(
        bitmapWidth: Int,
        bitmapHeight: Int,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float,
    ): PixelCropBounds {
        val safeW = bitmapWidth.coerceAtLeast(1)
        val safeH = bitmapHeight.coerceAtLeast(1)
        val l = normLeft.coerceIn(0f, 0.95f)
        val t = normTop.coerceIn(0f, 0.95f)
        val r = normRight.coerceIn(l + 0.05f, 1f)
        val b = normBottom.coerceIn(t + 0.05f, 1f)

        val pxLeft = (l * safeW).roundToInt().coerceIn(0, safeW - 1)
        val pxTop = (t * safeH).roundToInt().coerceIn(0, safeH - 1)
        val pxRight = (r * safeW).roundToInt().coerceIn(pxLeft + 1, safeW)
        val pxBottom = (b * safeH).roundToInt().coerceIn(pxTop + 1, safeH)

        return PixelCropBounds(
            x = pxLeft,
            y = pxTop,
            width = (pxRight - pxLeft).coerceAtLeast(1),
            height = (pxBottom - pxTop).coerceAtLeast(1),
        )
    }

    fun cropNormalized(
        bitmap: Bitmap,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float,
    ): Bitmap {
        val bounds = computeNormalizedCropBounds(
            bitmapWidth = bitmap.width,
            bitmapHeight = bitmap.height,
            normLeft = normLeft,
            normTop = normTop,
            normRight = normRight,
            normBottom = normBottom,
        )
        return Bitmap.createBitmap(bitmap, bounds.x, bounds.y, bounds.width, bounds.height)
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / largest
        val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }
}
