package com.notayan.wallwidgy.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import coil.size.Scale
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.cacheUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.util.PriorityQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class DeviceWallpaperScreen {
    HOME,
    LOCK
}

data class WallpaperMatch(
    val wallpaper: Wallpaper,
    val similarity: Float
)

data class DeviceWallpaperMatchResult(
    val homeReadable: Boolean,
    val lockReadable: Boolean,
    val homeMatch: WallpaperMatch? = null,
    val lockMatch: WallpaperMatch? = null
)

data class SingleScreenMatchResult(
    val readable: Boolean,
    val wallpaperId: Int,
    val resolvedToHome: Boolean = false,
    val match: WallpaperMatch? = null,
    val topMatches: List<WallpaperMatch> = emptyList()
)

data class VisualSearchResult(
    val preview: Bitmap?,
    val bestMatch: WallpaperMatch?,
    val rankedMatches: List<WallpaperMatch>
)

/**
 * Compact aspect-matched signature for a single device screen wallpaper.
 * Combines:
 *  - 16x16 RGB spatial grid (captures color layout & gradients)
 *  - 16x16 zero-mean normalized luminance vector (NCC; immune to lockscreen dimming/brightness)
 *  - 9x8 grayscale dHash (captures structural edges)
 */
private class VisualSignature(
    val aspect: Float,
    val rgbGrid: IntArray,         // 16*16*3 in 0..255
    val normLuma: FloatArray,      // 16*16 unit-normalized zero-mean luma
    val dHash: Long,
    val avgR: Int,
    val avgG: Int,
    val avgB: Int
)

/**
 * Position- and crop-tolerant perceptual descriptor designed for finding visually
 * similar wallpapers even when the query image is NOT in the Wallwidgy catalog.
 * Combines:
 *  - Hue/Sat/Val color distribution (24 chromatic + 4 neutral bins, Bhattacharyya)
 *  - 3-band horizontal composition (sky / mid / ground perceptual RGB + luma)
 *  - Sobel texture busyness, 4-bin edge orientation, contrast, & dark-pixel ratio
 *  - Horizontal-mirror-aware normalized luminance correlation (16x16 NCC)
 */
private class VibeSignature(
    val colorHist: FloatArray,     // 28-bin normalized distribution (sum = 1)
    val bandRgb: FloatArray,       // 3 bands * 3 channels (0..255)
    val bandLuma: FloatArray,      // 3 bands (0..1)
    val bandSat: FloatArray,       // 3 bands (0..1)
    val edgeHist: FloatArray,      // 4-bin orientation hist (H, V, diag1, diag2)
    val busyness: Float,           // 0..1 normalized mean gradient magnitude
    val darkFraction: Float,       // 0..1 fraction of deep dark pixels (AMOLED cue)
    val contrast: Float,           // 0..1 normalized luma stddev
    val avgR: Int,
    val avgG: Int,
    val avgB: Int,
    val avgLuma: Float,            // 0..1
    val avgSat: Float,             // 0..1
    val normLuma: FloatArray,      // 16x16 unit-normalized zero-mean luma
    val dominantColors: Set<String>
)

object WallpaperMatcher {
    private const val GRID_SIZE = 16
    private const val VIBE_GRID = 32
    private const val HASH_W = 9
    private const val HASH_H = 8
    private const val MIN_MATCH_THRESHOLD = 0.68f
    private const val EARLY_EXIT_THRESHOLD = 0.985f
    private const val MAX_VIBE_CANDIDATES = 480

