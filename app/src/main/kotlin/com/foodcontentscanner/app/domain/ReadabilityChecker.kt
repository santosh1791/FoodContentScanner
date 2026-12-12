package com.foodcontentscanner.app.domain

import android.graphics.Bitmap
import android.graphics.Color
import com.foodcontentscanner.app.model.ReadabilityResult
import kotlin.math.abs

object ReadabilityChecker {

    private const val MIN_WIDTH = 48
    private const val MIN_HEIGHT = 36
    private const val MIN_BRIGHTNESS = 20.0
    private const val MAX_BRIGHTNESS = 248.0
    private const val MIN_EDGE_SHARPNESS = 3.8

    /**
     * Used as a diagnostic helper AFTER OCR fails to read usable text,
     * so readable narrow/cropped strips are never prematurely rejected.
     */
    fun diagnoseUnreadableBitmap(bitmap: Bitmap): ReadabilityResult? {
        if (bitmap.width < MIN_WIDTH || bitmap.height < MIN_HEIGHT) {
            return ReadabilityResult(
                isReadable = false,
                reasonTitle = "Cropped Area Too Small",
                reasonMessage = "We couldn't read text from such a tiny crop. Widen the crop box or retake the photo closer to the ingredients list.",
            )
        }

        val sampleW = bitmap.width.coerceIn(48, 160)
        val sampleH = ((bitmap.height.toFloat() / bitmap.width) * sampleW).toInt().coerceIn(32, 240)
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)

        val pixels = IntArray(sampleW * sampleH)
        scaled.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH)
        if (scaled !== bitmap) {
            scaled.recycle()
        }

        val lum = DoubleArray(pixels.size)
        var brightnessSum = 0.0
        for (i in pixels.indices) {
            val c = pixels[i]
            val y = 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)
            lum[i] = y
            brightnessSum += y
        }

        val avgBrightness = brightnessSum / pixels.size
        if (avgBrightness < MIN_BRIGHTNESS) {
            return ReadabilityResult(
                isReadable = false,
                reasonTitle = "Photo Too Dark",
                reasonMessage = "Couldn't read text because there isn't enough light. Turn on the flash or move to a brighter area and retake.",
            )
        }
        if (avgBrightness > MAX_BRIGHTNESS) {
            return ReadabilityResult(
                isReadable = false,
                reasonTitle = "Photo Overexposed",
                reasonMessage = "Couldn't read text because glare or bright reflection is washing out the label. Tilt the packet slightly and retake.",
            )
        }

        var gradientSum = 0.0
        var count = 0
        for (y in 1 until sampleH - 1) {
            val rowOffset = y * sampleW
            for (x in 1 until sampleW - 1) {
                val gx = abs(lum[rowOffset + x + 1] - lum[rowOffset + x - 1])
                val gy = abs(lum[(y + 1) * sampleW + x] - lum[(y - 1) * sampleW + x])
                gradientSum += (gx + gy) * 0.5
                count++
            }
        }
        val sharpness = if (count > 0) gradientSum / count else 0.0
        if (sharpness < MIN_EDGE_SHARPNESS) {
            return ReadabilityResult(
                isReadable = false,
                reasonTitle = "Photo Is Too Blurry",
                reasonMessage = "Couldn't read text because the edges look out of focus or motion-blurred. Hold steady and retake.",
            )
        }

        return null
    }

    fun checkOcrTextReadability(ocrText: String): ReadabilityResult {
        val trimmed = ocrText.trim()
        if (trimmed.length < 12) {
            return ReadabilityResult(
                isReadable = false,
                reasonTitle = "Text Not Readable",
                reasonMessage = "No readable ingredients text was detected in this selection. Try widening the crop box or retaking the photo closer.",
                extractedText = trimmed,
            )
        }

        val words = Regex("[A-Za-z]{3,}").findAll(trimmed).map { it.value }.toList()
        if (words.size < 2) {
            return ReadabilityResult(
                isReadable = false,
                reasonTitle = "Label Text Unclear",
                reasonMessage = "Couldn't read clear ingredient words from this image. Adjust the crop box or retake the photo.",
                extractedText = trimmed,
            )
        }

        val alphaDigits = trimmed.count { it.isLetterOrDigit() }
        val nonWhitespace = trimmed.count { !it.isWhitespace() }.coerceAtLeast(1)
        val signalRatio = alphaDigits.toDouble() / nonWhitespace
        if (signalRatio < 0.45) {
            return ReadabilityResult(
                isReadable = false,
                reasonTitle = "Garbled Text Detected",
                reasonMessage = "Lighting or angle caused distorted characters. Adjust the crop or flatten the packet and retake.",
                extractedText = trimmed,
            )
        }

        return ReadabilityResult(
            isReadable = true,
            reasonTitle = "Readable",
            reasonMessage = "Ingredients text captured successfully.",
            extractedText = trimmed,
        )
    }
}
