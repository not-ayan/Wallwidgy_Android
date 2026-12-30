package com.notayan.wallwidgy.ui.screens

import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.search.RemoteSearchClient
import com.notayan.wallwidgy.search.SmartSearchRanker
import com.notayan.wallwidgy.ui.components.VerticalStaggeredGridScrollbar
import com.notayan.wallwidgy.ui.components.WallBackToTopButton
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallEmptyState
import com.notayan.wallwidgy.ui.components.WallMotion
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallpaperCard
import com.notayan.wallwidgy.ui.components.feedbackClick
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.components.smoothScrollToTop
import com.notayan.wallwidgy.ui.icons.Image
import com.notayan.wallwidgy.ui.icons.ImageSearch
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import com.notayan.wallwidgy.wallpaper.DeviceWallpaperScreen
import com.notayan.wallwidgy.wallpaper.WallpaperMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private sealed class MatchUiPhase {
    data object Loading : MatchUiPhase()
    data class Scanning(val checked: Int, val total: Int) : MatchUiPhase()
    data class Ranking(val fromCache: Boolean) : MatchUiPhase()
    data class Ready(
        val anchor: Wallpaper?,
        val similarity: Float?,
        val fromCache: Boolean,
        val resolvedToHome: Boolean,
        val usedOfflineFallback: Boolean,
        val visionCaption: String? = null,
        val results: List<Wallpaper>
    ) : MatchUiPhase()
    data object Unreadable : MatchUiPhase()
    data object MissingPhoto : MatchUiPhase()
}

