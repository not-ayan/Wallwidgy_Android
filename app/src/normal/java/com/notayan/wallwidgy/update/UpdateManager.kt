package com.notayan.wallwidgy.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.notayan.wallwidgy.MainActivity
import com.notayan.wallwidgy.network.GitHubAsset
import com.notayan.wallwidgy.network.NetworkModule
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

object UpdateManager {
    const val LATEST_RELEASE_URL: String =
        "https://api.github.com/repos/not-ayan/Wallwidgy_Android/releases/latest"
    private const val CHANNEL_ID = "update_channel"
    private const val NOTIFICATION_ID = 1001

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
        val apkAssets = assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) &&
                !it.name.contains("fdroid", ignoreCase = true)
        }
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

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "App Updates"
            val descriptionText = "Notifications about new versions and updates"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showUpdateNotification(context: Context, latestVersion: String, downloadUrl: String) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("navigate_to", "update_available")
            putExtra("update_version", latestVersion)
            putExtra("update_url", downloadUrl)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Wallwidgy $latestVersion available")
            .setContentText("Tap to view changelog and install update.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            ) {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
            }
        } catch (_: SecurityException) {
            // Notification permission denied
        }
    }

    fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long, progress: Int) -> Unit
    ): File {
        val request = Request.Builder().url(downloadUrl).build()
        val client = NetworkModule.okHttpClient.newBuilder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
        val call = client.newCall(request)
        val tempFile = File(context.cacheDir, "update.apk.tmp")
        val finalFile = File(context.cacheDir, "update.apk")

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) throw IOException("Download failed (HTTP ${response.code})")
                val body = response.body ?: throw IOException("Empty response body")

                if (tempFile.exists()) tempFile.delete()
                if (finalFile.exists()) finalFile.delete()

                val totalBytes = body.contentLength()
                var bytesDownloaded = 0L

                body.byteStream().use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(16384)
                        var bytesRead = input.read(buffer)
                        var lastReportedProgress = -2
                        var lastReportedBytes = 0L
                        while (bytesRead != -1) {
                            if (Thread.currentThread().isInterrupted) {
                                throw CancellationException("Download canceled")
                            }
                            output.write(buffer, 0, bytesRead)
                            bytesDownloaded += bytesRead
                            val progress = if (totalBytes > 0) (bytesDownloaded * 100 / totalBytes).toInt().coerceIn(0, 100) else -1
                            if (progress != lastReportedProgress || bytesDownloaded - lastReportedBytes >= 262_144L) {
                                lastReportedProgress = progress
                                lastReportedBytes = bytesDownloaded
                                onProgress(bytesDownloaded, totalBytes, progress)
                            }
                            bytesRead = input.read(buffer)
                        }
                    }
                }

                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }
                return finalFile
            }
        } catch (t: Throwable) {
            tempFile.delete()
            if (t is CancellationException) throw t
            throw t
        }
    }

    fun installApk(context: Context, file: File) {
        val apkUri = FileProvider.getUriForFile(
            context,
            "com.notayan.wallwidgy.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
