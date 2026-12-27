package com.notayan.wallwidgy

import com.notayan.wallwidgy.ui.screens.wallpaperAccessGranted
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperAccessTest {
    @Test
    fun android13AndLaterRequireBothGrants() {
        for (sdk in listOf(33, 34, 36)) {
            assertFalse(wallpaperAccessGranted(sdk, mediaGranted = false, allFilesGranted = true))
            assertFalse(wallpaperAccessGranted(sdk, mediaGranted = true, allFilesGranted = false))
            assertFalse(wallpaperAccessGranted(sdk, mediaGranted = false, allFilesGranted = false))
            assertTrue(wallpaperAccessGranted(sdk, mediaGranted = true, allFilesGranted = true))
        }
    }

    @Test
    fun olderAndroidOnlyRequiresReadAccessForPreviews() {
        for (sdk in listOf(24, 28, 29, 30, 32)) {
            assertTrue(wallpaperAccessGranted(sdk, mediaGranted = true, allFilesGranted = false))
            assertFalse(wallpaperAccessGranted(sdk, mediaGranted = false, allFilesGranted = true))
        }
    }
}