@Composable
fun MatchesScreen(
    initialScreen: String,
    viewModel: WallpaperViewModel,
    onBack: () -> Unit,
    onWallpaperClick: (Wallpaper) -> Unit
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()
    val coroutineScope = rememberCoroutineScope()

    val reducedMotion = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        scale == 0f
    }

    var activeSource by rememberSaveable {
        mutableStateOf(
            when {
                initialScreen.equals("lock", ignoreCase = true) -> "lock"
                initialScreen.equals("photo", ignoreCase = true) -> "photo"
                else -> "home"
            }
        )
    }

    LaunchedEffect(initialScreen) {
        when {
            initialScreen.equals("lock", ignoreCase = true) -> activeSource = "lock"
            initialScreen.equals("photo", ignoreCase = true) -> activeSource = "photo"
            initialScreen.equals("home", ignoreCase = true) -> activeSource = "home"
        }
    }

    val isPhotoMode = activeSource == "photo"
    val activeScreen = if (activeSource == "lock") DeviceWallpaperScreen.LOCK else DeviceWallpaperScreen.HOME
    val sourceLabel = when (activeSource) {
        "lock" -> "Lock"
        "photo" -> "Photo"
        else -> "Home"
    }

    val allWallpapers by viewModel.allWallpapers.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val excludedFileNames by viewModel.excludedFileNames.collectAsState()
    val matchSourcePhoto by viewModel.matchSourcePhoto.collectAsState()
    val geminiApiKey by viewModel.geminiApiKey.collectAsState()
    val geminiModel by viewModel.geminiModel.collectAsState()

    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var previewAspect by remember { mutableStateOf(9f / 16f) }
    var phase by remember { mutableStateOf<MatchUiPhase>(MatchUiPhase.Loading) }
    var runNonce by remember { mutableIntStateOf(0) }
    var forceRescan by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var revealGeneration by remember { mutableIntStateOf(0) }

    val gridState = rememberLazyStaggeredGridState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val cached = WallpaperMatcher.cacheImageUriForMatching(context, uri)
                if (cached != null) {
                    viewModel.setMatchSourcePhoto(cached)
                    activeSource = "photo"
                    gridState.scrollToItem(0)
                }
            }
        }
    }

    val openPhotoPicker: () -> Unit = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val isProcessing = phase is MatchUiPhase.Loading || phase is MatchUiPhase.Scanning || phase is MatchUiPhase.Ranking

    BackHandler(onBack = onBack)

    // Quiet single-color accent sweep strictly while processing (zero glow bloat)
    val sweepTransition = rememberInfiniteTransition(label = "match_rim_sweep")
    val sweepAngle by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "match_rim_angle"
    )
    val rimAlpha by animateFloatAsState(
        targetValue = if (isProcessing && !reducedMotion) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = WallMotion.EnterEase),
        label = "match_rim_alpha"
    )
    val rimColors = listOf(
        tokens.accent.copy(alpha = 0f),
        tokens.accent.copy(alpha = 0.25f),
        tokens.accent,
        tokens.accent.copy(alpha = 0f)
    )

    val photoTrigger = if (isPhotoMode) matchSourcePhoto?.second ?: 0L else 0L

    LaunchedEffect(activeSource, photoTrigger, allWallpapers.size, runNonce) {
        if (allWallpapers.isEmpty()) {
            phase = MatchUiPhase.Loading
            return@LaunchedEffect
        }

        val allowed = withContext(Dispatchers.Default) {
            if (excludedFileNames.isEmpty()) allWallpapers
            else allWallpapers.filter { it.fileName !in excludedFileNames }
        }
        val byId = HashMap<String, Wallpaper>(allWallpapers.size).apply {
            for (wp in allWallpapers) put(wp.fileName, wp)
        }
        val allowedById = HashMap<String, Wallpaper>(allowed.size).apply {
            for (wp in allowed) put(wp.fileName, wp)
        }

        if (isPhotoMode) {
            val filePath = matchSourcePhoto?.first
            if (filePath.isNullOrBlank()) {
                previewBitmap = null
                phase = MatchUiPhase.MissingPhoto
                return@LaunchedEffect
            }

            phase = MatchUiPhase.Loading
            val loadedPreview = WallpaperMatcher.loadCachedMatchBitmap(filePath, 420)
            if (loadedPreview == null) {
                previewBitmap = null
                phase = MatchUiPhase.MissingPhoto
                return@LaunchedEffect
            }
            previewAspect = (loadedPreview.width.toFloat() / loadedPreview.height.coerceAtLeast(1).toFloat())
                .coerceIn(0.56f, 1.78f)
            previewBitmap = loadedPreview.asImageBitmap()

            // 1. Try Workers AI Vision (Llama 3.2 11B) -> optional BYOK Gemini -> BGE semantic search
            phase = MatchUiPhase.Ranking(fromCache = false)
            val jpegBytes = WallpaperMatcher.loadResizedJpegBytes(filePath, maxSide = 512, quality = 82)
            val visionResponse = if (jpegBytes != null) {
                RemoteSearchClient.searchByImage(jpegBytes, limit = 48)
                    ?: if (geminiApiKey.isNotBlank()) {
                        RemoteSearchClient.searchByImageWithGemini(jpegBytes, geminiApiKey, model = geminiModel, limit = 48)
                    } else null
            } else null

            if (visionResponse != null && visionResponse.results.isNotEmpty()) {
                val visionResults = withContext(Dispatchers.Default) {
                    visionResponse.results.mapNotNull { allowedById[it.id] }
                }
                if (visionResults.isNotEmpty()) {
                    revealGeneration++
                    phase = MatchUiPhase.Ready(
                        anchor = null,
                        similarity = null,
                        fromCache = false,
                        resolvedToHome = false,
                        usedOfflineFallback = false,
                        visionCaption = visionResponse.query.takeIf { it.isNotBlank() },
                        results = visionResults
                    )
                    return@LaunchedEffect
                }
            }

            // 2. Fallback: on-device perceptual VibeSignature + parallel 3-anchor SigLIP RRF fusion
            phase = MatchUiPhase.Scanning(checked = 0, total = allWallpapers.size)
            val visual = WallpaperMatcher.findSimilarToCachedImage(
                context = context,
                filePath = filePath,
                catalog = allWallpapers,
                favoriteKeys = favorites,
                topK = 42,
                onProgress = { checked, total ->
                    phase = MatchUiPhase.Scanning(checked = checked, total = total)
                }
            )
            visual.preview?.recycle()

            val topHit = visual.bestMatch
            val isExactCatalogMatch = topHit != null && topHit.similarity >= 0.86f
            val anchor = if (isExactCatalogMatch) topHit.wallpaper else null

            phase = MatchUiPhase.Ranking(fromCache = false)
            var usedOfflineFallback = false

            val merged = if (isExactCatalogMatch && anchor != null) {
                // Photo IS inside Wallwidgy: trust exact anchor's SigLIP neighborhood directly
                val remoteHits = RemoteSearchClient.similarIds(anchor.fileName, limit = 48)
                usedOfflineFallback = remoteHits == null
                withContext(Dispatchers.Default) {
                    val ordered = LinkedHashMap<String, Wallpaper>()
                    if (!remoteHits.isNullOrEmpty()) {
                        for (hit in remoteHits) {
                            val wp = allowedById[hit.id] ?: continue
                            if (wp.fileName != anchor.fileName) ordered.putIfAbsent(wp.fileName, wp)
                        }
                    }
                    for (m in visual.rankedMatches) {
                        val wp = m.wallpaper
                        if (wp.fileName != anchor.fileName && wp.fileName in allowedById) {
                            ordered.putIfAbsent(wp.fileName, wp)
                        }
                    }
                    ordered.values.toList()
                }
            } else {
                // Photo is NOT in Wallwidgy: query top 3 visual anchors in parallel & fuse with RRF!
                val seedAnchors = visual.rankedMatches.take(3).map { it.wallpaper }
                val anchorLists = coroutineScope {
                    seedAnchors.map { seed ->
                        async(Dispatchers.IO) {
                            RemoteSearchClient.similarIds(seed.fileName, limit = 30)
                        }
                    }.awaitAll()
                }
                val anyRemote = anchorLists.any { !it.isNullOrEmpty() }
                usedOfflineFallback = seedAnchors.isNotEmpty() && !anyRemote

                withContext(Dispatchers.Default) {
                    val rrfScores = HashMap<String, Double>()
                    val k = 18.0
                    // Visual vibe descriptor ranking gets the strongest base weight
                    visual.rankedMatches.forEachIndexed { idx, m ->
                        val id = m.wallpaper.fileName
                        if (id !in allowedById) return@forEachIndexed
                        val scoreBoost = m.similarity.toDouble() * 0.04
                        rrfScores[id] = (rrfScores[id] ?: 0.0) + (1.45 / (k + idx + 1)) + scoreBoost
                    }
                    // Multi-anchor SigLIP neighborhoods endorse shared semantic/artistic style
                    anchorLists.forEachIndexed { anchorIdx, list ->
                        if (list.isNullOrEmpty()) return@forEachIndexed
                        val anchorWeight = when (anchorIdx) {
                            0 -> 1.05
                            1 -> 0.85
                            else -> 0.65
                        }
                        list.forEachIndexed { rank, hit ->
                            if (hit.id !in allowedById) return@forEachIndexed
                            rrfScores[hit.id] = (rrfScores[hit.id] ?: 0.0) +
                                (anchorWeight / (k + rank + 1)) +
                                (hit.score.coerceAtLeast(0.0) * 0.015)
                        }
                    }
                    rrfScores.entries
                        .sortedByDescending { it.value }
                        .take(48)
                        .mapNotNull { allowedById[it.key] }
                }
            }

            revealGeneration++
            phase = MatchUiPhase.Ready(
                anchor = anchor,
                similarity = topHit?.similarity?.takeIf { isExactCatalogMatch },
                fromCache = false,
                resolvedToHome = false,
                usedOfflineFallback = usedOfflineFallback,
                results = merged
            )
            return@LaunchedEffect
        }

        // Device wallpaper mode (Home or Lock)
        val skipCache = forceRescan
        forceRescan = false
        phase = MatchUiPhase.Loading

        val loadedPreview: Bitmap? = WallpaperMatcher.loadDeviceWallpaperPreview(context, activeScreen, maxSide = 512)
        if (loadedPreview != null) {
            previewAspect = (loadedPreview.width.toFloat() / loadedPreview.height.coerceAtLeast(1).toFloat())
                .coerceIn(0.5f, 1.5f)
            previewBitmap = loadedPreview.asImageBitmap()
        } else {
            previewBitmap = null
        }

        val isLock = activeScreen == DeviceWallpaperScreen.LOCK
        val lockSameAsHome = isLock && WallpaperMatcher.isLockSameAsHome(context)
        val effectiveFlagScreen = if (lockSameAsHome) DeviceWallpaperScreen.HOME else activeScreen
        val osWallpaperId = WallpaperMatcher.getWallpaperId(context, effectiveFlagScreen)

        var matchedWp: Wallpaper? = null
        var similarity: Float? = null
        var fromCache = false
        var resolvedToHome = lockSameAsHome
        var fallbackVisualResults: List<Wallpaper> = emptyList()

        if (!skipCache && osWallpaperId >= 0) {
            val cachedKey = viewModel.getCachedScreenMatch(!lockSameAsHome && isLock, osWallpaperId)
            val cachedWp = cachedKey?.let { byId[it] }
            if (cachedWp != null) {
                matchedWp = cachedWp
                fromCache = true
            }
        }

        if (matchedWp == null) {
            if (loadedPreview == null) {
                phase = MatchUiPhase.Unreadable
                return@LaunchedEffect
            }
            phase = MatchUiPhase.Scanning(checked = 0, total = allWallpapers.size)
            val scanResult = WallpaperMatcher.matchSingleScreen(
                context = context,
                screen = activeScreen,
                catalog = allWallpapers,
                favoriteKeys = favorites,
                topK = 36,
                minMatchThreshold = 0.88f,
                onProgress = { checked, total ->
                    phase = MatchUiPhase.Scanning(checked = checked, total = total)
                }
            )
            resolvedToHome = scanResult.resolvedToHome
            if (!scanResult.readable) {
                phase = MatchUiPhase.Unreadable
                return@LaunchedEffect
            }
            fallbackVisualResults = scanResult.topMatches
                .map { it.wallpaper }
                .filter { it.fileName in allowedById }

            val hit = scanResult.match
            if (hit != null) {
                matchedWp = hit.wallpaper
                similarity = hit.similarity
                if (scanResult.wallpaperId >= 0) {
                    viewModel.saveCachedScreenMatch(
                        isLock = isLock && !scanResult.resolvedToHome,
                        wallpaperId = scanResult.wallpaperId,
                        fileName = matchedWp.fileName
                    )
                }
            }
        }

        phase = MatchUiPhase.Ranking(fromCache = fromCache)
        val rankingStart = System.currentTimeMillis()
        val remoteHits = matchedWp?.let { RemoteSearchClient.similarIds(it.fileName, limit = 48) }
        var usedOfflineFallback = false
        var visionCaption: String? = null

        // If Home/Lock wallpaper isn't inside Wallwidgy, run AI Vision (Workers AI -> optional Gemini BYOK)
        val deviceVisionResults = if (matchedWp == null && loadedPreview != null) {
            val jpegBytes = WallpaperMatcher.bitmapToJpegBytes(loadedPreview, maxSide = 512, quality = 82)
            val visionRes = if (jpegBytes != null) {
                RemoteSearchClient.searchByImage(jpegBytes, limit = 48)
                    ?: if (geminiApiKey.isNotBlank()) {
                        RemoteSearchClient.searchByImageWithGemini(jpegBytes, geminiApiKey, model = geminiModel, limit = 48)
                    } else null
            } else null
            if (visionRes != null && visionRes.results.isNotEmpty()) {
                visionCaption = visionRes.query.takeIf { it.isNotBlank() }
                withContext(Dispatchers.Default) {
                    visionRes.results.mapNotNull { allowedById[it.id] }
                }
            } else {
                emptyList()
            }
        } else {
            emptyList()
        }

        val rankedResults = withContext(Dispatchers.Default) {
            val anchor = matchedWp
            if (deviceVisionResults.isNotEmpty()) {
                deviceVisionResults
            } else if (!remoteHits.isNullOrEmpty() && anchor != null) {
                remoteHits.mapNotNull { hit ->
                    val wp = allowedById[hit.id] ?: return@mapNotNull null
                    if (wp.fileName == anchor.fileName) null else wp
                }
            } else {
                emptyList()
            }.ifEmpty {
                usedOfflineFallback = anchor != null && remoteHits == null
                when {
                    fallbackVisualResults.isNotEmpty() -> {
                        if (anchor != null) fallbackVisualResults.filter { it.fileName != anchor.fileName }
                        else fallbackVisualResults
                    }
                    anchor != null -> buildOfflineSimilarFallback(anchor, allowed)
                    else -> emptyList()
                }
            }
        }

        val elapsed = System.currentTimeMillis() - rankingStart
        val minStageMs = if (reducedMotion) 0L else if (fromCache) 220L else 120L
        if (elapsed < minStageMs) delay(minStageMs - elapsed)

        revealGeneration++
        phase = MatchUiPhase.Ready(
            anchor = matchedWp,
            similarity = similarity,
            fromCache = fromCache,
            resolvedToHome = resolvedToHome,
            usedOfflineFallback = usedOfflineFallback,
            visionCaption = visionCaption,
            results = rankedResults
        )
    }

    val showBackToTop by remember(gridState) {
        derivedStateOf { gridState.firstVisibleItemIndex >= 4 && gridState.canScrollBackward }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Minimal header: Back + single source picker pill + re-scan / pick photo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layout.horizontalPadding, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WallCircleIconButton(
                    icon = WallIcons.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 40.dp,
                    containerColor = tokens.card
                )

                Box(modifier = Modifier.weight(1f)) {
                    val pillShape = RoundedCornerShape(WallRadius.pill)
                    Surface(
                        shape = pillShape,
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .quietRimSweep(
                                enabled = rimAlpha > 0.01f,
                                alpha = rimAlpha,
                                angle = sweepAngle,
                                cornerRadius = WallRadius.pill,
                                strokeWidth = 1.5.dp,
                                colors = rimColors
                            )
                            .clip(pillShape)
                            .clickable(onClick = feedbackClick { menuExpanded = true })
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.control),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = previewBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "$sourceLabel image",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isPhotoMode) Icons.Outlined.Image else WallIcons.Wallpaper,
                                        contentDescription = null,
                                        tint = tokens.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = sourceLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Change source",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = tokens.card
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Home screen",
                                    color = if (activeSource == "home") tokens.accent else tokens.textPrimary,
                                    fontWeight = if (activeSource == "home") FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                if (activeSource != "home") {
                                    activeSource = "home"
                                    coroutineScope.launch { gridState.scrollToItem(0) }
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Lock screen",
                                    color = if (activeSource == "lock") tokens.accent else tokens.textPrimary,
                                    fontWeight = if (activeSource == "lock") FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                if (activeSource != "lock") {
                                    activeSource = "lock"
                                    coroutineScope.launch { gridState.scrollToItem(0) }
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Choose photo",
                                    color = if (activeSource == "photo") tokens.accent else tokens.textPrimary,
                                    fontWeight = if (activeSource == "photo") FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                openPhotoPicker()
                            }
                        )
                    }
                }

                WallCircleIconButton(
                    icon = if (isPhotoMode) Icons.Outlined.Image else Icons.Outlined.Refresh,
                    contentDescription = if (isPhotoMode) "Choose another photo" else "Re-scan $sourceLabel wallpaper",
                    onClick = {
                        if (isPhotoMode) {
                            openPhotoPicker()
                        } else {
                            forceRescan = true
                            runNonce++
                            coroutineScope.launch { gridState.scrollToItem(0) }
                        }
                    },
                    size = 40.dp,
                    containerColor = tokens.card
                )
            }

            val uiBucket = when (phase) {
                is MatchUiPhase.Loading,
                is MatchUiPhase.Scanning,
                is MatchUiPhase.Ranking -> 0
                is MatchUiPhase.Ready -> 1
                is MatchUiPhase.Unreadable -> 2
                is MatchUiPhase.MissingPhoto -> 3
            }

            AnimatedContent(
                targetState = uiBucket,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    } else {
                        (fadeIn(tween(280, easing = WallMotion.EnterEase)) +
                            scaleIn(tween(280, easing = WallMotion.EnterEase), initialScale = 0.985f)) togetherWith
                            (fadeOut(tween(150, easing = WallMotion.ExitEase)) +
                                scaleOut(tween(150, easing = WallMotion.ExitEase), targetScale = 0.975f))
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "matches_content"
            ) { bucket ->
                when (bucket) {
                    0 -> QuietMatchingStage(
                        sourceLabel = sourceLabel,
                        isPhotoMode = isPhotoMode,
                        previewBitmap = previewBitmap,
                        previewAspect = previewAspect,
                        phase = phase,
                        rimAngle = sweepAngle,
                        rimColors = rimColors,
                        reducedMotion = reducedMotion
                    )
                    1 -> {
                        val ready = phase as? MatchUiPhase.Ready
                        if (ready != null) {
                            val columns = layout.wallpaperColumns(isDesktopOrientation = false)
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyVerticalStaggeredGrid(
                                    state = gridState,
                                    columns = StaggeredGridCells.Fixed(columns),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = layout.horizontalPadding,
                                        end = layout.horizontalPadding,
                                        top = 6.dp,
                                        bottom = 96.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalItemSpacing = 10.dp
                                ) {
                                    // Plain editorial title line directly above the masonry grid — zero redundant box
                                    item(
                                        key = "match_heading",
                                        span = StaggeredGridItemSpan.FullLine
                                    ) {
                                        MatchHeadingLine(
                                            anchor = ready.anchor,
                                            similarity = ready.similarity,
                                            fromCache = ready.fromCache,
                                            resolvedToHome = ready.resolvedToHome,
                                            usedOfflineFallback = ready.usedOfflineFallback,
                                            visionCaption = ready.visionCaption,
                                            resultCount = ready.results.size,
                                            onOpenAnchor = { ready.anchor?.let(onWallpaperClick) }
                                        )
                                    }

                                    itemsIndexed(
                                        items = ready.results,
                                        key = { _, wp -> wp.fileName }
                                    ) { index, wallpaper ->
                                        StaggerRevealCard(
                                            index = index,
                                            generation = revealGeneration,
                                            reducedMotion = reducedMotion
                                        ) {
                                            WallpaperCard(
                                                wallpaper = wallpaper,
                                                isFavorite = favorites.contains(wallpaper.fileName),
                                                onFavoriteClick = { viewModel.toggleFavorite(it) },
                                                onClick = onWallpaperClick
                                            )
                                        }
                                    }
                                }

                                VerticalStaggeredGridScrollbar(
                                    gridState = gridState,
                                    topPadding = 6.dp,
                                    bottomPadding = 24.dp
                                )

                                WallBackToTopButton(
                                    visible = showBackToTop,
                                    onClick = {
                                        coroutineScope.launch { gridState.smoothScrollToTop() }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding(),
                                    paddingValues = PaddingValues(bottom = 18.dp)
                                )
                            }
                        }
                    }
                    2 -> WallEmptyState(
                        icon = Icons.Outlined.ImageSearch,
                        title = "Couldn't read $sourceLabel wallpaper",
                        message = "Live or protected wallpapers can't be read directly. Choose a photo from your phone or try the other screen.",
                        actionLabel = "Choose photo",
                        onAction = openPhotoPicker
                    )
                    else -> WallEmptyState(
                        icon = Icons.Outlined.Image,
                        title = "Find similar wallpapers",
                        message = "Pick an image from your phone, or share any image directly to Wallwidgy.",
                        actionLabel = "Choose photo",
                        onAction = openPhotoPicker
                    )
                }
            }
        }
    }
}

