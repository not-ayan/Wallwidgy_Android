package com.notayan.wallwidgy

import com.notayan.wallwidgy.network.GitHubAsset
import com.notayan.wallwidgy.update.UpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManagerTest {
    @Test
    fun versionComparisonHandlesPrefixAndPatchLevels() {
        assertTrue(UpdateManager.isNewerVersion("1.6", "v1.7"))
        assertTrue(UpdateManager.isNewerVersion("1.6", "1.6.1"))
        assertTrue(UpdateManager.isNewerVersion("v1.6", "v2.0.0-beta"))
        assertFalse(UpdateManager.isNewerVersion("1.6", "v1.6"))
        assertFalse(UpdateManager.isNewerVersion("1.7", "v1.6.9"))
    }

    @Test
    fun selectBestApkAssetMatchesAbiPriorityThenUniversal() {
        val universal = GitHubAsset("Wallwidgy-v1.7-all-universal-release.apk", 48_000_000L, "https://example.com/uni.apk")
        val arm64 = GitHubAsset("Wallwidgy-v1.7-arm64-v8a-release.apk", 13_000_000L, "https://example.com/arm64.apk")
        val armv7 = GitHubAsset("Wallwidgy-v1.7-armeabi-v7a-release.apk", 10_000_000L, "https://example.com/armv7.apk")

        assertEquals(arm64, UpdateManager.selectBestApkAsset(listOf(universal, armv7, arm64), arrayOf("arm64-v8a", "armeabi-v7a")))
        assertEquals(armv7, UpdateManager.selectBestApkAsset(listOf(universal, armv7), arrayOf("arm64-v8a", "armeabi-v7a")))
        assertEquals(universal, UpdateManager.selectBestApkAsset(listOf(universal, arm64), arrayOf("x86_64")))
    }
}
