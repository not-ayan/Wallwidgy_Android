package com.notayan.wallwidgy

import com.notayan.wallwidgy.wallpaper.calculateCenterCropBounds
import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperSetterTest {

    @Test
    fun centerCropsWideImageToPortraitScreenAspect() {
        // 16:9 image (1920x1080) onto 9:20 phone screen (1080x2400)
        val crop = calculateCenterCropBounds(
            srcWidth = 1920,
            srcHeight = 1080,
            targetWidth = 1080,
            targetHeight = 2400
        )

        assertEquals(0, crop.top)
        assertEquals(1080, crop.height)
        assertEquals(486, crop.width)
        assertEquals(717, crop.left)
    }

    @Test
    fun centerCropsStandardPortraitToTallScreenAspect() {
        // 9:16 image (1080x1920) onto 9:20 phone screen (1080x2400)
        val crop = calculateCenterCropBounds(
            srcWidth = 1080,
            srcHeight = 1920,
            targetWidth = 1080,
            targetHeight = 2400
        )

        assertEquals(0, crop.top)
        assertEquals(1920, crop.height)
        assertEquals(864, crop.width)
        assertEquals(108, crop.left)
    }

    @Test
    fun preservesExactAspectRatioWithoutCropping() {
        val crop = calculateCenterCropBounds(
            srcWidth = 1440,
            srcHeight = 3200,
            targetWidth = 1080,
            targetHeight = 2400
        )

        assertEquals(0, crop.left)
        assertEquals(0, crop.top)
        assertEquals(1440, crop.width)
        assertEquals(3200, crop.height)
    }

    @Test
    fun centerCropsUltraTallImageToShorterScreenAspect() {
        // 9:22 image (900x2200) onto 9:16 screen (1080x1920)
        val crop = calculateCenterCropBounds(
            srcWidth = 900,
            srcHeight = 2200,
            targetWidth = 1080,
            targetHeight = 1920
        )

        assertEquals(0, crop.left)
        assertEquals(900, crop.width)
        assertEquals(1600, crop.height)
        assertEquals(300, crop.top)
    }
}
