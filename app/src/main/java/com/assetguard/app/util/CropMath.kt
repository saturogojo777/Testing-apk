package com.assetguard.app.util

/**
 * Pure crop geometry for the offline receipt crop step (Phase 6).
 * Rectangles are normalized to the image (0f..1f on both axes) so the same
 * values apply at preview scale and at full decode scale. No Android types —
 * fully JVM-testable.
 */
data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)

    /** Clamps edges into 0..1, un-inverts, and enforces a minimum size. */
    fun clamped(minFraction: Float = MIN_FRACTION): NormalizedRect =
        CropMath.clampRect(this, minFraction)

    companion object {
        val FULL = NormalizedRect(0f, 0f, 1f, 1f)
        const val MIN_FRACTION = 0.02f
    }
}

data class PixelRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

object CropMath {
    fun clampRect(rect: NormalizedRect, minFraction: Float = NormalizedRect.MIN_FRACTION): NormalizedRect {
        val min = minFraction.coerceIn(0f, 0.5f)
        var left = rect.left.coerceIn(0f, 1f)
        var right = rect.right.coerceIn(0f, 1f)
        var top = rect.top.coerceIn(0f, 1f)
        var bottom = rect.bottom.coerceIn(0f, 1f)
        if (left > right) {
            val swap = left; left = right; right = swap
        }
        if (top > bottom) {
            val swap = top; top = bottom; bottom = swap
        }
        if (right - left < min) {
            right = (left + min).coerceAtMost(1f)
            left = (right - min).coerceAtLeast(0f)
        }
        if (bottom - top < min) {
            bottom = (top + min).coerceAtMost(1f)
            top = (bottom - min).coerceAtLeast(0f)
        }
        return NormalizedRect(left, top, right, bottom)
    }

    /**
     * Rotates a normalized rect by 90° clockwise steps in image coordinates
     * (origin top-left, y down): one CW turn maps (x, y) to (1 - y, x), so the
     * rect (l, t, r, b) becomes (1 - b, l, 1 - t, r). Negative turns wrap.
     */
    fun rotateClockwise(rect: NormalizedRect, quarterTurns: Int): NormalizedRect {
        var turns = ((quarterTurns % 4) + 4) % 4
        var result = rect
        while (turns > 0) {
            result = NormalizedRect(
                left = 1f - result.bottom,
                top = result.left,
                right = 1f - result.top,
                bottom = result.right
            )
            turns--
        }
        return result
    }

    /**
     * Maps a normalized rect onto pixel coordinates of an image, clamped to
     * the image bounds and expanded to at least [minPx] when the image allows.
     * Returns null when the image is smaller than [minPx] on either axis.
     */
    fun toPixelRect(
        rect: NormalizedRect,
        imageWidth: Int,
        imageHeight: Int,
        minPx: Int = 16
    ): PixelRect? {
        if (imageWidth < minPx || imageHeight < minPx) return null
        val clamped = rect.clamped()
        var left = (clamped.left * imageWidth).toInt().coerceIn(0, imageWidth - 1)
        var top = (clamped.top * imageHeight).toInt().coerceIn(0, imageHeight - 1)
        var right = (clamped.right * imageWidth).toInt().coerceIn(left + 1, imageWidth)
        var bottom = (clamped.bottom * imageHeight).toInt().coerceIn(top + 1, imageHeight)
        if (right - left < minPx) {
            right = (left + minPx).coerceAtMost(imageWidth)
            left = (right - minPx).coerceAtLeast(0)
        }
        if (bottom - top < minPx) {
            bottom = (top + minPx).coerceAtMost(imageHeight)
            top = (bottom - minPx).coerceAtLeast(0)
        }
        return PixelRect(left, top, right, bottom)
    }

    /** Width-to-height aspect ratio of a normalized rect on a given image. */
    fun aspectOf(rect: NormalizedRect, imageWidth: Int, imageHeight: Int): Float {
        val pixel = toPixelRect(rect, imageWidth, imageHeight, minPx = 1) ?: return 1f
        return pixel.width.toFloat() / pixel.height.coerceAtLeast(1).toFloat()
    }
}
