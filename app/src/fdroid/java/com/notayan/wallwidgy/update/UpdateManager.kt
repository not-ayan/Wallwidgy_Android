package com.notayan.wallwidgy.update

import android.content.Context
import android.os.Build
import com.notayan.wallwidgy.network.GitHubAsset
import java.io.File
import java.util.Locale

/**
 * F-Droid flavor implementation: disables in-app self-update downloading and
 * APK installation so updates are delivered exclusively through F-Droid.
 */
object UpdateManager {
    const val LATEST_RELEASE_URL: String = ""

    fun getCurrentVersion(context: Context): String {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    internal fun isNewerVersion(current: String, target: String): Boolean {
        val currentParts = parseVersionParts(current)
        val targetParts = parseVersionParts(target)
        val maxLength = maxOf(currentParts.size, targetParts.size)
        for (i in 0 until maxLength) {
            val currVal = currentParts.getOrNull(i) ?: 0
            val targetVal = targetParts.getOrNull(i) ?: 0
            if (targetVal > currVal) return true
            if (currVal > targetVal) return false
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        val numericPrefix = cleaned.substringBefore("-")
        return numericPrefix.split(".").mapNotNull { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }

    internal fun selectBestApkAsset(
        assets: List<GitHubAsset>,
        supportedAbis: Array<String> = Build.SUPPORTED_ABIS
    ): GitHubAsset? {
        val apkAssets = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apkAssets.isEmpty()) return null
        for (abi in supportedAbis) {
            if (abi.isBlank()) continue
            apkAssets.find { it.name.contains(abi, ignoreCase = true) }?.let { return it }
        }
        return apkAssets.find { it.name.contains("universal", ignoreCase = true) }
            ?: apkAssets.firstOrNull()
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            val kb = (bytes / 1024.0).coerceAtLeast(1.0)
            String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun formatReleaseDate(publishedAt: String?): String? {
        if (publishedAt.isNullOrBlank()) return null
        return publishedAt.substringBefore("T").takeIf { it.length == 10 }
    }

    fun canRequestPackageInstalls(context: Context): Boolean = false

    fun openInstallPermissionSettings(context: Context) {}

    fun createNotificationChannel(context: Context) {}

    fun showUpdateNotification(context: Context, latestVersion: String, downloadUrl: String) {}

    fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long, progress: Int) -> Unit
    ): File {
        throw UnsupportedOperationException("In-app updates are disabled in the F-Droid build.")
    }

    fun installApk(context: Context, file: File) {
        throw UnsupportedOperationException("In-app updates are disabled in the F-Droid build.")
    }
}
