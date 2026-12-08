package com.notayan.wallwidgy.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.WallpaperManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.mainUrl
import com.notayan.wallwidgy.network.NetworkModule
import com.notayan.wallwidgy.repository.FavoritesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlin.random.Random

private const val MAX_RETRY_ATTEMPTS = 3
private const val CHANNEL_ID = "auto_wallpaper_channel"
private const val NOTIFICATION_ID_UPDATED = 4242
private const val NOTIFICATION_ID_PROGRESS = 4243

internal fun filterRotationCandidates(
    wallpapers: List<Wallpaper>,
    mode: String,
    rotationValue: String,
    favorites: Set<String>
): List<Wallpaper> {
    val phoneWallpapers = wallpapers.filter { !it.orientation.equals("Desktop", ignoreCase = true) }
    if (phoneWallpapers.isEmpty()) return emptyList()

    val filtered = when (mode) {
        "favorites" -> phoneWallpapers.filter { favorites.contains(it.fileName) }
        "category" -> {
            val targetCategory = rotationValue.removePrefix("#").trim().lowercase()
            phoneWallpapers.filter {
                it.category.removePrefix("#").trim().lowercase() == targetCategory
            }
        }
        "color" -> {
            val targetColor = rotationValue.removePrefix("#").trim().lowercase()
            phoneWallpapers.filter { wp ->
                wp.data?.primaryColors?.any {
                    it.removePrefix("#").trim().lowercase() == targetColor
                } == true || wp.data?.colorPalette?.removePrefix("#")?.trim()?.lowercase() == targetColor
            }
        }
        else -> phoneWallpapers
    }

    return filtered.ifEmpty { phoneWallpapers }
}

internal fun pickNextWallpaper(
    candidates: List<Wallpaper>,
    lastFileName: String?,
    excludeFileName: String? = null,
    random: Random = Random
): Wallpaper? {
    if (candidates.isEmpty()) return null
    val withoutExcluded = if (!excludeFileName.isNullOrEmpty()) {
        candidates.filter { it.fileName != excludeFileName }.ifEmpty { candidates }
    } else {
        candidates
    }
    val pool = if (withoutExcluded.size > 1 && !lastFileName.isNullOrEmpty()) {
        withoutExcluded.filter { it.fileName != lastFileName }.ifEmpty { withoutExcluded }
    } else {
        withoutExcluded
    }
    return pool[random.nextInt(pool.size)]
}

class AutoWallpaperWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun getForegroundInfo(): ForegroundInfo {
        ensureNotificationChannel()
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle("Updating Wallpaper")
            .setContentText("Fetching next wallpaper...")
            .setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setOngoing(true)
            .build()
        return ForegroundInfo(NOTIFICATION_ID_PROGRESS, notification)
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val favoritesRepository = FavoritesRepository(applicationContext)
        val snapshot = favoritesRepository.getRotationSnapshot()
        if (!snapshot.enabled) {
            return@withContext Result.success()
        }

        val fresh = NetworkModule.fetchIndices(
            snapshot.defaultIndexEnabled,
            snapshot.customIndices,
            snapshot.enabledCustomIndices
        )
        val allFetched = fresh.wallpapers.ifEmpty {
            NetworkModule.fetchIndices(
                snapshot.defaultIndexEnabled,
                snapshot.customIndices,
                snapshot.enabledCustomIndices,
                cacheControl = "only-if-cached, max-stale=2592000"
            ).wallpapers
        }

        if (allFetched.isEmpty()) {
            return@withContext retryOrFail()
        }