@Composable
private fun QuietMatchingStage(
    sourceLabel: String,
    isPhotoMode: Boolean,
    previewBitmap: ImageBitmap?,
    previewAspect: Float,
    phase: MatchUiPhase,
    rimAngle: Float,
    rimColors: List<Color>,
    reducedMotion: Boolean
) {
    val tokens = WallTheme.tokens
    val statusText = when (phase) {
        is MatchUiPhase.Loading -> if (isPhotoMode) "Reading photo" else "Reading ${sourceLabel.lowercase(Locale.US)} wallpaper"
        is MatchUiPhase.Scanning -> "Finding similar wallpapers"
        is MatchUiPhase.Ranking -> if (isPhotoMode) "Analyzing image" else "Sorting best matches"
        else -> "Finding similar wallpapers"
    }
    val scan = phase as? MatchUiPhase.Scanning
    val fraction = if (scan != null && scan.total > 0) {
        (scan.checked.toFloat() / scan.total.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 160, easing = WallMotion.EnterEase),
        label = "match_progress_bar"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            // Single calm subject — zero nested card chrome or glow bloat
            Box(
                modifier = Modifier
                    .width(if (previewAspect > 1.15f) 220.dp else 160.dp)
                    .aspectRatio(previewAspect)
                    .quietRimSweep(
                        enabled = !reducedMotion,
                        alpha = 1f,
                        angle = rimAngle,
                        cornerRadius = 20.dp,
                        strokeWidth = 2.dp,
                        colors = rimColors
                    )
                    .padding(3.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(tokens.card)
                    .border(1.dp, tokens.border, RoundedCornerShape(17.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = "$sourceLabel preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (isPhotoMode) Icons.Outlined.Image else WallIcons.Wallpaper,
                        contentDescription = null,
                        tint = tokens.textSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            AnimatedContent(
                targetState = statusText,
                transitionSpec = {
                    if (reducedMotion) fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    else fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                },
                label = "match_stage_label"
            ) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.1).sp
                    ),
                    color = tokens.textPrimary
                )
            }

            Spacer(Modifier.height(10.dp))

            // Quiet hairline progress indicator
            Box(
                modifier = Modifier
                    .width(168.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(WallRadius.pill))
                    .background(tokens.border)
            ) {
                if (scan != null && scan.total > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedFraction)
                            .clip(RoundedCornerShape(WallRadius.pill))
                            .background(tokens.accent)
                    )
                }
            }

            if (scan != null && scan.total > 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${scan.checked} of ${scan.total}",
                    style = MaterialTheme.typography.labelSmall.tabular,
                    color = tokens.textSecondary
                )
            }
        }
    }
}

