package com.assetguard.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CropMathTest {
    private val eps = 0.0001f

    private fun assertRect(expected: NormalizedRect, actual: NormalizedRect) {
        assertEquals(expected.left, actual.left, eps)
        assertEquals(expected.top, actual.top, eps)
        assertEquals(expected.right, actual.right, eps)
        assertEquals(expected.bottom, actual.bottom, eps)
    }

    @Test
    fun `clamp pulls out-of-range edges into bounds`() {
        val result = NormalizedRect(-0.5f, 0.25f, 1.4f, 0.75f).clamped()
        assertRect(NormalizedRect(0f, 0.25f, 1f, 0.75f), result)
    }

    @Test
    fun `clamp un-inverts swapped edges`() {
        val result = NormalizedRect(0.8f, 0.9f, 0.2f, 0.3f).clamped()
        assertRect(NormalizedRect(0.2f, 0.3f, 0.8f, 0.9f), result)
    }

    @Test
    fun `clamp enforces minimum size at the far edge`() {
        val result = NormalizedRect(0.995f, 0.4f, 1f, 0.6f).clamped(minFraction = 0.05f)
        assertEquals(0.05f, result.width, eps)
        assertEquals(1f, result.right, eps)
    }

    @Test
    fun `full rect stays full`() {
        assertRect(NormalizedRect.FULL, NormalizedRect.FULL.clamped())
    }

    @Test
    fun `rotate clockwise maps corners`() {
        val rect = NormalizedRect(0.1f, 0.2f, 0.4f, 0.6f)
        assertRect(NormalizedRect(0.4f, 0.1f, 0.8f, 0.4f), CropMath.rotateClockwise(rect, 1))
        assertRect(NormalizedRect(0.6f, 0.4f, 0.9f, 0.8f), CropMath.rotateClockwise(rect, 2))
        assertRect(NormalizedRect(0.2f, 0.6f, 0.6f, 0.9f), CropMath.rotateClockwise(rect, 3))
    }

    @Test
    fun `rotate full turns and negative turns wrap`() {
        val rect = NormalizedRect(0.1f, 0.2f, 0.4f, 0.6f)
        assertRect(rect, CropMath.rotateClockwise(rect, 4))
        assertRect(rect, CropMath.rotateClockwise(rect, 0))
        assertRect(
            CropMath.rotateClockwise(rect, 3),
            CropMath.rotateClockwise(rect, -1)
        )
        assertRect(NormalizedRect.FULL, CropMath.rotateClockwise(NormalizedRect.FULL, 1))
    }

    @Test
    fun `pixel mapping scales and clamps`() {
        val pixel = CropMath.toPixelRect(
            NormalizedRect(0.25f, 0.5f, 0.75f, 1.2f),
            imageWidth = 1000,
            imageHeight = 500
        )
        assertEquals(PixelRect(250, 250, 750, 500), pixel)
    }

    @Test
    fun `pixel mapping enforces minimum size inside bounds`() {
        val pixel = CropMath.toPixelRect(
            NormalizedRect(0.99f, 0.99f, 1f, 1f),
            imageWidth = 1000,
            imageHeight = 1000,
            minPx = 16
        )!!
        assertTrue(pixel.width >= 16)
        assertTrue(pixel.height >= 16)
        assertTrue(pixel.right <= 1000 && pixel.bottom <= 1000)
    }

    @Test
    fun `pixel mapping returns null for tiny images`() {
        assertNull(
            CropMath.toPixelRect(NormalizedRect.FULL, imageWidth = 8, imageHeight = 100)
        )
    }

    @Test
    fun `aspect uses pixel dimensions of the image`() {
        // Half the width and all of the height of a 2:1 image -> 1:1 pixels.
        val aspect = CropMath.aspectOf(
            NormalizedRect(0f, 0f, 0.5f, 1f),
            imageWidth = 2000,
            imageHeight = 1000
        )
        assertEquals(1f, aspect, eps)
    }
}
