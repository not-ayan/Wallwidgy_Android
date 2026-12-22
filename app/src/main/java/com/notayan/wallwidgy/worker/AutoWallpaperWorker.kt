package com.notayan.wallwidgy.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.WallpaperManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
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
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.mainUrl
import com.notayan.wallwidgy.network.NetworkModule
import com.notayan.wallwidgy.repository.FavoritesRepository
import com.notayan.wallwidgy.ui.viewmodel.normalizeFavoriteKey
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
    if (wallpapers.isEmpty()) return emptyList()
    val phoneWallpapers = wallpapers.filter { !it.orientation.equals("Desktop", ignoreCase = true) }

    if (mode == "favorites") {
        if (favorites.isEmpty()) return emptyList()
        val normalizedFavs = favorites.mapTo(HashSet(favorites.size)) { normalizeFavoriteKey(it) }
        val phoneFavs = phoneWallpapers.filter { normalizedFavs.contains(normalizeFavoriteKey(it.fileName)) }
        if (phoneFavs.isNotEmpty()) return phoneFavs
        return wallpapers.filter { normalizedFavs.contains(normalizeFavoriteKey(it.fileName)) }
    }

    if (phoneWallpapers.isEmpty()) return emptyList()

    val filtered = when (mode) {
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
    sequential: Boolean = false,
    random: Random = Random
): Wallpaper? = orderedWallpaperCandidates(
    candidates = candidates,
    lastFileName = lastFileName,
    excludeFileName = excludeFileName,
    sequential = sequential,
    random = random
).firstOrNull()

internal fun orderedWallpaperCandidates(
    candidates: List<Wallpaper>,
    lastFileName: String?,
    excludeFileName: String? = null,
    sequential: Boolean = false,
    random: Random = Random
): List<Wallpaper> {
    if (candidates.isEmpty()) return emptyList()
    val withoutExcluded = if (!excludeFileName.isNullOrEmpty()) {
        candidates.filter { it.fileName != excludeFileName }.ifEmpty { candidates }
    } else {
        candidates
    }
    if (sequential) {
        if (lastFileName.isNullOrEmpty()) return withoutExcluded
        val lastIdx = withoutExcluded.indexOfFirst { it.fileName == lastFileName }
        return if (lastIdx >= 0) {
            val start = (lastIdx + 1) % withoutExcluded.size
            withoutExcluded.drop(start) + withoutExcluded.take(start)
        } else {
            withoutExcluded
        }
    }
    val preferredPool = if (withoutExcluded.size > 1 && !lastFileName.isNullOrEmpty()) {
        withoutExcluded.filter { it.fileName != lastFileName }.ifEmpty { withoutExcluded }
    } else {
        withoutExcluded
    }
    val shuffled = preferredPool.shuffled(random)
    return if (shuffled.size < withoutExcluded.size) {
        shuffled + withoutExcluded.filter { it !in shuffled }
    } else {
        shuffled
    }
}

class AutoWallpaperWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val KEY_FORCE_RUN = "force_run"
        private const val MAX_CANDIDATE_ATTEMPTS = 5
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        ensureNotificationChannel()
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle("Updating Wallpaper")
            .setContentText("Fetching next wallpaper...")
            .setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setOngoing(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID_PROGRESS, notification)
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val favoritesRepository = FavoritesRepository(applicationContext)
        val snapshot = favoritesRepository.getRotationSnapshot()
        val isManualRun = inputData.getBoolean(KEY_FORCE_RUN, false)
        if (!snapshot.enabled && !isManualRun) {
            return@withContext Result.success()
        }

        val wm = WallpaperManager.getInstance(applicationContext)
        val (targetWidth, targetHeight) =
            com.notayan.wallwidgy.wallpaper.WallpaperSetter.resolveFixedDisplaySize(applicationContext)

        val useSeparateForBoth =
            snapshot.separateScreens &&
                snapshot.target == "both" &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
        val isSequential = snapshot.order == "sequential"

        if (snapshot.mode == "folder") {
            return@withContext runFolderRotation(
                snapshot = snapshot,
                favoritesRepository = favoritesRepository,
                wm = wm,
                targetWidth = targetWidth,
                targetHeight = targetHeight,
                useSeparateForBoth = useSeparateForBoth,
                isSequential = isSequential
            )
        }

        val fresh = runCatching {
            NetworkModule.fetchIndices(
                snapshot.defaultIndexEnabled,
                snapshot.customIndices,
                snapshot.enabledCustomIndices
            )
        }.getOrNull()
        val allFetched = fresh?.wallpapers?.ifEmpty { null } ?: runCatching {
            NetworkModule.fetchIndices(
                snapshot.defaultIndexEnabled,
                snapshot.customIndices,
                snapshot.enabledCustomIndices,
                cacheControl = "only-if-cached, max-stale=2592000"
            ).wallpapers
        }.getOrDefault(emptyList())

        if (allFetched.isEmpty()) {
            favoritesRepository.setRotationLastError("Could not reach wallpaper feed")
            return@withContext retryOrFail()
        }

        try {
            if (useSeparateForBoth) {
                val homeCandidates = filterRotationCandidates(
                    wallpapers = allFetched,
                    mode = snapshot.mode,
                    rotationValue = snapshot.value,
                    favorites = snapshot.favorites
                )
                val orderedHome = orderedWallpaperCandidates(
                    candidates = homeCandidates,
                    lastFileName = snapshot.lastFile,
                    sequential = isSequential
                ).take(MAX_CANDIDATE_ATTEMPTS)
                if (orderedHome.isEmpty()) {
                    favoritesRepository.setRotationLastError(
                        if (snapshot.mode == "favorites") "No saved favorites match the current feed"
                        else "No matching home wallpapers found"
                    )
                    return@withContext Result.failure()
                }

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
                if (lockCandidates.isEmpty()) {
                    favoritesRepository.setRotationLastError("No matching lock screen wallpapers found")
                    return@withContext Result.failure()
                }

                var chosenHome: Wallpaper? = null
                var homeBmp: Bitmap? = null
                for (candidate in orderedHome) {
                    val bmp = fetchBitmap(candidate.mainUrl, targetWidth, targetHeight)
                    if (bmp != null) {
                        chosenHome = candidate
                        homeBmp = bmp
                        break
                    }
                }

                val orderedLock = orderedWallpaperCandidates(
                    candidates = lockCandidates,
                    lastFileName = snapshot.lastLockFile,
                    excludeFileName = chosenHome?.fileName,
                    sequential = isSequential
                ).take(MAX_CANDIDATE_ATTEMPTS)
                var chosenLock: Wallpaper? = null
                var lockBmp: Bitmap? = null
                for (candidate in orderedLock) {
                    val bmp = fetchBitmap(candidate.mainUrl, targetWidth, targetHeight)
                    if (bmp != null) {
                        chosenLock = candidate
                        lockBmp = bmp
                        break
                    }
                }

                if (chosenHome != null && homeBmp != null && chosenLock != null && lockBmp != null) {
                    com.notayan.wallwidgy.wallpaper.WallpaperSetter.applyFixedWallpaper(
                        applicationContext,
                        homeBmp,
                        WallpaperManager.FLAG_SYSTEM,
                        wm
                    )
                    com.notayan.wallwidgy.wallpaper.WallpaperSetter.applyFixedWallpaper(
                        applicationContext,
                        lockBmp,
                        WallpaperManager.FLAG_LOCK,
                        wm
                    )
                    favoritesRepository.setRotationLastTime(
                        System.currentTimeMillis(),
                        fileName = chosenHome.fileName,
                        lockFileName = chosenLock.fileName
                    )
                    if (snapshot.showNotification) {
                        val homeTitle = chosenHome.data?.title ?: chosenHome.fileName
                        val lockTitle = chosenLock.data?.title ?: chosenLock.fileName
                        showNotification("Home: $homeTitle • Lock: $lockTitle")
                    }
                    return@withContext Result.success()
                }
                favoritesRepository.setRotationLastError("Could not download wallpaper image")
                return@withContext retryOrFail()
            }

            val candidates = filterRotationCandidates(
                wallpapers = allFetched,
                mode = snapshot.mode,
                rotationValue = snapshot.value,
                favorites = snapshot.favorites
            )
            val ordered = orderedWallpaperCandidates(
                candidates = candidates,
                lastFileName = snapshot.lastFile,
                sequential = isSequential
            ).take(MAX_CANDIDATE_ATTEMPTS)
            if (ordered.isEmpty()) {
                favoritesRepository.setRotationLastError(
                    if (snapshot.mode == "favorites") "No saved favorites match the current feed"
                    else "No matching wallpapers found"
                )
                return@withContext Result.failure()
            }

            for (selectedWp in ordered) {
                val bmp = fetchBitmap(selectedWp.mainUrl, targetWidth, targetHeight) ?: continue
                val flags = targetFlagsFor(snapshot.target)
                com.notayan.wallwidgy.wallpaper.WallpaperSetter.applyFixedWallpaper(
                    applicationContext,
                    bmp,
                    flags,
                    wm
                )
                favoritesRepository.setRotationLastTime(
                    System.currentTimeMillis(),
                    selectedWp.fileName
                )
                if (snapshot.showNotification) {
                    showNotification(selectedWp.data?.title ?: selectedWp.fileName)
                }
                return@withContext Result.success()
            }
            favoritesRepository.setRotationLastError("Could not download wallpaper image")
            return@withContext retryOrFail()
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            if (t is VirtualMachineError && t !is OutOfMemoryError) throw t
            com.notayan.wallwidgy.diagnostics.CrashReporter.recordNonFatal(
                "AutoWallpaperWorker",
                t,
                "Online wallpaper rotation failed"
            )
            favoritesRepository.setRotationLastError(t.message ?: "Wallpaper rotation failed")
            return@withContext retryOrFail()
        }
    }

    private suspend fun runFolderRotation(
        snapshot: com.notayan.wallwidgy.repository.RotationSnapshot,
        favoritesRepository: FavoritesRepository,
        wm: WallpaperManager,
        targetWidth: Int,
        targetHeight: Int,
        useSeparateForBoth: Boolean,
        isSequential: Boolean
    ): Result {
        val homeFolder = snapshot.folderUri
        if (homeFolder.isBlank()) {
            favoritesRepository.setRotationLastError("No folder selected")
            return Result.failure()
        }
        if (!hasPersistedFolderPermission(applicationContext, homeFolder)) {
            favoritesRepository.setRotationLastError("Folder access expired — re-select folder")
            return Result.failure()
        }

        val homeEntries = listFolderImages(applicationContext, homeFolder)
        if (homeEntries.isEmpty()) {
            favoritesRepository.setRotationLastError("No supported images found in selected folder")
            return Result.failure()
        }

        return try {
            if (useSeparateForBoth) {
                val orderedHome = orderedFolderImages(
                    entries = homeEntries,
                    lastUri = snapshot.lastFile,
                    sequential = isSequential
                ).take(MAX_CANDIDATE_ATTEMPTS)

                val lockFolder = snapshot.lockFolderUri.ifBlank { homeFolder }
                val lockEntries = if (lockFolder == homeFolder) {
                    homeEntries
                } else {
                    listFolderImages(applicationContext, lockFolder).ifEmpty { homeEntries }
                }

                var homeEntry: FolderImageEntry? = null
                var homeBmp: Bitmap? = null
                for (candidate in orderedHome) {
                    val bmp = decodeScaledBitmapFromUri(applicationContext, candidate.uriString, targetWidth, targetHeight)
                    if (bmp != null) {
                        homeEntry = candidate
                        homeBmp = bmp
                        break
                    }
                }

                val orderedLock = orderedFolderImages(
                    entries = lockEntries,
                    lastUri = snapshot.lastLockFile,
                    sequential = isSequential,
                    excludeUri = homeEntry?.uriString
                ).take(MAX_CANDIDATE_ATTEMPTS)
                var lockEntry: FolderImageEntry? = null
                var lockBmp: Bitmap? = null
                for (candidate in orderedLock) {
                    val bmp = decodeScaledBitmapFromUri(applicationContext, candidate.uriString, targetWidth, targetHeight)
                    if (bmp != null) {
                        lockEntry = candidate
                        lockBmp = bmp
                        break
                    }
                }

                if (homeEntry != null && homeBmp != null && lockEntry != null && lockBmp != null) {
                    com.notayan.wallwidgy.wallpaper.WallpaperSetter.applyFixedWallpaper(
                        applicationContext,
                        homeBmp,
                        WallpaperManager.FLAG_SYSTEM,
                        wm
                    )
                    com.notayan.wallwidgy.wallpaper.WallpaperSetter.applyFixedWallpaper(
                        applicationContext,
                        lockBmp,
                        WallpaperManager.FLAG_LOCK,
                        wm
                    )
                    favoritesRepository.setRotationLastTime(
                        System.currentTimeMillis(),
                        fileName = homeEntry.uriString,
                        lockFileName = lockEntry.uriString
                    )
                    if (snapshot.showNotification) {
                        showNotification("Home: ${homeEntry.displayName} • Lock: ${lockEntry.displayName}")
                    }
                    return Result.success()
                }
                favoritesRepository.setRotationLastError("Could not load images from selected folder")
                return retryOrFail()
            }

            val ordered = orderedFolderImages(
                entries = homeEntries,
                lastUri = snapshot.lastFile,
                sequential = isSequential
            ).take(MAX_CANDIDATE_ATTEMPTS)
            for (selected in ordered) {
                val bmp = decodeScaledBitmapFromUri(applicationContext, selected.uriString, targetWidth, targetHeight)
                    ?: continue
                val flags = targetFlagsFor(snapshot.target)
                com.notayan.wallwidgy.wallpaper.WallpaperSetter.applyFixedWallpaper(
                    applicationContext,
                    bmp,
                    flags,
                    wm
                )
                favoritesRepository.setRotationLastTime(
                    System.currentTimeMillis(),
                    selected.uriString
                )
                if (snapshot.showNotification) {
                    showNotification(selected.displayName)
                }
                return Result.success()
            }
            favoritesRepository.setRotationLastError("Could not decode image from selected folder")
            return retryOrFail()
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            if (t is VirtualMachineError && t !is OutOfMemoryError) throw t
            com.notayan.wallwidgy.diagnostics.CrashReporter.recordNonFatal(
                "AutoWallpaperWorker",
                t,
                "Folder wallpaper rotation failed"
            )
            favoritesRepository.setRotationLastError(t.message ?: "Folder wallpaper rotation failed")
            return retryOrFail()
        }
    }

    private fun targetFlagsFor(target: String): Int = when (target) {
        "home" -> WallpaperManager.FLAG_SYSTEM
        "lock" -> WallpaperManager.FLAG_LOCK
        else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
    }

    private suspend fun fetchBitmap(url: String, targetWidth: Int, targetHeight: Int): Bitmap? {
        val req = ImageRequest.Builder(applicationContext)
            .data(url)
            .size(targetWidth, targetHeight)
            .scale(Scale.FILL)
            .precision(coil.size.Precision.INEXACT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
        val res = applicationContext.imageLoader.execute(req)
        return when (res) {
            is SuccessResult -> (res.drawable as? BitmapDrawable)?.bitmap
            is ErrorResult -> {
                com.notayan.wallwidgy.diagnostics.CrashReporter.recordNonFatal(
                    "AutoWallpaperWorker",
                    res.throwable,
                    "Failed to fetch rotation image: $url"
                )
                null
            }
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