        try {
            val wm = WallpaperManager.getInstance(applicationContext)
            val dm = applicationContext.resources.displayMetrics
            val targetWidth = wm.desiredMinimumWidth
                .takeIf { it > 0 }
                ?.coerceIn(dm.widthPixels, dm.widthPixels * 2)
                ?: (dm.widthPixels * 2)
            val targetHeight = wm.desiredMinimumHeight
                .takeIf { it > 0 }
                ?.coerceIn(dm.heightPixels, dm.heightPixels * 2)
                ?: dm.heightPixels

            val useSeparateForBoth =
                snapshot.separateScreens &&
                    snapshot.target == "both" &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.N

            if (useSeparateForBoth) {
                val homeCandidates = filterRotationCandidates(
                    wallpapers = allFetched,
                    mode = snapshot.mode,
                    rotationValue = snapshot.value,
                    favorites = snapshot.favorites
                )
                val homeWp = pickNextWallpaper(homeCandidates, snapshot.lastFile)
                    ?: return@withContext Result.success()

                val lockValue = if (snapshot.mode == "category" && snapshot.lockCategory.isNotBlank()) {
                    snapshot.lockCategory
                } else {
                    snapshot.value
                }
                val lockCandidates = filterRotationCandidates(
                    wallpapers = allFetched,
                    mode = snapshot.mode,
                    rotationValue = lockValue,
                    favorites = snapshot.favorites
                )
                val lockWp = pickNextWallpaper(
                    candidates = lockCandidates,
                    lastFileName = snapshot.lastLockFile,
                    excludeFileName = homeWp.fileName
                ) ?: return@withContext Result.success()

                val (homeBmp, lockBmp) = coroutineScope {
                    val homeDeferred = async { fetchBitmap(homeWp.mainUrl, targetWidth, targetHeight) }
                    val lockDeferred = async { fetchBitmap(lockWp.mainUrl, targetWidth, targetHeight) }
                    homeDeferred.await() to lockDeferred.await()
                }
                if (homeBmp != null && lockBmp != null) {
                    wm.setBitmap(homeBmp, null, true, WallpaperManager.FLAG_SYSTEM)
                    wm.setBitmap(lockBmp, null, true, WallpaperManager.FLAG_LOCK)
                    favoritesRepository.setRotationLastTime(
                        System.currentTimeMillis(),
                        fileName = homeWp.fileName,
                        lockFileName = lockWp.fileName
                    )
                    val homeTitle = homeWp.data?.title ?: homeWp.fileName
                    val lockTitle = lockWp.data?.title ?: lockWp.fileName
                    showNotification("Home: $homeTitle • Lock: $lockTitle")
                    return@withContext Result.success()
                }
                return@withContext retryOrFail()
            }

            val candidates = filterRotationCandidates(
                wallpapers = allFetched,
                mode = snapshot.mode,
                rotationValue = snapshot.value,
                favorites = snapshot.favorites
            )
            val selectedWp = pickNextWallpaper(candidates, snapshot.lastFile)
                ?: return@withContext Result.success()

            val bmp = fetchBitmap(selectedWp.mainUrl, targetWidth, targetHeight)
            if (bmp != null) {
                val flags = when (snapshot.target) {
                    "home" -> WallpaperManager.FLAG_SYSTEM
                    "lock" -> WallpaperManager.FLAG_LOCK
                    "both" -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                    else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    wm.setBitmap(bmp, null, true, flags)
                } else {
                    wm.setBitmap(bmp)
                }
                favoritesRepository.setRotationLastTime(
                    System.currentTimeMillis(),
                    selectedWp.fileName
                )
                showNotification(selectedWp.data?.title ?: selectedWp.fileName)
                return@withContext Result.success()
            }
            return@withContext retryOrFail()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext retryOrFail()
        }
    }

    private suspend fun fetchBitmap(url: String, targetWidth: Int, targetHeight: Int): Bitmap? {
        val req = ImageRequest.Builder(applicationContext)
            .data(url)
            .size(targetWidth, targetHeight)
            .scale(Scale.FIT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
        val res = applicationContext.imageLoader.execute(req)
        return if (res is SuccessResult) {
            (res.drawable as? BitmapDrawable)?.bitmap
        } else {
            null
        }
    }

    private fun retryOrFail(): Result =
        if (runAttemptCount >= MAX_RETRY_ATTEMPTS) Result.failure() else Result.retry()

    private fun ensureNotificationChannel(): NotificationManager {
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            notificationManager.getNotificationChannel(CHANNEL_ID) == null
        ) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Auto Wallpaper Rotation",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }
        return notificationManager
    }

    private fun showNotification(title: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notificationManager = ensureNotificationChannel()
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle("Wallpaper Updated")
            .setContentText("Set new wallpaper: $title")
            .setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_UPDATED, notification)
    }
}
