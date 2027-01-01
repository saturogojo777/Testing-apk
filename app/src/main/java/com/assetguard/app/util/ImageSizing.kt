package com.assetguard.app.util

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ImageSize(val width: Int, val height: Int)

/** Pure sizing rules shared by the budget-device compressor and its JVM tests. */
object ImageSizing {
    const val MAX_LONG_EDGE = 1600
    const val THUMBNAIL_LONG_EDGE = 256
    const val JPEG_QUALITY = 80

    fun fitWithin(width: Int, height: Int, maxLongEdge: Int): ImageSize {
        require(width > 0 && height > 0) { "Image dimensions must be positive" }
        require(maxLongEdge > 0) { "Maximum long edge must be positive" }
        val scale = min(1f, maxLongEdge.toFloat() / max(width, height))
        return ImageSize(
            width = max(1, (width * scale).roundToInt()),
            height = max(1, (height * scale).roundToInt())
        )
    }

    /** Power-of-two decoder sample size; final dimensions are still enforced exactly. */
    fun decoderSampleSize(width: Int, height: Int, maxLongEdge: Int = MAX_LONG_EDGE): Int {
        require(width > 0 && height > 0) { "Image dimensions must be positive" }
        var sample = 1
        while (
            width / (sample * 2) >= maxLongEdge &&
            height / (sample * 2) >= maxLongEdge
        ) {
            sample *= 2
        }
        return sample
    }
}