@Composable
private fun MatchHeadingLine(
    anchor: Wallpaper?,
    similarity: Float?,
    fromCache: Boolean,
    resolvedToHome: Boolean,
    usedOfflineFallback: Boolean,
    visionCaption: String? = null,
    resultCount: Int,
    onOpenAnchor: () -> Unit
) {
    val tokens = WallTheme.tokens
    val title = remember(anchor?.fileName, anchor?.data?.title) {
        if (anchor == null) {
            "Similar wallpapers"
        } else {
            val name = anchor.data?.title?.takeIf { it.isNotBlank() }
                ?: anchor.fileName.substringBeforeLast('.')
            "Similar to $name"
        }
    }
    val meta = buildList {
        add(if (resultCount == 1) "1 wallpaper" else "$resultCount wallpapers")
        if (resolvedToHome) add("same as home")
        when {
            similarity != null -> add("${(similarity * 100).toInt()}% match")
            fromCache -> add("cached")
        }
        if (usedOfflineFallback) add("offline")
        if (!visionCaption.isNullOrBlank()) add(visionCaption)
    }.joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (anchor != null) Modifier.clickable(onClick = feedbackClick(onOpenAnchor))
                else Modifier
            )
            .padding(top = 6.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.25).sp
            ),
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = meta,
            style = MaterialTheme.typography.bodySmall.tabular,
            color = tokens.textSecondary,
            maxLines = if (visionCaption.isNullOrBlank()) 1 else 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StaggerRevealCard(
    index: Int,
    generation: Int,
    reducedMotion: Boolean,
    content: @Composable () -> Unit
) {
    val shouldAnimate = !reducedMotion && index < 10
    var visible by remember(generation, index) { mutableStateOf(!shouldAnimate) }

    LaunchedEffect(generation, index) {
        if (shouldAnimate && !visible) {
            delay((index * 24L).coerceAtMost(240L))
            visible = true
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = WallMotion.EnterEase),
        label = "match_card_$index"
    )

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress
            val scale = 0.97f + 0.03f * progress
            scaleX = scale
            scaleY = scale
            translationY = (1f - progress) * 10.dp.toPx()
        }
    ) {
        content()
    }
}