    /**
     * Returns the system wallpaper ID for [screen] on API 24+, or -1 if unavailable.
     * For [DeviceWallpaperScreen.LOCK], when the OS shares the home wallpaper (id == -1),
     * this returns -1 so callers can check [isLockSameAsHome].
     */
    fun getWallpaperId(context: Context, screen: DeviceWallpaperScreen): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return -1
        val wm = WallpaperManager.getInstance(context.applicationContext)
        val flag = if (screen == DeviceWallpaperScreen.LOCK) {
            WallpaperManager.FLAG_LOCK
        } else {
            WallpaperManager.FLAG_SYSTEM
        }
        return runCatching { wm.getWallpaperId(flag) }.getOrDefault(-1)
    }

    fun isLockSameAsHome(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return true
        val wm = WallpaperManager.getInstance(context.applicationContext)
        return runCatching { wm.getWallpaperId(WallpaperManager.FLAG_LOCK) == -1 }.getOrDefault(false)
    }

    suspend fun loadDeviceWallpaperPreview(
        context: Context,
        screen: DeviceWallpaperScreen,
        maxSide: Int = 240
    ): Bitmap? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val loaded = loadSingleDeviceWallpaper(appContext, screen, maxSide)
        loaded.bitmap
    }

    suspend fun matchSingleScreen(
        context: Context,
        screen: DeviceWallpaperScreen,
        catalog: List<Wallpaper>,
        favoriteKeys: Set<String> = emptySet(),
        topK: Int = 36,
        minMatchThreshold: Float = MIN_MATCH_THRESHOLD,
        onProgress: (checked: Int, total: Int) -> Unit = { _, _ -> }
    ): SingleScreenMatchResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val loaded = loadSingleDeviceWallpaper(appContext, screen, 320)
        val targetBmp = loaded.bitmap
            ?: return@withContext SingleScreenMatchResult(
                readable = false,
                wallpaperId = loaded.wallpaperId,
                resolvedToHome = loaded.resolvedToHome
            )

        val ranked = rankBitmapAgainstCatalog(
            appContext = appContext,
            targetBmp = targetBmp,
            catalog = catalog,
            favoriteKeys = favoriteKeys,
            topK = topK,
            exactMode = true,
            onProgress = onProgress
        )
        targetBmp.recycle()

        val best = ranked.firstOrNull()
        SingleScreenMatchResult(
            readable = true,
            wallpaperId = loaded.wallpaperId,
            resolvedToHome = loaded.resolvedToHome,
            match = best?.takeIf { it.similarity >= minMatchThreshold },
            topMatches = ranked
        )
    }

    /**
     * Decodes a user-selected or shared image URI into a bounded JPEG inside cacheDir
     * so temporary ContentResolver permissions never expire during navigation.
     */
    suspend fun cacheImageUriForMatching(
        context: Context,
        uri: Uri,
        maxSide: Int = 640
    ): String? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val bmp = decodeScaledFromUri(appContext, uri, maxSide) ?: return@withContext null
        runCatching {
            val outFile = File(appContext.cacheDir, "match_source_image.jpg")
            FileOutputStream(outFile).use { stream ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, stream)
            }
            bmp.recycle()
            outFile.absolutePath
        }.getOrElse {
            bmp.recycle()
            null
        }
    }

    suspend fun loadCachedMatchBitmap(
        filePath: String,
        maxSide: Int = 400
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, bounds)
            val outW = bounds.outWidth
            val outH = bounds.outHeight
            if (outW <= 0 || outH <= 0) return@runCatching null
            var sample = 1
            while (max(outW / sample, outH / sample) > maxSide * 2) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(filePath, opts)
        }.getOrNull()
    }

    suspend fun loadResizedJpegBytes(
        filePath: String,
        maxSide: Int = 512,
        quality: Int = 82
    ): ByteArray? = withContext(Dispatchers.IO) {
        val raw = loadCachedMatchBitmap(filePath, maxSide) ?: return@withContext null
        val bytes = bitmapToJpegBytesInternal(raw, maxSide, quality)
        raw.recycle()
        bytes
    }

    suspend fun bitmapToJpegBytes(
        bitmap: Bitmap,
        maxSide: Int = 512,
        quality: Int = 82
    ): ByteArray? = withContext(Dispatchers.IO) {
        bitmapToJpegBytesInternal(bitmap, maxSide, quality)
    }

    private fun bitmapToJpegBytesInternal(
        raw: Bitmap,
        maxSide: Int,
        quality: Int
    ): ByteArray? = runCatching {
        if (raw.isRecycled) return@runCatching null
        val maxDim = max(raw.width, raw.height)
        val scaled = if (maxDim <= maxSide) raw else {
            val scale = maxSide.toFloat() / maxDim.toFloat()
            Bitmap.createScaledBitmap(
                raw,
                max(1, (raw.width * scale).toInt()),
                max(1, (raw.height * scale).toInt()),
                true
            )
        }
        val out = java.io.ByteArrayOutputStream(32 * 1024)
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (scaled !== raw) scaled.recycle()
        out.toByteArray()
    }.getOrNull()

    /**
     * Ranks catalog wallpapers by visual similarity to an arbitrary image file
     * (uploaded from gallery or shared into Wallwidgy). Never rejects with a hard cutoff.
     */
    suspend fun findSimilarToCachedImage(
        context: Context,
        filePath: String,
        catalog: List<Wallpaper>,
        favoriteKeys: Set<String> = emptySet(),
        topK: Int = 42,
        onProgress: (checked: Int, total: Int) -> Unit = { _, _ -> }
    ): VisualSearchResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val targetBmp = loadCachedMatchBitmap(filePath, 320)
            ?: return@withContext VisualSearchResult(preview = null, bestMatch = null, rankedMatches = emptyList())

        val preview = loadCachedMatchBitmap(filePath, 480)
        val ranked = rankBitmapAgainstCatalog(
            appContext = appContext,
            targetBmp = targetBmp,
            catalog = catalog,
            favoriteKeys = favoriteKeys,
            topK = topK,
            exactMode = false,
            onProgress = onProgress
        )
        targetBmp.recycle()

        VisualSearchResult(
            preview = preview,
            bestMatch = ranked.firstOrNull(),
            rankedMatches = ranked
        )
    }

    private suspend fun rankBitmapAgainstCatalog(
        appContext: Context,
        targetBmp: Bitmap,
        catalog: List<Wallpaper>,
        favoriteKeys: Set<String>,
        topK: Int,
        exactMode: Boolean,
        onProgress: (checked: Int, total: Int) -> Unit
    ): List<WallpaperMatch> {
        if (catalog.isEmpty()) return emptyList()
        val aspect = targetBmp.width.toFloat() / max(1, targetBmp.height).toFloat()
        val targetExact = computeSignature(targetBmp, aspect)
        val targetVibe = computeVibeSignature(targetBmp)

        val orderedCatalog = if (exactMode) {
            catalog.sortedWith(
                compareByDescending<Wallpaper> { it.fileName in favoriteKeys }
                    .thenBy { wp -> colorHintDistance(wp, targetExact.avgR, targetExact.avgG, targetExact.avgB) }
            )
        } else {
            // Pre-rank by palette names, dark/bright tone, and saturation cues from index.json
            val preScored = catalog.sortedByDescending { wp ->
                metadataAffinityScore(wp, targetVibe) + if (wp.fileName in favoriteKeys) 0.08f else 0f
            }
            if (preScored.size <= MAX_VIBE_CANDIDATES) {
                preScored
            } else {
                // Keep top palette/tone matches + a small strided slice for surprise style matches
                val head = preScored.take(MAX_VIBE_CANDIDATES - 60)
                val tail = preScored.drop(MAX_VIBE_CANDIDATES - 60)
                val step = max(1, tail.size / 60)
                val sampled = tail.filterIndexed { idx, _ -> idx % step == 0 }.take(60)
                head + sampled
            }
        }

        val total = orderedCatalog.size
        val queueLock = Any()
        val topQueue = PriorityQueue<WallpaperMatch>(topK.coerceAtLeast(1), compareBy { it.similarity })
        val done = AtomicBoolean(false)
        val checked = AtomicInteger(0)
        val semaphore = Semaphore(12)

        coroutineScope {
            orderedCatalog.map { wp ->
                async(Dispatchers.IO) {
                    if (done.get()) return@async
                    semaphore.withPermit {
                        if (done.get()) return@withPermit
                        val candidateBmp = loadCandidateBitmap(appContext, wp.cacheUrl)
                        if (candidateBmp != null) {
                            val score = if (exactMode) {
                                val candExact = computeSignature(candidateBmp, targetExact.aspect)
                                val exactScore = computeSimilarity(targetExact, candExact)
                                if (exactScore >= EARLY_EXIT_THRESHOLD) {
                                    done.set(true)
                                }
                                exactScore
                            } else {
                                val candVibe = computeVibeSignature(candidateBmp)
                                val vibeScore = computeVibeSimilarity(targetVibe, candVibe)
                                val metaBoost = metadataAffinityScore(wp, targetVibe).coerceIn(0f, 1f)
                                // Also check exact similarity so if the photo IS in Wallwidgy it jumps straight to #1
                                val candExact = computeSignature(candidateBmp, targetExact.aspect)
                                val exactScore = computeSimilarity(targetExact, candExact)
                                val combined = if (exactScore >= 0.86f) {
                                    exactScore
                                } else {
                                    (vibeScore * 0.86f + metaBoost * 0.14f).coerceIn(0f, 0.99f)
                                }
                                combined
                            }

                            synchronized(queueLock) {
                                if (topQueue.size < topK) {
                                    topQueue.add(WallpaperMatch(wp, score))
                                } else if (score > (topQueue.peek()?.similarity ?: -1f)) {
                                    topQueue.poll()
                                    topQueue.add(WallpaperMatch(wp, score))
                                }
                            }
                            candidateBmp.recycle()
                        }
                        val doneCount = checked.incrementAndGet()
                        if (doneCount == 1 || doneCount % 8 == 0 || doneCount == total) {
                            onProgress(doneCount, total)
                        }
                    }
                }
            }.awaitAll()
        }

        return synchronized(queueLock) {
            topQueue.toList().sortedByDescending { it.similarity }
        }
    }

    private fun computeVibeSignature(source: Bitmap): VibeSignature {
        // 1. 32x32 map for palette histogram, 3-band composition, and Sobel texture/edges
        val bmp32 = Bitmap.createScaledBitmap(source, VIBE_GRID, VIBE_GRID, true)
        val px = IntArray(VIBE_GRID * VIBE_GRID)
        bmp32.getPixels(px, 0, VIBE_GRID, 0, 0, VIBE_GRID, VIBE_GRID)
        if (bmp32 !== source) bmp32.recycle()

        val colorHist = FloatArray(28) // 0..11 vivid hues, 12..23 muted hues, 24..27 neutral luma
        val bandRgb = FloatArray(9)
        val bandLuma = FloatArray(3)
        val bandSat = FloatArray(3)
        val bandCount = IntArray(3)
        val lumaMap = FloatArray(VIBE_GRID * VIBE_GRID)
        val hsv = FloatArray(3)

        var sumR = 0.0
        var sumG = 0.0
        var sumB = 0.0
        var sumL = 0.0
        var sumL2 = 0.0
        var sumSat = 0.0
        var darkPixels = 0
        var colorWeightTotal = 0f

        for (y in 0 until VIBE_GRID) {
            val band = ((y * 3) / VIBE_GRID).coerceIn(0, 2)
            for (x in 0 until VIBE_GRID) {
                val i = y * VIBE_GRID + x
                val c = px[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                Color.RGBToHSV(r, g, b, hsv)
                val hue = hsv[0] // 0..360
                val sat = hsv[1] // 0..1
                val valF = hsv[2] // 0..1
                val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                lumaMap[i] = luma

                sumR += r
                sumG += g
                sumB += b
                sumL += luma
                sumL2 += luma * luma
                sumSat += sat
                if (luma < 0.10f) darkPixels++

                bandRgb[band * 3] += r
                bandRgb[band * 3 + 1] += g
                bandRgb[band * 3 + 2] += b
                bandLuma[band] += luma
                bandSat[band] += sat
                bandCount[band]++

                // Accent-boosted histogram: chromatic pixels count more so neon accents on black still register!
                when {
                    sat < 0.16f || valF < 0.08f -> {
                        val nBin = 24 + (luma * 4f).toInt().coerceIn(0, 3)
                        colorHist[nBin] += 1f
                        colorWeightTotal += 1f
                    }
                    sat >= 0.48f -> {
                        val hBin = (hue / 30f).toInt().coerceIn(0, 11)
                        val w = 1.6f + sat * 1.4f
                        colorHist[hBin] += w
                        colorWeightTotal += w
                    }
                    else -> {
                        val hBin = 12 + (hue / 30f).toInt().coerceIn(0, 11)
                        val w = 1.1f + sat * 0.6f
                        colorHist[hBin] += w
                        colorWeightTotal += w
                    }
                }
            }
        }

        val count = (VIBE_GRID * VIBE_GRID).toFloat()
        if (colorWeightTotal > 0f) {
            for (i in colorHist.indices) colorHist[i] /= colorWeightTotal
        }
        for (b in 0 until 3) {
            val n = max(1, bandCount[b]).toFloat()
            bandRgb[b * 3] /= n
            bandRgb[b * 3 + 1] /= n
            bandRgb[b * 3 + 2] /= n
            bandLuma[b] /= n
            bandSat[b] /= n
        }

        val avgLuma = (sumL / count).toFloat()
        val variance = (sumL2 / count - avgLuma * avgLuma).coerceAtLeast(0.0)
        val contrast = (sqrt(variance).toFloat() * 2.5f).coerceIn(0f, 1f)
        val avgR = (sumR / count).toInt()
        val avgG = (sumG / count).toInt()
        val avgB = (sumB / count).toInt()

        // 2. Sobel edge busyness + 4-bin orientation histogram
        val edgeHist = FloatArray(4)
        var magSum = 0f
        var magTotal = 0f
        for (y in 1 until VIBE_GRID - 1) {
            for (x in 1 until VIBE_GRID - 1) {
                val tl = lumaMap[(y - 1) * VIBE_GRID + (x - 1)]
                val tc = lumaMap[(y - 1) * VIBE_GRID + x]
                val tr = lumaMap[(y - 1) * VIBE_GRID + (x + 1)]
                val ml = lumaMap[y * VIBE_GRID + (x - 1)]
                val mr = lumaMap[y * VIBE_GRID + (x + 1)]
                val bl = lumaMap[(y + 1) * VIBE_GRID + (x - 1)]
                val bc = lumaMap[(y + 1) * VIBE_GRID + x]
                val br = lumaMap[(y + 1) * VIBE_GRID + (x + 1)]

                val gx = -tl + tr - 2f * ml + 2f * mr - bl + br
                val gy = -tl - 2f * tc - tr + bl + 2f * bc + br
                val mag = sqrt(gx * gx + gy * gy)
                magSum += mag
                if (mag > 0.12f) {
                    val deg = (kotlin.math.atan2(gy.toDouble(), gx.toDouble()) * 180.0 / Math.PI + 180.0) % 180.0
                    val bin = ((deg + 22.5) / 45.0).toInt() % 4
                    edgeHist[bin] += mag
                    magTotal += mag
                }
            }
        }
        val innerCount = ((VIBE_GRID - 2) * (VIBE_GRID - 2)).toFloat()
        val busyness = ((magSum / innerCount) * 1.4f).coerceIn(0f, 1f)
        if (magTotal > 0f) {
            for (i in edgeHist.indices) edgeHist[i] /= magTotal
        } else {
            edgeHist.fill(0.25f)
        }

        // 3. 16x16 zero-mean luminance vector (for mirror-aware composition correlation)
        val bmp16 = Bitmap.createScaledBitmap(source, GRID_SIZE, GRID_SIZE, true)
        val px16 = IntArray(GRID_SIZE * GRID_SIZE)
        bmp16.getPixels(px16, 0, GRID_SIZE, 0, 0, GRID_SIZE, GRID_SIZE)
        if (bmp16 !== source) bmp16.recycle()
        val normLuma = FloatArray(GRID_SIZE * GRID_SIZE)
        var mean16 = 0f
        for (i in px16.indices) {
            val l = lumaInt(px16[i]).toFloat()
            normLuma[i] = l
            mean16 += l
        }
        mean16 /= px16.size
        var energy16 = 0f
        for (i in normLuma.indices) {
            val v = normLuma[i] - mean16
            normLuma[i] = v
            energy16 += v * v
        }
        val invNorm = if (energy16 > 1f) 1f / sqrt(energy16) else 0f
        for (i in normLuma.indices) normLuma[i] *= invNorm

        // 4. Derive top dominant English color names for metadata alignment
        val dominantColors = extractDominantColorNames(colorHist, avgLuma, darkPixels / count)

        return VibeSignature(
            colorHist = colorHist,
            bandRgb = bandRgb,
            bandLuma = bandLuma,
            bandSat = bandSat,
            edgeHist = edgeHist,
            busyness = busyness,
            darkFraction = (darkPixels / count).coerceIn(0f, 1f),
            contrast = contrast,
            avgR = avgR,
            avgG = avgG,
            avgB = avgB,
            avgLuma = avgLuma,
            avgSat = (sumSat / count).toFloat(),
            normLuma = normLuma,
            dominantColors = dominantColors
        )
    }

    private fun extractDominantColorNames(
        hist: FloatArray,
        avgLuma: Float,
        darkFraction: Float
    ): Set<String> {
        val hueNames = arrayOf(
            "red", "orange", "yellow", "lime", "green", "emerald",
            "cyan", "blue", "blue", "violet", "purple", "pink"
        )
        val out = LinkedHashSet<String>(5)
        if (darkFraction > 0.50f || avgLuma < 0.22f) out.add("black")
        if (avgLuma > 0.78f) out.add("white")

        val rankedBins = (0 until 24)
            .map { bin -> bin to hist[bin] }
            .filter { it.second >= 0.055f }
            .sortedByDescending { it.second }
        for ((bin, _) in rankedBins) {
            val name = hueNames[bin % 12]
            out.add(name)
            if (out.size >= 4) break
        }
        if (out.isEmpty()) {
            out.add(if (avgLuma < 0.45f) "gray" else "white")
        }
        return out
    }

    private fun metadataAffinityScore(wp: Wallpaper, vibe: VibeSignature): Float {
        val meta = wp.data ?: return 0.25f
        var score = 0f
        var checks = 0f

        val wpColors = buildSet {
            meta.primaryColors?.forEach { add(it.trim().lowercase()) }
            meta.secondaryColors?.forEach { add(it.trim().lowercase()) }
        }
        if (wpColors.isNotEmpty() && vibe.dominantColors.isNotEmpty()) {
            checks += 1f
            var overlap = 0f
            for (c in vibe.dominantColors) {
                if (c in wpColors) {
                    overlap += 1f
                } else {
                    // Close family credit (e.g. cyan ↔ teal/azure/blue, purple ↔ violet/lavender)
                    val family = COLOR_FAMILIES[c]
                    if (family != null && wpColors.any { it in family }) overlap += 0.55f
                }
            }
            score += (overlap / min(2.2f, vibe.dominantColors.size.toFloat())).coerceIn(0f, 1f)
        }

        // Mood / lighting dark-vs-bright alignment
        val textBlob = buildString {
            meta.mood?.let { append(it.lowercase()).append(' ') }
            meta.lighting?.let { append(it.lowercase()).append(' ') }
            meta.colorPalette?.let { append(it.lowercase()).append(' ') }
            append(wp.category.lowercase())
        }
        if (textBlob.isNotBlank()) {
            checks += 0.5f
            val wpIsDark = textBlob.contains("dark") || textBlob.contains("night") ||
                textBlob.contains("amoled") || textBlob.contains("moody") ||
                textBlob.contains("neon") || textBlob.contains("shadow")
            val wpIsBright = textBlob.contains("bright") || textBlob.contains("day") ||
                textBlob.contains("sun") || textBlob.contains("pastel") ||
                textBlob.contains("airy") || textBlob.contains("light")
            val qIsDark = vibe.avgLuma < 0.36f || vibe.darkFraction > 0.40f
            val qIsBright = vibe.avgLuma > 0.62f
            val toneMatch = when {
                qIsDark && wpIsDark -> 1f
                qIsBright && wpIsBright -> 1f
                qIsDark && wpIsBright -> 0f
                qIsBright && wpIsDark -> 0f
                else -> 0.55f
            }
            score += toneMatch * 0.5f
        }

        return if (checks > 0f) (score / checks).coerceIn(0f, 1f) else 0.3f
    }

    private val COLOR_FAMILIES = mapOf(
        "red" to setOf("crimson", "maroon", "coral", "pink", "rose"),
        "orange" to setOf("peach", "amber", "gold", "yellow", "coral", "brown"),
        "yellow" to setOf("gold", "amber", "cream", "beige", "orange"),
        "green" to setOf("emerald", "forest", "lime", "olive", "sage", "teal"),
        "emerald" to setOf("green", "teal", "forest"),
        "lime" to setOf("green", "yellow"),
        "cyan" to setOf("teal", "azure", "blue", "aqua", "turquoise"),
        "blue" to setOf("azure", "navy", "cyan", "indigo", "cobalt", "teal"),
        "violet" to setOf("purple", "lavender", "indigo", "magenta"),
        "purple" to setOf("violet", "lavender", "magenta", "pink", "indigo"),
        "pink" to setOf("magenta", "rose", "coral", "lavender", "peach", "purple"),
        "black" to setOf("charcoal", "navy", "dark"),
        "white" to setOf("cream", "silver", "beige", "gray", "grey"),
        "gray" to setOf("grey", "silver", "charcoal")
    )

    private fun computeVibeSimilarity(a: VibeSignature, b: VibeSignature): Float {
        // 1. Bhattacharyya similarity over 28-bin accent-boosted HSV + neutral histogram (35%)
        var bhatt = 0.0
        for (i in a.colorHist.indices) {
            bhatt += sqrt((a.colorHist[i] * b.colorHist[i]).toDouble())
        }
        val colorSim = bhatt.toFloat().coerceIn(0f, 1f)

        // 2. 3-band horizontal composition (sky / mid / ground) using redmean perceptual distance (20%)
        var bandDistSum = 0f
        var lumaDiffSum = 0f
        var satDiffSum = 0f
        for (band in 0 until 3) {
            val r1 = a.bandRgb[band * 3]
            val g1 = a.bandRgb[band * 3 + 1]
            val b1 = a.bandRgb[band * 3 + 2]
            val r2 = b.bandRgb[band * 3]
            val g2 = b.bandRgb[band * 3 + 1]
            val b2 = b.bandRgb[band * 3 + 2]
            val rMean = (r1 + r2) * 0.5f
            val dr = r1 - r2
            val dg = g1 - g2
            val db = b1 - b2
            val d = sqrt((2f + rMean / 256f) * dr * dr + 4f * dg * dg + (2f + (255f - rMean) / 256f) * db * db)
            bandDistSum += (d / 765f).coerceIn(0f, 1f)
            lumaDiffSum += abs(a.bandLuma[band] - b.bandLuma[band])
            satDiffSum += abs(a.bandSat[band] - b.bandSat[band])
        }
        val bandSim = (1f - (bandDistSum / 3f) * 0.65f - (lumaDiffSum / 3f) * 0.25f - (satDiffSum / 3f) * 0.10f)
            .coerceIn(0f, 1f)

        // 3. Edge orientation + visual busyness + dark-ratio + contrast (15%)
        var edgeBhatt = 0.0
        for (i in 0 until 4) {
            edgeBhatt += sqrt((a.edgeHist[i] * b.edgeHist[i]).toDouble())
        }
        val busySim = 1f - abs(a.busyness - b.busyness)
        val darkSim = 1f - abs(a.darkFraction - b.darkFraction)
        val contrastSim = 1f - abs(a.contrast - b.contrast)
        val textureSim = (edgeBhatt.toFloat() * 0.40f + busySim * 0.30f + darkSim * 0.20f + contrastSim * 0.10f)
            .coerceIn(0f, 1f)

        // 4. Mirror-aware 16x16 zero-mean luminance NCC (15%)
        var dotNormal = 0f
        var dotMirror = 0f
        for (y in 0 until GRID_SIZE) {
            val row = y * GRID_SIZE
            for (x in 0 until GRID_SIZE) {
                val av = a.normLuma[row + x]
                dotNormal += av * b.normLuma[row + x]
                dotMirror += av * b.normLuma[row + (GRID_SIZE - 1 - x)]
            }
        }
        val nccBest = max(dotNormal, dotMirror)
        val structSim = ((nccBest + 1f) * 0.5f).coerceIn(0f, 1f)

        // 5. Global tone/saturation mood agreement (15%)
        val toneSim = (1f - abs(a.avgLuma - b.avgLuma) * 0.70f - abs(a.avgSat - b.avgSat) * 0.30f)
            .coerceIn(0f, 1f)

        return (colorSim * 0.35f + bandSim * 0.20f + textureSim * 0.15f + structSim * 0.15f + toneSim * 0.15f)
            .coerceIn(0f, 1f)
    }

    private fun decodeScaledFromUri(appContext: Context, uri: Uri, maxSide: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val outW = bounds.outWidth
            val outH = bounds.outHeight
            if (outW <= 0 || outH <= 0) return@runCatching null

            var sample = 1
            while (max(outW / sample, outH / sample) > maxSide * 2) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@runCatching null

            val maxDim = max(raw.width, raw.height)
            if (maxDim <= maxSide) raw else {
                val scale = maxSide.toFloat() / maxDim.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    max(1, (raw.width * scale).toInt()),
                    max(1, (raw.height * scale).toInt()),
                    true
                )
                if (scaled !== raw) raw.recycle()
                scaled
            }
        }.getOrNull()
    }

    private data class SingleLoadedWallpaper(
        val bitmap: Bitmap?,
        val wallpaperId: Int,
        val resolvedToHome: Boolean
    )

    private fun loadSingleDeviceWallpaper(
        appContext: Context,
        screen: DeviceWallpaperScreen,
        maxSide: Int
    ): SingleLoadedWallpaper {
        val wm = WallpaperManager.getInstance(appContext)
        val lockSameAsHome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { wm.getWallpaperId(WallpaperManager.FLAG_LOCK) == -1 }.getOrDefault(false)
        } else true

        val effectiveLock = screen == DeviceWallpaperScreen.LOCK && !lockSameAsHome
        val resolvedToHome = screen == DeviceWallpaperScreen.LOCK && lockSameAsHome
        val effectiveFlag = if (effectiveLock) WallpaperManager.FLAG_LOCK else WallpaperManager.FLAG_SYSTEM
        val wallpaperId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { wm.getWallpaperId(effectiveFlag) }.getOrDefault(-1)
        } else -1

        val bitmap = if (effectiveLock) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    wm.getWallpaperFile(WallpaperManager.FLAG_LOCK)?.use { pfd ->
                        decodeScaledFromFd(pfd.fileDescriptor, maxSide)
                    } ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        wm.getDrawable(WallpaperManager.FLAG_LOCK)?.let { drawableToBitmapPreservingAspect(it, maxSide) }
                            ?: wm.getFastDrawable(WallpaperManager.FLAG_LOCK)?.let { drawableToBitmapPreservingAspect(it, maxSide) }
                    } else null
                } else null
            }.getOrNull()
        } else {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { pfd ->
                        decodeScaledFromFd(pfd.fileDescriptor, maxSide)
                    }
                } else null
            }.getOrNull() ?: runCatching {
                val drawable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    wm.getDrawable(WallpaperManager.FLAG_SYSTEM)
                } else {
                    @Suppress("DEPRECATION")
                    wm.drawable
                }
                drawable?.let { drawableToBitmapPreservingAspect(it, maxSide) }
            }.getOrNull() ?: runCatching {
                wm.peekDrawable()?.let { drawableToBitmapPreservingAspect(it, maxSide) }
            }.getOrNull()
        }

        return SingleLoadedWallpaper(
            bitmap = bitmap,
            wallpaperId = wallpaperId,
            resolvedToHome = resolvedToHome
        )
    }

    suspend fun matchDeviceWallpapers(
        context: Context,
        catalog: List<Wallpaper>,
        favoriteKeys: Set<String> = emptySet(),
        onProgress: (checked: Int, total: Int) -> Unit = { _, _ -> }
    ): DeviceWallpaperMatchResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val (homeBmp, lockBmp, lockSameAsHome) = loadDeviceWallpapers(appContext)

        val homeAspect = homeBmp?.let { it.width.toFloat() / max(1, it.height).toFloat() }
        val lockAspect = when {
            lockSameAsHome -> homeAspect
            lockBmp != null -> lockBmp.width.toFloat() / max(1, lockBmp.height).toFloat()
            else -> null
        }

        val homeSig = homeBmp?.let { computeSignature(it, homeAspect!!) }
        val lockSig = when {
            lockSameAsHome -> homeSig
            lockBmp != null -> computeSignature(lockBmp, lockAspect!!)
            else -> null
        }

        if (lockBmp !== homeBmp) lockBmp?.recycle()
        homeBmp?.recycle()

        if (homeSig == null && lockSig == null) {
            return@withContext DeviceWallpaperMatchResult(
                homeReadable = false,
                lockReadable = false
            )
        }

        if (catalog.isEmpty()) {
            return@withContext DeviceWallpaperMatchResult(
                homeReadable = homeSig != null,
                lockReadable = lockSig != null
            )
        }

        // Favorites first, then closest dominant color hexes so likely matches hit early
        val primarySig = homeSig ?: lockSig!!
        val orderedCatalog = catalog.sortedWith(
            compareByDescending<Wallpaper> { it.fileName in favoriteKeys }
                .thenBy { wp -> colorHintDistance(wp, primarySig.avgR, primarySig.avgG, primarySig.avgB) }
        )
        val total = orderedCatalog.size

        val homeBest = AtomicReference<WallpaperMatch?>(null)
        val lockBest = AtomicReference<WallpaperMatch?>(null)
        val homeDone = AtomicBoolean(homeSig == null)
        val lockDone = AtomicBoolean(lockSig == null || lockSameAsHome)
        val checked = AtomicInteger(0)
        val semaphore = Semaphore(10)

        coroutineScope {
            orderedCatalog.map { wp ->
                async(Dispatchers.IO) {
                    if (homeDone.get() && lockDone.get()) return@async

                    semaphore.withPermit {
                        if (homeDone.get() && lockDone.get()) return@withPermit

                        // Fetch thumbnail preserving original aspect ratio!
                        val candidateBmp = loadCandidateBitmap(appContext, wp.cacheUrl)
                        if (candidateBmp != null) {
                            if (homeSig != null && !homeDone.get()) {
                                val candHomeSig = computeSignature(candidateBmp, homeSig.aspect)
                                val score = computeSimilarity(homeSig, candHomeSig)
                                updateBest(homeBest, WallpaperMatch(wp, score))
                                if (score >= EARLY_EXIT_THRESHOLD) {
                                    homeDone.set(true)
                                }
                            }

                            if (!lockSameAsHome && lockSig != null && !lockDone.get()) {
                                val candLockSig = if (homeSig != null && abs(lockSig.aspect - homeSig.aspect) < 0.04f) {
                                    computeSignature(candidateBmp, homeSig.aspect)
                                } else {
                                    computeSignature(candidateBmp, lockSig.aspect)
                                }
                                val score = computeSimilarity(lockSig, candLockSig)
                                updateBest(lockBest, WallpaperMatch(wp, score))
                                if (score >= EARLY_EXIT_THRESHOLD) {
                                    lockDone.set(true)
                                }
                            }

                            candidateBmp.recycle()
                        }

                        val doneCount = checked.incrementAndGet()
                        if (doneCount == 1 || doneCount % 4 == 0 || doneCount == total) {
                            onProgress(doneCount, total)
                        }
                    }
                }
            }.awaitAll()
        }

        val finalHome = homeBest.get()?.takeIf { it.similarity >= MIN_MATCH_THRESHOLD }
        val finalLock = if (lockSameAsHome) {
            finalHome
        } else {
            lockBest.get()?.takeIf { it.similarity >= MIN_MATCH_THRESHOLD }
        }

        DeviceWallpaperMatchResult(
            homeReadable = homeSig != null,
            lockReadable = lockSig != null,
            homeMatch = finalHome,
            lockMatch = finalLock
        )
    }

    private fun updateBest(ref: AtomicReference<WallpaperMatch?>, candidate: WallpaperMatch) {
        while (true) {
            val prev = ref.get()
            if (prev != null && prev.similarity >= candidate.similarity) return
            if (ref.compareAndSet(prev, candidate)) return
        }
    }

    private val NAMED_COLORS = mapOf(
        "white" to Color.rgb(245, 245, 245),
        "black" to Color.rgb(12, 12, 12),
        "charcoal" to Color.rgb(42, 42, 48),
        "gray" to Color.rgb(128, 128, 128),
        "grey" to Color.rgb(128, 128, 128),
        "silver" to Color.rgb(192, 192, 200),
        "blue" to Color.rgb(45, 110, 220),
        "azure" to Color.rgb(60, 150, 240),
        "navy" to Color.rgb(22, 40, 95),
        "cyan" to Color.rgb(40, 200, 220),
        "teal" to Color.rgb(25, 145, 145),
        "green" to Color.rgb(55, 175, 75),
        "forest" to Color.rgb(34, 95, 48),
        "emerald" to Color.rgb(25, 155, 105),
        "lime" to Color.rgb(165, 230, 55),
        "yellow" to Color.rgb(240, 215, 55),
        "gold" to Color.rgb(215, 175, 55),
        "orange" to Color.rgb(235, 130, 35),
        "peach" to Color.rgb(245, 175, 135),
        "red" to Color.rgb(210, 45, 45),
        "crimson" to Color.rgb(165, 22, 42),
        "maroon" to Color.rgb(120, 20, 32),
        "pink" to Color.rgb(238, 120, 165),
        "magenta" to Color.rgb(215, 45, 190),
        "purple" to Color.rgb(140, 70, 200),
        "violet" to Color.rgb(135, 80, 220),
        "lavender" to Color.rgb(185, 160, 230),
        "brown" to Color.rgb(115, 72, 45),
        "tan" to Color.rgb(198, 168, 130),
        "beige" to Color.rgb(220, 205, 175),
        "cream" to Color.rgb(242, 234, 210)
    )

    private fun colorHintDistance(wp: Wallpaper, r: Int, g: Int, b: Int): Int {
        val entries = wp.data?.primaryColors ?: return 400
        if (entries.isEmpty()) return 400
        var best = 765
        for (raw in entries) {
            val clean = raw.trim().lowercase()
            val parsed = if (clean.startsWith("#")) {
                runCatching { Color.parseColor(clean) }.getOrNull()
            } else {
                NAMED_COLORS[clean]
            } ?: continue
            val d = abs(Color.red(parsed) - r) + abs(Color.green(parsed) - g) + abs(Color.blue(parsed) - b)
            if (d < best) best = d
        }
        return best
    }

    private suspend fun loadCandidateBitmap(appContext: Context, url: String): Bitmap? {
        return runCatching {
            val req = ImageRequest.Builder(appContext)
                .data(url)
                .size(160, 160)
                .scale(Scale.FIT)
                .precision(Precision.INEXACT)
                .allowHardware(false)
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .build()
            val result = appContext.imageLoader.execute(req)
            (result as? SuccessResult)?.drawable?.let { drawableToBitmapPreservingAspect(it, 160) }
        }.getOrNull()
    }

    /**
     * Center-crops [source] to match [targetAspect] (matching Android's wallpaper CenterCrop behavior),
     * then builds the RGB grid, zero-mean normalized luminance vector, and 64-bit dHash.
     */
    private fun computeSignature(source: Bitmap, targetAspect: Float): VisualSignature {
        val w = source.width
        val h = source.height
        val srcAspect = w.toFloat() / max(1, h).toFloat()

        val cropped = when {
            abs(srcAspect - targetAspect) < 0.03f -> source
            srcAspect > targetAspect -> {
                // Candidate is wider than screen -> crop left/right equally
                val cropW = max(1, (h * targetAspect).roundToInt()).coerceAtMost(w)
                val x0 = (w - cropW) / 2
                Bitmap.createBitmap(source, x0, 0, cropW, h)
            }
            else -> {
                // Candidate is taller than screen -> crop top/bottom equally
                val cropH = max(1, (w / targetAspect).roundToInt()).coerceAtMost(h)
                val y0 = (h - cropH) / 2
                Bitmap.createBitmap(source, 0, y0, w, cropH)
            }
        }

        // 1. 16x16 RGB grid + unit-normalized zero-mean luma vector
        val gridBmp = Bitmap.createScaledBitmap(cropped, GRID_SIZE, GRID_SIZE, true)
        val gridPixels = IntArray(GRID_SIZE * GRID_SIZE)
        gridBmp.getPixels(gridPixels, 0, GRID_SIZE, 0, 0, GRID_SIZE, GRID_SIZE)
        if (gridBmp !== cropped && gridBmp !== source) gridBmp.recycle()

        val count = gridPixels.size
        val rgbGrid = IntArray(count * 3)
        val lumas = FloatArray(count)
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var sumL = 0.0

        for (i in 0 until count) {
            val px = gridPixels[i]
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            rgbGrid[i * 3] = r
            rgbGrid[i * 3 + 1] = g
            rgbGrid[i * 3 + 2] = b
            sumR += r
            sumG += g
            sumB += b
            val l = 0.299f * r + 0.587f * g + 0.114f * b
            lumas[i] = l
            sumL += l
        }

        val meanL = (sumL / count).toFloat()
        var normSq = 0.0
        for (i in 0 until count) {
            val centered = lumas[i] - meanL
            lumas[i] = centered
            normSq += centered * centered
        }
        val norm = sqrt(normSq).toFloat()
        if (norm > 1e-3f) {
            val invNorm = 1f / norm
            for (i in 0 until count) {
                lumas[i] *= invNorm
            }
        } else {
            lumas.fill(0f)
        }

        // 2. 9x8 grayscale dHash
        val hashBmp = Bitmap.createScaledBitmap(cropped, HASH_W, HASH_H, true)
        val hashPixels = IntArray(HASH_W * HASH_H)
        hashBmp.getPixels(hashPixels, 0, HASH_W, 0, 0, HASH_W, HASH_H)
        if (hashBmp !== cropped && hashBmp !== source) hashBmp.recycle()
        if (cropped !== source) cropped.recycle()

        var dHash = 0L
        var bit = 0
        for (y in 0 until HASH_H) {
            val rowOffset = y * HASH_W
            for (x in 0 until HASH_W - 1) {
                val left = lumaInt(hashPixels[rowOffset + x])
                val right = lumaInt(hashPixels[rowOffset + x + 1])
                if (left > right) {
                    dHash = dHash or (1L shl bit)
                }
                bit++
            }
        }

        return VisualSignature(
            aspect = targetAspect,
            rgbGrid = rgbGrid,
            normLuma = lumas,
            dHash = dHash,
            avgR = (sumR / count).toInt(),
            avgG = (sumG / count).toInt(),
            avgB = (sumB / count).toInt()
        )
    }

    private fun lumaInt(argb: Int): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }

    private fun computeSimilarity(a: VisualSignature, b: VisualSignature): Float {
        // 1. RGB spatial L1 similarity (0..1)
        var diffSum = 0L
        val len = a.rgbGrid.size
        for (i in 0 until len) {
            diffSum += abs(a.rgbGrid[i] - b.rgbGrid[i])
        }
        val rgbSim = 1f - (diffSum.toFloat() / (len * 255f))

        // 2. Zero-mean normalized luminance correlation (NCC, mapped from -1..1 to 0..1)
        var dot = 0f
        var aEnergy = 0f
        var bEnergy = 0f
        for (i in a.normLuma.indices) {
            val av = a.normLuma[i]
            val bv = b.normLuma[i]
            dot += av * bv
            aEnergy += av * av
            bEnergy += bv * bv
        }
        val nccSim = if (aEnergy < 0.01f || bEnergy < 0.01f) {
            // Flat solid/AMOLED image: fall back cleanly to RGB similarity
            rgbSim
        } else {
            ((dot + 1f) * 0.5f).coerceIn(0f, 1f)
        }

        // 3. 64-bit dHash agreement (0..1)
        val hamming = java.lang.Long.bitCount(a.dHash xor b.dHash)
        val hashSim = 1f - (hamming / 64f)

        return (rgbSim * 0.45f + nccSim * 0.35f + hashSim * 0.20f).coerceIn(0f, 1f)
    }

    private data class LoadedDeviceWallpapers(
        val home: Bitmap?,
        val lock: Bitmap?,
        val lockSameAsHome: Boolean
    )

    private fun loadDeviceWallpapers(appContext: Context): LoadedDeviceWallpapers {
        val wm = WallpaperManager.getInstance(appContext)
        val home = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { pfd ->
                    decodeScaledFromFd(pfd.fileDescriptor, 320)
                }
            } else null
        }.getOrNull() ?: runCatching {
            val drawable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                wm.getDrawable(WallpaperManager.FLAG_SYSTEM)
            } else {
                @Suppress("DEPRECATION")
                wm.drawable
            }
            drawable?.let { drawableToBitmapPreservingAspect(it, 320) }
        }.getOrNull() ?: runCatching {
            wm.peekDrawable()?.let { drawableToBitmapPreservingAspect(it, 320) }
        }.getOrNull()

        val lockId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { wm.getWallpaperId(WallpaperManager.FLAG_LOCK) }.getOrNull()
        } else null
        val lockSameAsHome = lockId == -1

        val lock = if (lockSameAsHome) {
            home
        } else {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    wm.getWallpaperFile(WallpaperManager.FLAG_LOCK)?.use { pfd ->
                        decodeScaledFromFd(pfd.fileDescriptor, 320)
                    } ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        wm.getDrawable(WallpaperManager.FLAG_LOCK)?.let { drawableToBitmapPreservingAspect(it, 320) }
                            ?: wm.getFastDrawable(WallpaperManager.FLAG_LOCK)?.let { drawableToBitmapPreservingAspect(it, 320) }
                    } else null
                } else null
            }.getOrNull()
        }

        return LoadedDeviceWallpapers(home = home, lock = lock, lockSameAsHome = lockSameAsHome)
    }

    private fun decodeScaledFromFd(fd: FileDescriptor, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFileDescriptor(fd, null, bounds)
        val outW = bounds.outWidth
        val outH = bounds.outHeight
        if (outW <= 0 || outH <= 0) return null

        var sample = 1
        while (max(outW / sample, outH / sample) > maxSide * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFileDescriptor(fd, null, opts)
    }

    private fun drawableToBitmapPreservingAspect(drawable: Drawable, maxSide: Int): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (!bmp.isRecycled) {
                val safe = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bmp.config == Bitmap.Config.HARDWARE) {
                    bmp.copy(Bitmap.Config.ARGB_8888, false)
                } else bmp
                if (safe == null) return null
                val maxDim = max(safe.width, safe.height)
                if (maxDim <= maxSide) return safe.copy(Bitmap.Config.ARGB_8888, false)
                val scale = maxSide.toFloat() / maxDim.toFloat()
                return Bitmap.createScaledBitmap(
                    safe,
                    max(1, (safe.width * scale).toInt()),
                    max(1, (safe.height * scale).toInt()),
                    true
                )
            }
        }
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSide
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSide
        val scale = min(1f, maxSide.toFloat() / max(w, h).toFloat())
        val outW = max(1, (w * scale).toInt())
        val outH = max(1, (h * scale).toInt())
        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        return bitmap
    }
}
