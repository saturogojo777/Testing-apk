package com.assetguard.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageSizingTest {
    @Test
    fun `landscape image is capped at sixteen hundred pixels`() {
        assertEquals(ImageSize(1600, 900), ImageSizing.fitWithin(3200, 1800, 1600))
    }

    @Test
    fun `portrait thumbnail preserves aspect ratio`() {
        assertEquals(ImageSize(256, 512), ImageSizing.fitWithin(1000, 2000, 512))
        assertEquals(ImageSize(128, 256), ImageSizing.fitWithin(1000, 2000, 256))
    }

    @Test
    fun `small images are not upscaled`() {
        assertEquals(ImageSize(320, 200), ImageSizing.fitWithin(320, 200, 1600))
    }

    @Test
    fun `decoder sampling is a power of two`() {
        assertEquals(1, ImageSizing.decoderSampleSize(1600, 1200))
        assertEquals(2, ImageSizing.decoderSampleSize(6400, 4800))
        assertEquals(4, ImageSizing.decoderSampleSize(12800, 9600))
    }
}