private fun Modifier.quietRimSweep(
    enabled: Boolean,
    alpha: Float,
    angle: Float,
    cornerRadius: Dp,
    strokeWidth: Dp,
    colors: List<Color>
): Modifier = drawWithContent {
    drawContent()
    if (!enabled || alpha <= 0.01f || colors.size < 2) return@drawWithContent
    val strokePx = strokeWidth.toPx()
    val inset = strokePx / 2f
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val radius = cornerRadius.toPx().coerceAtMost(minOf(w, h) / 2f)

    val intColors = IntArray(colors.size) { i -> colors[i].toArgb() }
    val shader = android.graphics.SweepGradient(cx, cy, intColors, null)
    val matrix = android.graphics.Matrix()
    matrix.setRotate(angle, cx, cy)
    shader.setLocalMatrix(matrix)

    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        this.strokeWidth = strokePx
        this.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        this.shader = shader
    }

    drawContext.canvas.nativeCanvas.drawRoundRect(
        inset,
        inset,
        (w - inset).coerceAtLeast(inset + 1f),
        (h - inset).coerceAtLeast(inset + 1f),
        radius,
        radius,
        paint
    )
}

private fun buildOfflineSimilarFallback(
    anchor: Wallpaper,
    catalog: List<Wallpaper>
): List<Wallpaper> {
    val queryParts = buildList {
        anchor.category.takeIf { it.isNotBlank() }?.let(::add)
        anchor.data?.primaryColors?.take(2)?.forEach(::add)
        anchor.data?.mood?.takeIf { it.isNotBlank() }?.let(::add)
        anchor.data?.artStyle?.takeIf { it.isNotBlank() }?.let(::add)
        anchor.data?.tags?.take(3)?.forEach(::add)
    }
    val query = queryParts.joinToString(" ").lowercase(Locale.US).trim()
    val filtered = catalog.filter { it.fileName != anchor.fileName }
    if (query.isBlank()) return filtered.take(36)
    return SmartSearchRanker.rank(filtered, query).take(36)
}
