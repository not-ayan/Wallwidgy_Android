package com.notayan.wallwidgy.ui.screens

import android.app.Activity
import android.app.ActivityManager
import android.app.DownloadManager
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.imageLoader
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import coil.size.Scale
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.cacheUrl
import com.notayan.wallwidgy.data.mainUrl
import com.notayan.wallwidgy.ui.components.feedbackClick
import com.notayan.wallwidgy.ui.components.artworkGlass
import com.notayan.wallwidgy.ui.components.captureGlass
import com.notayan.wallwidgy.ui.components.rememberGlassBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.components.VerticalScrollStateScrollbar
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallMotion
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallSectionHeading
import com.notayan.wallwidgy.ui.components.WallpaperEditor
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.icons.ContentCopy
import com.notayan.wallwidgy.ui.icons.HighQuality
import com.notayan.wallwidgy.ui.icons.OpenInNew
import com.notayan.wallwidgy.ui.icons.SaveAlt
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.UiState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WallpaperDetailScreen(
    wallpaper: Wallpaper,
    viewModel: WallpaperViewModel,
    fromFavorites: Boolean = false,
    onBack: () -> Unit,
    onNavigateToWallpaper: (Wallpaper) -> Unit
) {
    val context = LocalContext.current
    val withGalleryAccess = rememberGalleryWriteRequest()
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()

    val favorites by viewModel.favorites.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val feedState by viewModel.feedState.collectAsState()
    val vmAllWallpapers by viewModel.allWallpapers.collectAsState()
    val autoHdLoadEnabled by viewModel.autoHdLoadEnabled.collectAsState()
    val allWallpapers = remember(vmAllWallpapers, uiState) {
        vmAllWallpapers.ifEmpty { (uiState as? UiState.Success)?.wallpapers ?: emptyList() }
    }
    // Snapshot the Favorites list on open so un-favoriting while viewing doesn't abruptly shift currentIndex
    val favoritesSnapshot = remember(wallpaper.fileName, fromFavorites, allWallpapers.size) {
        if (fromFavorites) {
            allWallpapers.filter { favorites.contains(it.fileName) }.ifEmpty { listOf(wallpaper) }
        } else {
            emptyList()
        }
    }
    val wallpapers = remember(fromFavorites, favoritesSnapshot, feedState.wallpapers, allWallpapers, wallpaper.fileName) {
        when {
            fromFavorites -> favoritesSnapshot
            feedState.wallpapers.any { it.fileName == wallpaper.fileName } -> feedState.wallpapers
            else -> allWallpapers
        }
    }

    var currentIndex by remember(wallpaper, wallpapers) {
        mutableIntStateOf(
            wallpapers.indexOfFirst { it.fileName == wallpaper.fileName }.coerceAtLeast(0)
        )
    }
    val currentWallpaper = wallpapers.getOrNull(currentIndex) ?: wallpaper
    val onDownloadWallpaper: () -> Unit = {
        withGalleryAccess { downloadWallpaper(context, currentWallpaper) }
    }
    val isFavorite = favorites.contains(currentWallpaper.fileName)
    val isDesktop = currentWallpaper.orientation.equals("Desktop", ignoreCase = true)
    val isLowRamDevice = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true || Runtime.getRuntime().maxMemory() <= 256L * 1024L * 1024L
    }
    val hdTargetSize = remember(context, isDesktop, isLowRamDevice) {
        hdTargetSizeFor(context, isDesktop, isLowRamDevice)
    }

    var showSetWallpaperDialog by remember { mutableStateOf(false) }
    var manualHdRequested by remember(currentWallpaper.fileName) { mutableStateOf(false) }
    var isHdLoaded by remember(currentWallpaper.fileName) { mutableStateOf(false) }
    var isHdLoading by remember(currentWallpaper.fileName) { mutableStateOf(autoHdLoadEnabled) }
    var hdLoadFailed by remember(currentWallpaper.fileName) { mutableStateOf(false) }
    var forcePreviewOnly by remember(currentWallpaper.fileName) { mutableStateOf(false) }
    var hdRetryToken by remember(currentWallpaper.fileName) { mutableIntStateOf(0) }
    var previewMemoryKey by remember(currentWallpaper.fileName) { mutableStateOf<MemoryCache.Key?>(null) }
    var hdMemoryKey by remember(currentWallpaper.fileName) { mutableStateOf<MemoryCache.Key?>(null) }

    var isSheetExpanded by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }
    var showAllTags by remember { mutableStateOf(false) }
    var showLikeAnimTrigger by remember { mutableStateOf(false) }

    var isEditing by remember { mutableStateOf(false) }
    var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isBitmapLoading by remember { mutableStateOf(false) }
    var editedBitmapToApply by remember { mutableStateOf<Bitmap?>(null) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val isZoomed by remember { derivedStateOf { scale > 1.05f } }
    val zoomLabel by remember {
        derivedStateOf {
            val tenths = (scale * 10f).roundToInt().coerceAtLeast(10)
            "${tenths / 10}.${tenths % 10}× · Reset zoom"
        }
    }
    val transformState = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale > 1.05f) offset + offsetChange else Offset.Zero
    }

    val predictiveBackProgress = remember { Animatable(0f) }
    var predictiveBackSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val sheetBackProgress = remember { Animatable(0f) }

    PredictiveBackHandler(enabled = true) { progressFlow ->
        val hasBlockingOverlay = showSetWallpaperDialog || isEditing || isZoomed || isFullScreen
        val sheetOnly = !hasBlockingOverlay && isSheetExpanded
        try {
            progressFlow.collect { backEvent ->
                predictiveBackSwipeEdge = backEvent.swipeEdge
                when {
                    hasBlockingOverlay -> Unit
                    sheetOnly -> sheetBackProgress.snapTo(backEvent.progress)
                    else -> predictiveBackProgress.snapTo(backEvent.progress)
                }
            }
            when {
                showSetWallpaperDialog -> showSetWallpaperDialog = false
                isEditing -> {
                    isEditing = false
                    baseBitmap = null
                    editedBitmapToApply = null
                }
                isZoomed -> {
                    scale = 1f
                    offset = Offset.Zero
                }
                isFullScreen -> isFullScreen = false
                isSheetExpanded -> {
                    isSheetExpanded = false
                    sheetBackProgress.snapTo(0f)
                }
                else -> onBack()
            }
        } catch (_: kotlinx.coroutines.CancellationException) {
            if (sheetOnly) {
                sheetBackProgress.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 420f))
            } else {
                predictiveBackProgress.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 420f))
            }
        }
    }

    LaunchedEffect(currentIndex) {
        isSheetExpanded = false
        showAllTags = false
        scale = 1f
        offset = Offset.Zero
    }

    // Progressively load high-quality original image in the background when enabled (or on manual HD tap)
    LaunchedEffect(currentWallpaper.mainUrl, hdRetryToken, autoHdLoadEnabled, manualHdRequested, hdTargetSize, isLowRamDevice) {
        if (!autoHdLoadEnabled && !manualHdRequested) {
            isHdLoading = false
            hdLoadFailed = false
            return@LaunchedEffect
        }
        if (isHdLoaded) return@LaunchedEffect
        hdLoadFailed = false
        isHdLoading = true
        hdMemoryKey = null
        delay(if (manualHdRequested) 0L else 100L)
        val hdRequest = ImageRequest.Builder(context)
            .data(currentWallpaper.mainUrl)
            .size(hdTargetSize)
            .precision(Precision.INEXACT)
            .allowRgb565(isLowRamDevice)
            .build()
        val result = withContext(Dispatchers.IO) {
            runCatching { context.imageLoader.execute(hdRequest) }.getOrNull()
        }
        if (result is SuccessResult) {
            hdMemoryKey = result.memoryCacheKey
            isHdLoaded = true
            hdLoadFailed = false
        } else {
            hdLoadFailed = true
        }
        isHdLoading = false
    }

    LaunchedEffect(showLikeAnimTrigger) {
        if (showLikeAnimTrigger) {
            delay(650)
            showLikeAnimTrigger = false
        }
    }

    val metaAccentColor = remember(currentWallpaper) {
        findVibrantColor(currentWallpaper.data?.primaryColors)
    }
    val similarWallpapers by produceState(initialValue = emptyList(), key1 = currentWallpaper.fileName) {
        value = withContext(Dispatchers.Default) {
            viewModel.getSimilarWallpapers(currentWallpaper)
        }
    }
    var extractedColor by remember { mutableStateOf<Color?>(null) }
    LaunchedEffect(currentWallpaper.fileName, metaAccentColor) {
        if (metaAccentColor != null) {
            extractedColor = null
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            try {
                val loader = context.imageLoader
                val req = ImageRequest.Builder(context)
                    .data(currentWallpaper.cacheUrl)
                    .size(64, 64)
                    .precision(Precision.INEXACT)
                    .allowHardware(false)
                    .build()
                val res = loader.execute(req)
                if (res is SuccessResult) {
                    val bmp = (res.drawable as? BitmapDrawable)?.bitmap
                    if (bmp != null) {
                        val vibrant = extractVibrantAccent(bmp)
                        withContext(Dispatchers.Main) { extractedColor = vibrant }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
    val displayAccentColor = if (tokens.frostedGlass) tokens.accent else {
        metaAccentColor ?: extractedColor ?: tokens.accent
    }

    DisposableEffect(isFullScreen) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val ctrl = WindowCompat.getInsetsController(window, view)
            if (isFullScreen) {
                ctrl.hide(WindowInsetsCompat.Type.systemBars())
                ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                ctrl.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val windowRestore = (view.context as? Activity)?.window
            if (windowRestore != null) {
                WindowCompat.getInsetsController(windowRestore, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val showHdActive = isHdLoaded && !forcePreviewOnly
    val imageUrl = if (showHdActive) currentWallpaper.mainUrl else currentWallpaper.cacheUrl
    val onToggleHdAction: () -> Unit = {
        when {
            isHdLoaded -> forcePreviewOnly = !forcePreviewOnly
            hdLoadFailed -> hdRetryToken++
            !autoHdLoadEnabled && !manualHdRequested -> manualHdRequested = true
        }
    }
    val onOpenMenuFromGesture: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (isFullScreen) isFullScreen = false
        if (!layout.isWide) isSheetExpanded = true
    }
    val formattedResolution = remember(currentWallpaper.resolution) {
        currentWallpaper.resolution
            .replace("x", " × ", ignoreCase = true)
            .replace("  ", " ")
            .trim()
            .ifEmpty { if (currentWallpaper.width > 0) "${currentWallpaper.width} × ${currentWallpaper.height}" else "HD" }
    }
    val realAspectRatio = remember(currentWallpaper.width, currentWallpaper.height, isDesktop) {
        if (currentWallpaper.width > 0 && currentWallpaper.height > 0) {
            (currentWallpaper.width.toFloat() / currentWallpaper.height.toFloat()).coerceIn(0.45f, 2.1f)
        } else {
            if (isDesktop) 16f / 10f else 9f / 16f
        }
    }

    val onEditClick: () -> Unit = {
        isEditing = true
        isBitmapLoading = true
        scope.launch {
            try {
                val bmp = loadBoundedOriginalBitmap(context, currentWallpaper.mainUrl)
                baseBitmap = bmp
                if (bmp == null) {
                    isEditing = false
                    Toast.makeText(context, "Failed to load HD image", Toast.LENGTH_SHORT).show()
                }
            } finally {
                isBitmapLoading = false
            }
        }
    }

    val goPrev: () -> Unit = {
        if (wallpapers.size > 1) {
            currentIndex = (currentIndex - 1 + wallpapers.size) % wallpapers.size
        }
    }
    val goNext: () -> Unit = {
        if (wallpapers.size > 1) {
            currentIndex = (currentIndex + 1) % wallpapers.size
        }
    }

    val artworkBackdrop = rememberGlassBackdrop(tokens.frostedGlass)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = predictiveBackProgress.value.coerceIn(0f, 1f)
                if (p > 0f) {
                    val s = 1f - 0.11f * p
                    scaleX = s
                    scaleY = s
                    val dir = if (predictiveBackSwipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                    translationX = dir * 24.dp.toPx() * p
                }
            }
            .let { mod ->
                val p = predictiveBackProgress.value
                if (p > 0f) mod.clip(RoundedCornerShape((28f * p).dp)) else mod
            }
            .background(tokens.bg)
    ) {
        if (layout.isWide && !isFullScreen) {
            // Tablet / Foldable / Landscape split inspector
            val inspectorWidth = if (layout.isExpanded) 440.dp else 360.dp
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Pane: Artwork Studio Stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val wideStagePadding = remember { PaddingValues(horizontal = 32.dp, vertical = 72.dp) }
                    WallpaperPreviewStage(
                        imageUrl = imageUrl,
                        isHdLoaded = showHdActive,
                        hdTargetSize = hdTargetSize,
                        preferRgb565 = isLowRamDevice || !showHdActive,
                        aspectRatio = realAspectRatio,
                        isDesktop = isDesktop,
                        isEdgeToEdge = false,
                        showProtectiveScrim = false,
                        placeholderMemoryKey = previewMemoryKey,
                        hdMemoryKey = if (showHdActive) hdMemoryKey else null,
                        onPreviewLoaded = { key -> previewMemoryKey = key },
                        contentDescription = currentWallpaper.data?.title,
                        isFullScreen = false,
                        stagePadding = wideStagePadding,
                        scaleProvider = { scale },
                        offsetProvider = { offset },
                        transformState = transformState,
                        showLikeAnimTrigger = showLikeAnimTrigger,
                        likeTint = displayAccentColor,
                        canSwipe = wallpapers.size > 1 && !isZoomed,
                        onPrev = goPrev,
                        onNext = goNext,
                        onSwipeUp = null,
                        onSwipeDown = null,
                        onDoubleTap = {
                            if (!isFavorite) viewModel.toggleFavorite(currentWallpaper)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showLikeAnimTrigger = true
                        },
                        onTap = { isFullScreen = true },
                        modifier = Modifier.fillMaxSize().captureGlass(artworkBackdrop, tokens.bg)
                    )

                    // Top Floating Controls on Left Pane
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FloatingDetailIconButton(
                            backdrop = artworkBackdrop,
                            icon = WallIcons.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )

                        ResolutionPill(
                            backdrop = artworkBackdrop,
                            resolution = formattedResolution,
                            isHdLoaded = showHdActive,
                            isHdLoading = isHdLoading,
                            hdLoadFailed = hdLoadFailed,
                            accentColor = displayAccentColor,
                            onToggleHd = onToggleHdAction
                        )

                        if (wallpapers.size > 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FloatingDetailIconButton(
                                    backdrop = artworkBackdrop,
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous wallpaper",
                                    onClick = goPrev
                                )
                                FloatingDetailIconButton(
                                    backdrop = artworkBackdrop,
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next wallpaper",
                                    onClick = goNext
                                )
                            }
                        } else {
                            Spacer(Modifier.size(40.dp))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(tokens.border)
                )

                // Right Pane: Sticky Editorial Inspector + Dual CTA Bar
                Surface(
                    color = tokens.card,
                    modifier = Modifier
                        .width(inspectorWidth)
                        .fillMaxHeight()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        val wideScrollState = rememberScrollState()
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(wideScrollState)
                                    .statusBarsPadding()
                                    .padding(horizontal = 24.dp, vertical = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                WallpaperEditorialDetailsContent(
                                    currentWallpaper = currentWallpaper,
                                    context = context,
                                    displayAccentColor = displayAccentColor,
                                    showAllTags = showAllTags,
                                    similarWallpapers = similarWallpapers,
                                    onToggleAllTags = { showAllTags = !showAllTags },
                                    onTagClick = { tag ->
                                        viewModel.openTagFromWallpaper(
                                            tag = tag,
                                            fileName = currentWallpaper.fileName,
                                            fromFavorites = fromFavorites
                                        )
                                        onBack()
                                    },
                                    onNavigateToWallpaper = onNavigateToWallpaper
                                )
                            }
                            VerticalScrollStateScrollbar(scrollState = wideScrollState)
                        }

                        WallHairlineDivider()

                        DetailActionBar(
                            isFavorite = isFavorite,
                            accentColor = displayAccentColor,
                            showFavoriteButton = true,
                            onEdit = onEditClick,
                            onFavorite = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleFavorite(currentWallpaper)
                            },
                            onShare = { shareWallpaper(context, currentWallpaper) },
                            onDownload = onDownloadWallpaper,
                            onApply = { showSetWallpaperDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        } else {
            // Compact phone view (or full-screen lightbox across any device)
            val expandedDockHeight = (layout.heightDp * 0.80f)
                .coerceIn(380.dp, 660.dp)
                .coerceAtMost(layout.heightDp - 56.dp)
            val isEdgeToEdgePreview = !isDesktop || isFullScreen
            val compactStagePadding = remember(isEdgeToEdgePreview) {
                if (isEdgeToEdgePreview) PaddingValues(0.dp) else PaddingValues(horizontal = 16.dp, vertical = 88.dp)
            }

            WallpaperPreviewStage(
                imageUrl = imageUrl,
                isHdLoaded = showHdActive,
                hdTargetSize = hdTargetSize,
                preferRgb565 = isLowRamDevice || !showHdActive,
                aspectRatio = realAspectRatio,
                isDesktop = isDesktop,
                isEdgeToEdge = isEdgeToEdgePreview,
                showProtectiveScrim = !isFullScreen && !isDesktop,
                placeholderMemoryKey = previewMemoryKey,
                hdMemoryKey = if (showHdActive) hdMemoryKey else null,
                onPreviewLoaded = { key -> previewMemoryKey = key },
                contentDescription = currentWallpaper.data?.title,
                isFullScreen = isFullScreen,
                stagePadding = compactStagePadding,
                scaleProvider = { scale },
                offsetProvider = { offset },
                transformState = transformState,
                showLikeAnimTrigger = showLikeAnimTrigger,
                likeTint = displayAccentColor,
                canSwipe = wallpapers.size > 1 && !isFullScreen && !isSheetExpanded && !isZoomed,
                onPrev = goPrev,
                onNext = goNext,
                onSwipeUp = if (!isSheetExpanded) onOpenMenuFromGesture else null,
                onSwipeDown = if (isSheetExpanded) ({ isSheetExpanded = false }) else null,
                onDoubleTap = {
                    if (!isFavorite) viewModel.toggleFavorite(currentWallpaper)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showLikeAnimTrigger = true
                },
                onTap = {
                    if (isSheetExpanded) {
                        isSheetExpanded = false
                    } else {
                        isFullScreen = !isFullScreen
                    }
                },
                modifier = Modifier.fillMaxSize().captureGlass(artworkBackdrop, tokens.bg)
            )

            // Floating Top Controls (fade smoothly away in fullscreen or when sheet covers viewport)
            AnimatedVisibility(
                visible = !isFullScreen && !isSheetExpanded,
                enter = fadeIn(tween(200, easing = WallEase)) + slideInVertically(WallMotion.SheetSpring) { -it / 2 },
                exit = fadeOut(tween(130, easing = WallMotion.ExitEase)) + slideOutVertically(tween(160, easing = WallMotion.ExitEase)) { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FloatingDetailIconButton(
                        backdrop = artworkBackdrop,
                        icon = WallIcons.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack
                    )

                    ResolutionPill(
                        backdrop = artworkBackdrop,
                        resolution = formattedResolution,
                        isHdLoaded = showHdActive,
                        isHdLoading = isHdLoading,
                        hdLoadFailed = hdLoadFailed,
                        accentColor = displayAccentColor,
                        onToggleHd = onToggleHdAction
                    )

                    FloatingDetailIconButton(
                        backdrop = artworkBackdrop,
                        icon = if (isFavorite) WallIcons.HeartFilled else WallIcons.HeartOutlined,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) displayAccentColor else Color.White,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleFavorite(currentWallpaper)
                        }
                    )
                }
            }

            // Floating Zoom Reset Pill when zoomed in
            AnimatedVisibility(
                visible = isZoomed,
                enter = fadeIn(tween(160, easing = WallEase)) + scaleIn(WallMotion.PopSpring, initialScale = 0.86f),
                exit = fadeOut(tween(120, easing = WallMotion.ExitEase)) + scaleOut(tween(140, easing = WallMotion.ExitEase), targetScale = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = if (isFullScreen || isSheetExpanded) 16.dp else 64.dp)
            ) {
                Surface(
                    onClick = {
                        scale = 1f
                        offset = Offset.Zero
                    },
                    modifier = Modifier.artworkGlass(artworkBackdrop, RoundedCornerShape(WallRadius.pill)),
                    shape = RoundedCornerShape(WallRadius.pill),
                    color = if (artworkBackdrop == null) Color(0x9E000000) else Color.Transparent,
                    border = if (artworkBackdrop == null) BorderStroke(1.dp, displayAccentColor.copy(alpha = 0.7f)) else null
                ) {
                    Text(
                        text = zoomLabel,
                        color = if (artworkBackdrop == null) Color.White else tokens.textPrimary,
                        style = MaterialTheme.typography.labelMedium.tabular,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            // Dimmed backdrop scrim when expanded menu is open
            AnimatedVisibility(
                visible = !isFullScreen && isSheetExpanded,
                enter = fadeIn(tween(220, easing = WallMotion.MoveEase)),
                exit = fadeOut(tween(160, easing = WallMotion.ExitEase)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.50f))
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { isSheetExpanded = false }
                        )
                )
            }

            // Compact Floating Bottom Dock
            AnimatedVisibility(
                visible = !isFullScreen && !isSheetExpanded,
                enter = fadeIn(tween(200, easing = WallEase)) + slideInVertically(WallMotion.SheetSpring) { it / 2 },
                exit = fadeOut(tween(120, easing = WallMotion.ExitEase)) + slideOutVertically(tween(150, easing = WallMotion.ExitEase)) { it / 3 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .artworkGlass(artworkBackdrop, RoundedCornerShape(26.dp), opacity = 0.68f)
                        .pointerInput(Unit) {
                            var dockDragY = 0f
                            detectDragGestures(
                                onDragStart = { dockDragY = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dockDragY += dragAmount.y
                                    if (dockDragY < -36f && !isSheetExpanded) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isSheetExpanded = true
                                    }
                                },
                                onDragEnd = { dockDragY = 0f },
                                onDragCancel = { dockDragY = 0f }
                            )
                        }
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { isSheetExpanded = true }
                        ),
                    shape = RoundedCornerShape(26.dp),
                    color = if (artworkBackdrop == null) tokens.card.copy(alpha = 0.90f) else Color.Transparent,
                    border = if (artworkBackdrop == null) BorderStroke(1.dp, tokens.borderStrong) else null,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(WallRadius.pill))
                                    .background(tokens.textSecondary.copy(alpha = 0.28f))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = getCleanTitle(currentWallpaper),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaLine = remember(currentWallpaper, formattedResolution) {
                                    buildList {
                                        val author = currentWallpaper.data?.author
                                        if (!author.isNullOrBlank()) add(author)
                                        val cat = currentWallpaper.category.removePrefix("#").trim()
                                        if (cat.isNotEmpty()) {
                                            add(cat.replaceFirstChar { it.titlecase(Locale.getDefault()) })
                                        }
                                        if (formattedResolution.isNotBlank()) {
                                            add(formattedResolution)
                                        }
                                    }.joinToString(" · ")
                                }
                                if (metaLine.isNotEmpty()) {
                                    Text(
                                        text = metaLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = { isSheetExpanded = true },
                                shape = RoundedCornerShape(WallRadius.pill),
                                color = displayAccentColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, displayAccentColor.copy(alpha = 0.34f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Details",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = displayAccentColor
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowUp,
                                        contentDescription = "Details",
                                        tint = displayAccentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        WallHairlineDivider()

                        DetailActionBar(
                            isFavorite = isFavorite,
                            accentColor = displayAccentColor,
                            showFavoriteButton = false,
                            onEdit = onEditClick,
                            onFavorite = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleFavorite(currentWallpaper)
                            },
                            onShare = { shareWallpaper(context, currentWallpaper) },
                            onDownload = onDownloadWallpaper,
                            onApply = { showSetWallpaperDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Expanded Editorial Details Sheet
            AnimatedVisibility(
                visible = !isFullScreen && isSheetExpanded,
                enter = fadeIn(tween(200, easing = WallEase)) + slideInVertically(WallMotion.SheetSpring) { it },
                exit = fadeOut(tween(140, easing = WallMotion.ExitEase)) + slideOutVertically(tween(190, easing = WallMotion.ExitEase)) { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .height(expandedDockHeight)
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 12.dp)
                    .graphicsLayer {
                        val sp = sheetBackProgress.value.coerceIn(0f, 1f)
                        if (sp > 0f) {
                            val s = 1f - 0.05f * sp
                            scaleX = s
                            scaleY = s
                            translationY = 48.dp.toPx() * sp
                            alpha = 1f - 0.25f * sp
                        }
                    }
            ) {
                val sheetScrollState = rememberScrollState()
                val dismissOnPullNestedConnection = remember(sheetScrollState) {
                    object : NestedScrollConnection {
                        private var overscrollPullDown = 0f
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            if (source == NestedScrollSource.UserInput &&
                                sheetScrollState.value == 0 &&
                                available.y > 0f
                            ) {
                                overscrollPullDown += available.y
                                if (overscrollPullDown > 76f) {
                                    overscrollPullDown = 0f
                                    isSheetExpanded = false
                                }
                            } else if (available.y < 0f) {
                                overscrollPullDown = 0f
                            }
                            return Offset.Zero
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize().artworkGlass(artworkBackdrop, RoundedCornerShape(26.dp), broadSurface = true, opacity = 0.68f),
                    shape = RoundedCornerShape(26.dp),
                    color = if (artworkBackdrop == null) tokens.card else Color.Transparent,
                    border = if (artworkBackdrop == null) BorderStroke(1.dp, tokens.borderStrong) else null,
                    shadowElevation = 0.dp
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .nestedScroll(dismissOnPullNestedConnection)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(sheetScrollState)
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            interactionSource = null,
                                            indication = null,
                                            onClick = { isSheetExpanded = false }
                                        )
                                        .pointerInput(Unit) {
                                            var headerDragY = 0f
                                            detectDragGestures(
                                                onDragStart = { headerDragY = 0f },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    headerDragY += dragAmount.y
                                                    if (headerDragY > 42f) {
                                                        isSheetExpanded = false
                                                    }
                                                }
                                            )
                                        },
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(34.dp)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(WallRadius.pill))
                                                .background(tokens.borderStrong)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = getCleanTitle(currentWallpaper),
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontSize = 21.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = tokens.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            EditorialMetaStrip(
                                                wallpaper = currentWallpaper,
                                                accentColor = displayAccentColor
                                            )
                                        }
                                        WallCircleIconButton(
                                            icon = Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = "Collapse details",
                                            onClick = { isSheetExpanded = false }
                                        )
                                    }
                                }

                                WallpaperEditorialDetailsContent(
                                    currentWallpaper = currentWallpaper,
                                    context = context,
                                    displayAccentColor = displayAccentColor,
                                    showAllTags = showAllTags,
                                    similarWallpapers = similarWallpapers,
                                    onToggleAllTags = { showAllTags = !showAllTags },
                                    onTagClick = { tag ->
                                        viewModel.openTagFromWallpaper(
                                            tag = tag,
                                            fileName = currentWallpaper.fileName,
                                            fromFavorites = fromFavorites
                                        )
                                        onBack()
                                    },
                                    onNavigateToWallpaper = onNavigateToWallpaper,
                                    omitTitleHeader = true
                                )
                            }
                            VerticalScrollStateScrollbar(scrollState = sheetScrollState)
                        }

                        WallHairlineDivider()

                        DetailActionBar(
                            isFavorite = isFavorite,
                            accentColor = displayAccentColor,
                            showFavoriteButton = true,
                            onEdit = onEditClick,
                            onFavorite = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleFavorite(currentWallpaper)
                            },
                            onShare = { shareWallpaper(context, currentWallpaper) },
                            onDownload = onDownloadWallpaper,
                            onApply = { showSetWallpaperDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // Apply / Export Modal
        if (showSetWallpaperDialog) {
            val editedPreview = editedBitmapToApply
            if (editedPreview != null) {
                // Sleek Export & Apply sheet for edited wallpapers (keeps baseBitmap intact on dismiss!)
                Dialog(onDismissRequest = {
                    showSetWallpaperDialog = false
                }) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.borderStrong),
                        modifier = Modifier
                            .widthIn(max = 400.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    bitmap = editedPreview.asImageBitmap(),
                                    contentDescription = "Edited preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 84.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, tokens.border, RoundedCornerShape(12.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Ready to apply",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = "${editedPreview.width}×${editedPreview.height} px",
                                        style = MaterialTheme.typography.bodySmall.tabular,
                                        color = tokens.textSecondary
                                    )
                                    Text(
                                        text = "Apply directly or save a copy.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }

                            // Compact 3-up Apply Row: Home · Lock · Both
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("Home", WallIcons.HomeOutlined, WallpaperManager.FLAG_SYSTEM),
                                    Triple("Lock", Icons.Outlined.Lock, WallpaperManager.FLAG_LOCK),
                                    Triple("Both", WallIcons.Phone, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                                ).forEach { (label, icon, flags) ->
                                    Surface(
                                        onClick = {
                                            showSetWallpaperDialog = false
                                            applyEditedWallpaper(context, scope, editedPreview, flags) {
                                                viewModel.recordAppliedWallpaper(currentWallpaper.fileName, flags)
                                                editedBitmapToApply = null
                                                isEditing = false
                                                baseBitmap = null
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = tokens.control,
                                        border = BorderStroke(1.dp, tokens.border),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = displayAccentColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                                color = tokens.textPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            WallPrimaryPillButton(
                                text = "Save to gallery",
                                icon = Icons.Outlined.SaveAlt,
                                onClick = {
                                    withGalleryAccess {
                                        saveBitmapToGallery(context, scope, editedPreview, getCleanTitle(currentWallpaper))
                                        showSetWallpaperDialog = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = {
                                    showSetWallpaperDialog = false
                                    applyEditedUsingSystem(context, scope, editedPreview) {
                                        editedBitmapToApply = null
                                        isEditing = false
                                        baseBitmap = null
                                    }
                                }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = null,
                                        tint = tokens.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "System picker",
                                        color = tokens.textSecondary,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                TextButton(onClick = { showSetWallpaperDialog = false }) {
                                    Text(
                                        text = "Keep editing",
                                        color = tokens.textPrimary,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Dialog(onDismissRequest = { showSetWallpaperDialog = false }) {
                    Surface(
                        shape = RoundedCornerShape(WallRadius.card),
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Apply wallpaper",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Choose where to set this image.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )

                            WallpaperOptionCard(
                                title = "Home screen",
                                subtext = "Set as launcher background",
                                icon = WallIcons.HomeOutlined
                            ) {
                                showSetWallpaperDialog = false
                                applyWallpaper(context, scope, currentWallpaper, WallpaperManager.FLAG_SYSTEM) {
                                    viewModel.recordAppliedWallpaper(currentWallpaper.fileName, WallpaperManager.FLAG_SYSTEM)
                                }
                            }

                            WallpaperOptionCard(
                                title = "Lock screen",
                                subtext = "Set as device lock wallpaper",
                                icon = Icons.Outlined.Lock
                            ) {
                                showSetWallpaperDialog = false
                                applyWallpaper(context, scope, currentWallpaper, WallpaperManager.FLAG_LOCK) {
                                    viewModel.recordAppliedWallpaper(currentWallpaper.fileName, WallpaperManager.FLAG_LOCK)
                                }
                            }

                            WallpaperOptionCard(
                                title = "Both screens",
                                subtext = "Apply to home and lock screens",
                                icon = WallIcons.Phone
                            ) {
                                showSetWallpaperDialog = false
                                applyWallpaper(
                                    context,
                                    scope,
                                    currentWallpaper,
                                    WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                                ) {
                                    viewModel.recordAppliedWallpaper(
                                        currentWallpaper.fileName,
                                        WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                                    )
                                }
                            }

                            WallpaperOptionCard(
                                title = "System picker",
                                subtext = "Hand off to system wallpaper app",
                                icon = Icons.AutoMirrored.Outlined.OpenInNew
                            ) {
                                showSetWallpaperDialog = false
                                applyUsingSystem(context, scope, currentWallpaper)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { showSetWallpaperDialog = false }) {
                                    Text(
                                        text = "Cancel",
                                        color = tokens.textSecondary,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Editor Overlay
        if (isEditing) {
            if (isBitmapLoading || baseBitmap == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.bg)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = {}
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = displayAccentColor)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Loading full resolution...",
                            color = tokens.textPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                WallpaperEditor(
                    bitmap = baseBitmap!!,
                    onCancel = {
                        isEditing = false
                        editedBitmapToApply = null
                        baseBitmap = null
                    },
                    onDone = { edited ->
                        editedBitmapToApply = edited
                        showSetWallpaperDialog = true
                    },
                    accentColor = displayAccentColor
                )
            }
        }
    }
}

private fun hdTargetSizeFor(context: Context, isDesktop: Boolean, isLowRamDevice: Boolean): Int {
    val dm = context.resources.displayMetrics
    val maxScreenPx = maxOf(dm.widthPixels, dm.heightPixels)
    val cap = when {
        isLowRamDevice && isDesktop -> 1800
        isLowRamDevice -> 1600
        isDesktop -> 2400
        else -> 2160
    }
    return maxScreenPx.coerceIn(1280, cap)
}

@Composable
private fun WallpaperPreviewStage(
    imageUrl: String,
    isHdLoaded: Boolean,
    hdTargetSize: Int,
    preferRgb565: Boolean,
    aspectRatio: Float,
    isDesktop: Boolean,
    isEdgeToEdge: Boolean,
    showProtectiveScrim: Boolean,
    placeholderMemoryKey: MemoryCache.Key?,
    hdMemoryKey: MemoryCache.Key?,
    onPreviewLoaded: (MemoryCache.Key?) -> Unit,
    contentDescription: String?,
    isFullScreen: Boolean,
    stagePadding: PaddingValues,
    scaleProvider: () -> Float,
    offsetProvider: () -> Offset,
    transformState: androidx.compose.foundation.gestures.TransformableState,
    showLikeAnimTrigger: Boolean,
    likeTint: Color,
    canSwipe: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSwipeUp: (() -> Unit)?,
    onSwipeDown: (() -> Unit)?,
    onDoubleTap: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val corner = if (isEdgeToEdge || isFullScreen) 0.dp else WallRadius.card

    val latestCanSwipe by rememberUpdatedState(canSwipe)
    val latestOnPrev by rememberUpdatedState(onPrev)
    val latestOnNext by rememberUpdatedState(onNext)
    val latestOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val latestOnSwipeDown by rememberUpdatedState(onSwipeDown)
    val latestScaleProvider by rememberUpdatedState(scaleProvider)
    val latestOffsetProvider by rememberUpdatedState(offsetProvider)

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalX = 0f
                    var totalY = 0f
                    var lockedAxis = 0
                    var triggeredUp = false
                    var triggeredDown = false

                    while (true) {
                        val event = awaitPointerEvent()
                        if (latestScaleProvider() > 1.05f || event.changes.count { it.pressed } > 1) {
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            if (lockedAxis == 1 && latestCanSwipe) {
                                if (totalX > 110f) latestOnPrev()
                                else if (totalX < -110f) latestOnNext()
                            } else if (lockedAxis == 2) {
                                if (!triggeredUp && totalY < -72f) latestOnSwipeUp?.invoke()
                                else if (!triggeredDown && totalY > 88f) latestOnSwipeDown?.invoke()
                            }
                            break
                        }

                        val delta = change.position - change.previousPosition
                        totalX += delta.x
                        totalY += delta.y

                        if (lockedAxis == 0) {
                            if (kotlin.math.abs(totalX) > touchSlop || kotlin.math.abs(totalY) > touchSlop) {
                                lockedAxis = if (kotlin.math.abs(totalX) >= kotlin.math.abs(totalY)) 1 else 2
                            }
                        }

                        if (lockedAxis == 1 && latestCanSwipe) {
                            change.consume()
                        } else if (lockedAxis == 2) {
                            val hasUp = latestOnSwipeUp != null && totalY < 0f
                            val hasDown = latestOnSwipeDown != null && totalY > 0f
                            if (hasUp || hasDown) {
                                change.consume()
                                if (!triggeredUp && hasUp && totalY < -72f) {
                                    triggeredUp = true
                                    latestOnSwipeUp?.invoke()
                                } else if (!triggeredDown && hasDown && totalY > 88f) {
                                    triggeredDown = true
                                    latestOnSwipeDown?.invoke()
                                }
                            }
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() },
                    onTap = { onTap() }
                )
            }
            .padding(stagePadding),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val maxW = constraints.maxWidth
                    val maxH = constraints.maxHeight
                    val targetW: Int
                    val targetH: Int
                    if (isEdgeToEdge || isFullScreen || maxH <= 0 || maxW <= 0) {
                        targetW = maxW
                        targetH = maxH
                    } else if (maxW.toFloat() / maxH.toFloat() <= aspectRatio) {
                        targetW = maxW
                        targetH = (maxW / aspectRatio).toInt().coerceIn(1, maxH)
                    } else {
                        targetH = maxH
                        targetW = (maxH * aspectRatio).toInt().coerceIn(1, maxW)
                    }
                    val placeable = measurable.measure(Constraints.fixed(targetW, targetH))
                    layout(targetW, targetH) {
                        placeable.placeRelative(0, 0)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(corner),
                color = tokens.bg,
                border = if (isEdgeToEdge || isFullScreen) null else BorderStroke(1.dp, tokens.border),
                shadowElevation = 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .transformable(
                            state = transformState,
                            canPan = { latestScaleProvider() > 1.02f }
                        )
                        .then(
                            if (showProtectiveScrim) {
                                Modifier.drawWithCache {
                                    val topEndY = size.height * 0.22f
                                    val bottomStartY = size.height * 0.70f
                                    val topScrim = Brush.verticalGradient(
                                        0.0f to Color(0x70000000),
                                        1.0f to Color.Transparent,
                                        startY = 0f,
                                        endY = topEndY
                                    )
                                    val bottomScrim = Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        1.0f to Color(0x78000000),
                                        startY = bottomStartY,
                                        endY = size.height
                                    )
                                    onDrawWithContent {
                                        drawContent()
                                        drawRect(
                                            brush = topScrim,
                                            topLeft = Offset.Zero,
                                            size = Size(size.width, topEndY)
                                        )
                                        drawRect(
                                            brush = bottomScrim,
                                            topLeft = Offset(0f, bottomStartY),
                                            size = Size(size.width, size.height - bottomStartY)
                                        )
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    val activePlaceholder = if (isHdLoaded) placeholderMemoryKey else null
                    val request = remember(imageUrl, isHdLoaded, activePlaceholder, hdMemoryKey, hdTargetSize, preferRgb565) {
                        ImageRequest.Builder(context)
                            .data(imageUrl)
                            .size(if (isHdLoaded) hdTargetSize else 1080)
                            .precision(Precision.INEXACT)
                            .allowHardware(!preferRgb565 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
                            .allowRgb565(preferRgb565)
                            .apply {
                                if (isHdLoaded) {
                                    if (activePlaceholder != null) {
                                        placeholderMemoryCacheKey(activePlaceholder)
                                    }
                                    if (hdMemoryKey != null) {
                                        memoryCacheKey(hdMemoryKey)
                                    }
                                    crossfade(220)
                                } else {
                                    crossfade(160)
                                }
                            }
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = contentDescription,
                        onSuccess = { state ->
                            if (!isHdLoaded) {
                                onPreviewLoaded(state.result.memoryCacheKey)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val currentScale = latestScaleProvider()
                                val currentOffset = latestOffsetProvider()
                                scaleX = currentScale
                                scaleY = currentScale
                                translationX = currentOffset.x
                                translationY = currentOffset.y
                            },
                        contentScale = if (isFullScreen && isDesktop) ContentScale.Fit else ContentScale.Crop
                    )
                }
            }

            AnimatedVisibility(
                visible = showLikeAnimTrigger,
                enter = scaleIn(WallMotion.PopSpring, initialScale = 0.4f) + fadeIn(tween(120, easing = WallEase)),
                exit = scaleOut(tween(200, easing = WallMotion.ExitEase), targetScale = 1.25f) + fadeOut(tween(180, easing = WallMotion.ExitEase))
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = likeTint,
                    modifier = Modifier.size(72.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingDetailIconButton(
    backdrop: LayerBackdrop?,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Color.White
) {
    val tokens = WallTheme.tokens
    val iconTint = when {
        backdrop == null -> tint
        tint == Color.White -> tokens.textPrimary
        else -> tokens.accent
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "detail_icon_press"
    )
    val animatedTint by animateColorAsState(
        targetValue = iconTint,
        animationSpec = WallMotion.ColorSpring,
        label = "detail_icon_tint"
    )
    Surface(
        onClick = feedbackClick(onClick),
        interactionSource = interactionSource,
        shape = CircleShape,
        color = if (backdrop == null) Color(0x75000000) else Color.Transparent,
        border = if (backdrop == null) BorderStroke(1.dp, Color(0x2EFFFFFF)) else null,
        modifier = Modifier
            .size(if (backdrop == null) 40.dp else 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .artworkGlass(backdrop, CircleShape, opacity = 0.72f, castShadow = false)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = animatedTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ResolutionPill(
    backdrop: LayerBackdrop?,
    resolution: String,
    isHdLoaded: Boolean,
    isHdLoading: Boolean,
    hdLoadFailed: Boolean,
    accentColor: Color,
    onToggleHd: () -> Unit
) {
    val foreground = if (backdrop == null) Color.White else WallTheme.tokens.textPrimary
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "res_pill_press"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHdLoaded) accentColor.copy(alpha = 0.65f) else Color(0x2EFFFFFF),
        animationSpec = WallMotion.ColorSpring,
        label = "res_pill_border"
    )
    Surface(
        onClick = feedbackClick(onToggleHd),
        interactionSource = interactionSource,
        shape = RoundedCornerShape(WallRadius.pill),
        color = if (backdrop == null) Color(0x75000000) else Color.Transparent,
        border = if (backdrop == null) BorderStroke(1.dp, borderColor) else null,
        modifier = Modifier
            .height(if (backdrop == null) 40.dp else 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .artworkGlass(backdrop, RoundedCornerShape(WallRadius.pill), opacity = 0.72f, castShadow = false)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = resolution,
                color = foreground,
                style = MaterialTheme.typography.labelMedium.tabular.copy(fontWeight = FontWeight.Medium)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp)
                    .background(foreground.copy(alpha = 0.22f))
            )
            if (isHdLoading) {
                CircularProgressIndicator(
                    color = accentColor,
                    strokeWidth = 1.8.dp,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.HighQuality,
                    contentDescription = when {
                        hdLoadFailed -> "Retry loading full resolution"
                        isHdLoaded -> "Full resolution active (tap to toggle)"
                        else -> "Standard preview (tap for full resolution)"
                    },
                    tint = when {
                        isHdLoaded -> accentColor
                        hdLoadFailed -> Color.White.copy(alpha = 0.45f)
                        else -> Color.White.copy(alpha = 0.72f)
                    },
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun DetailActionBar(
    isFavorite: Boolean,
    accentColor: Color,
    showFavoriteButton: Boolean,
    onEdit: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()
    val primaryLabel = if (layout.widthDp < 370.dp && showFavoriteButton) "Apply" else "Set wallpaper"
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WallCircleIconButton(
            icon = WallIcons.Edit,
            contentDescription = "Edit wallpaper",
            onClick = onEdit
        )
        WallCircleIconButton(
            icon = WallIcons.Share,
            contentDescription = "Share wallpaper",
            onClick = onShare
        )
        WallCircleIconButton(
            icon = WallIcons.Download,
            contentDescription = "Download wallpaper",
            onClick = onDownload
        )
        if (showFavoriteButton) {
            WallCircleIconButton(
                icon = if (isFavorite) WallIcons.HeartFilled else WallIcons.HeartOutlined,
                contentDescription = "Favorite",
                iconTint = if (isFavorite) accentColor else tokens.textPrimary,
                onClick = onFavorite
            )
        }

        WallPrimaryPillButton(
            text = primaryLabel,
            icon = WallIcons.Wallpaper,
            onClick = onApply,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialMetaStrip(
    wallpaper: Wallpaper,
    accentColor: Color
) {
    val tokens = WallTheme.tokens
    val author = wallpaper.data?.author
    val category = wallpaper.category.removePrefix("#").trim()
        .replaceFirstChar { it.titlecase(Locale.getDefault()) }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (category.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(WallRadius.pill),
                color = accentColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
            ) {
                Text(
                    text = category,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor
                )
            }
        }
        if (!author.isNullOrBlank()) {
            Box(
                modifier = Modifier.padding(vertical = 3.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "by $author",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WallpaperEditorialDetailsContent(
    currentWallpaper: Wallpaper,
    context: Context,
    displayAccentColor: Color,
    showAllTags: Boolean,
    similarWallpapers: List<Wallpaper>,
    onToggleAllTags: () -> Unit,
    onTagClick: (String) -> Unit,
    onNavigateToWallpaper: (Wallpaper) -> Unit,
    omitTitleHeader: Boolean = false
) {
    val tokens = WallTheme.tokens
    val haptic = LocalHapticFeedback.current

    if (!omitTitleHeader) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = getCleanTitle(currentWallpaper),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textPrimary
            )
            EditorialMetaStrip(wallpaper = currentWallpaper, accentColor = displayAccentColor)
        }
    }

    val desc = currentWallpaper.data?.sceneDescription
    if (!desc.isNullOrBlank()) {
        Text(
            text = desc,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = tokens.textPrimary.copy(alpha = 0.85f)
        )
    }

    val detailPairs = remember(currentWallpaper) {
        buildList {
            add("Resolution" to currentWallpaper.resolution.ifEmpty { "${currentWallpaper.width} × ${currentWallpaper.height}" })
            add("Orientation" to currentWallpaper.orientation.toTitleCase())
            currentWallpaper.data?.artStyle?.takeIf { it.isNotBlank() }?.let { add("Art style" to it.toTitleCase()) }
            currentWallpaper.data?.series?.takeIf { it.isNotBlank() }?.let { add("Series" to it.toTitleCase()) }
            currentWallpaper.data?.mood?.takeIf { it.isNotBlank() }?.let { add("Mood" to it.toTitleCase()) }
        }.chunked(2)
    }

    WallHairlineDivider()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        detailPairs.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { (label, value) ->
                    Surface(
                        shape = RoundedCornerShape(WallRadius.control),
                        color = tokens.control.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = label.uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 0.7.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = tokens.textSecondary
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium.tabular.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    val colors = remember(currentWallpaper.data?.primaryColors) {
        currentWallpaper.data?.primaryColors?.take(6) ?: emptyList()
    }
    if (colors.isNotEmpty()) {
        WallHairlineDivider()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WallSectionHeading(title = "Color palette", trailing = "Tap to copy")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, tokens.border, RoundedCornerShape(12.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                colors.forEach { hex ->
                    val swatchColor = remember(hex) { parseHexColor(hex, Color.Gray) }
                    val displayHex = remember(hex) { getDisplayHex(hex) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                copyToClipboard(context, "Hex code", "#$displayHex")
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(swatchColor)
                        )
                        Text(
                            text = displayHex.take(6),
                            style = MaterialTheme.typography.labelSmall.tabular.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = tokens.textSecondary,
                            maxLines = 1,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tokens.control)
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    val tags = currentWallpaper.data?.tags
    if (!tags.isNullOrEmpty()) {
        WallHairlineDivider()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WallSectionHeading(title = "Tags")
            val displayTags = if (showAllTags || tags.size <= 6) tags else tags.take(6)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayTags.forEach { tag ->
                    TagChip(label = tag, onClick = { onTagClick(tag) })
                }
                if (tags.size > 6) {
                    TagChip(
                        label = if (showAllTags) "Show less" else "+${tags.size - 6} more",
                        textColor = displayAccentColor,
                        onClick = onToggleAllTags
                    )
                }
            }
        }
    }

    if (similarWallpapers.isNotEmpty()) {
        WallHairlineDivider()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WallSectionHeading(title = "More like this")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(similarWallpapers, key = { it.fileName }, contentType = { "similar_card" }) { s ->
                    SimilarWallpaperCard(wallpaper = s, onClick = { onNavigateToWallpaper(s) })
                }
            }
        }
    }
}

@Composable
private fun WallpaperOptionCard(
    title: String,
    subtext: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    Surface(
        onClick = feedbackClick(onClick),
        shape = RoundedCornerShape(WallRadius.control),
        color = tokens.control,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(tokens.card, RoundedCornerShape(WallRadius.chip)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary
                )
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = tokens.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TagChip(
    label: String,
    textColor: Color? = null,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    Surface(
        onClick = feedbackClick(onClick),
        shape = RoundedCornerShape(WallRadius.pill),
        color = tokens.control,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier.height(30.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor ?: tokens.textPrimary
            )
        }
    }
}

@Composable
private fun SimilarWallpaperCard(
    wallpaper: Wallpaper,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val isDesktop = wallpaper.orientation.equals("Desktop", ignoreCase = true)
    val aspectRatio = remember(wallpaper.width, wallpaper.height, isDesktop) {
        if (wallpaper.width > 0 && wallpaper.height > 0) {
            (wallpaper.width.toFloat() / wallpaper.height.toFloat()).coerceIn(0.56f, 1.78f)
        } else {
            if (isDesktop) 16f / 10f else 9f / 16f
        }
    }
    val cardHeight = 152.dp
    val cardWidth = (cardHeight * aspectRatio).coerceIn(88.dp, 224.dp)
    val imageRequest = remember(wallpaper.cacheUrl, isDesktop) {
        ImageRequest.Builder(context)
            .data(wallpaper.cacheUrl)
            .size(if (isDesktop) 480 else 280, if (isDesktop) 300 else 500)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .crossfade(150)
            .build()
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "similar_press"
    )

    Column(
        modifier = Modifier
            .width(cardWidth)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = feedbackClick(onClick)
            ),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.control)
                .border(1.dp, tokens.border, RoundedCornerShape(14.dp))
        ) {
            AsyncImage(
                model = imageRequest,
                contentDescription = wallpaper.fileName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = getCleanTitle(wallpaper),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun getCleanTitle(wallpaper: Wallpaper): String {
    val metaTitle = wallpaper.data?.title
    if (!metaTitle.isNullOrBlank()) return metaTitle
    return wallpaper.fileName
        .substringBeforeLast(".")
        .replace("_", " ")
        .replace("-", " ")
        .split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
}

private fun String.toTitleCase(): String {
    return this.split(" ")
        .filter { it.isNotEmpty() }
        .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "$text copied", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
    }
}

private val NAMED_COLORS_HEX = mapOf(
    "red" to "E53935",
    "blue" to "1E88E5",
    "green" to "43A047",
    "black" to "1A1A1A",
    "white" to "FFFFFF",
    "gray" to "757575",
    "grey" to "757575",
    "yellow" to "FFEB3B",
    "orange" to "FF9800",
    "purple" to "8E24AA",
    "pink" to "E91E63",
    "brown" to "6D4C41",
    "cyan" to "00ACC1",
    "magenta" to "D81B60",
    "gold" to "FFD700",
    "beige" to "F5F5DC",
    "tan" to "D2B48C",
    "charcoal" to "2E2E2E",
    "navy" to "0D47A1",
    "teal" to "008080",
    "maroon" to "800000",
    "amber" to "FFC107",
    "silver" to "B0BEC5"
)

private fun parseHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    val trimmed = hex.trim().lowercase()
    val hexCode = NAMED_COLORS_HEX[trimmed] ?: trimmed.removePrefix("#")
    return try {
        Color(android.graphics.Color.parseColor("#$hexCode"))
    } catch (_: Exception) {
        fallback
    }
}

private fun getDisplayHex(hex: String): String {
    val trimmed = hex.trim()
    return NAMED_COLORS_HEX[trimmed.lowercase()] ?: trimmed.removePrefix("#").uppercase()
}

private fun findVibrantColor(colors: List<String>?): Color? {
    if (colors.isNullOrEmpty()) return null
    var maxScore = -1f
    var bestColor: Color? = null
    val hsl = FloatArray(3)
    for (hex in colors) {
        try {
            val parsedColor = parseHexColor(hex, Color.Transparent)
            if (parsedColor == Color.Transparent) continue
            ColorUtils.colorToHSL(parsedColor.toArgb(), hsl)
            val sat = hsl[1]
            val lgt = hsl[2]
            if (sat < 0.15f || lgt < 0.1f || lgt > 0.9f) continue
            val lgtFactor = if (lgt in 0.35f..0.7f) 1f else 1f - kotlin.math.abs(lgt - 0.525f) * 2.2f
            val score = sat * lgtFactor
            if (score > maxScore) {
                maxScore = score
                bestColor = parsedColor
            }
        } catch (_: Exception) {
        }
    }
    return bestColor
}

private fun extractVibrantAccent(bitmap: Bitmap): Color {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return Color(0xFFB4CBA4)
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

    var maxScore = -1f
    var best = android.graphics.Color.parseColor("#B4CBA4")
    val step = maxOf(1, minOf(w, h) / 30)
    val hsl = FloatArray(3)
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0

    for (y in 0 until h step step) {
        val rowOffset = y * w
        for (x in 0 until w step step) {
            val px = pixels[rowOffset + x]
            rSum += android.graphics.Color.red(px)
            gSum += android.graphics.Color.green(px)
            bSum += android.graphics.Color.blue(px)
            count++

            ColorUtils.colorToHSL(px, hsl)
            val sat = hsl[1]
            val lgt = hsl[2]
            if (sat < 0.15f || lgt < 0.12f || lgt > 0.88f) continue
            val lgtFactor = 1.0f - kotlin.math.abs(lgt - 0.5f) * 1.2f
            val score = sat * lgtFactor
            if (score > maxScore) {
                maxScore = score
                best = px
            }
        }
    }

    if (maxScore < 0.05f && count > 0) {
        best = android.graphics.Color.rgb(
            (rSum / count).toInt(),
            (gSum / count).toInt(),
            (bSum / count).toInt()
        )
    }

    return Color(best)
}

private fun downloadWallpaper(context: Context, wallpaper: Wallpaper) {
    try {
        val url = wallpaper.mainUrl
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(wallpaper.data?.title ?: wallpaper.fileName)
            .setDescription("Downloading from Wallwidgy")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "Wallwidgy/${wallpaper.fileMainName}")
        (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        Toast.makeText(context, "Download started", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Download failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun shareWallpaper(context: Context, wallpaper: Wallpaper) {
    try {
        val url = wallpaper.mainUrl
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, url)
                },
                "Share wallpaper"
            )
        )
    } catch (_: Exception) {
        Toast.makeText(context, "Share failed", Toast.LENGTH_SHORT).show()
    }
}

private suspend fun loadBoundedOriginalBitmap(context: Context, url: String): Bitmap? {
    return withContext(Dispatchers.IO) {
        val (targetW, targetH) = com.notayan.wallwidgy.wallpaper.WallpaperSetter.resolveFixedDisplaySize(context)
        val req = ImageRequest.Builder(context)
            .data(url)
            .size(targetW, targetH)
            .scale(Scale.FILL)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val res = runCatching { context.imageLoader.execute(req) }.getOrNull()
        if (res is SuccessResult) (res.drawable as? BitmapDrawable)?.bitmap else null
    }
}

private fun applyWallpaper(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    wallpaper: Wallpaper,
    flags: Int,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        try {
            val bmp = loadBoundedOriginalBitmap(context, wallpaper.mainUrl)
            if (bmp != null) {
                applyEditedWallpaper(context, scope, bmp, flags, onComplete)
            } else {
                Toast.makeText(context, "Failed to load wallpaper image", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun applyUsingSystem(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    wallpaper: Wallpaper
) {
    Toast.makeText(context, "Preparing system picker...", Toast.LENGTH_SHORT).show()
    scope.launch {
        try {
            val bmp = loadBoundedOriginalBitmap(context, wallpaper.mainUrl)
            if (bmp != null) {
                applyBitmapWithSystemPicker(context, bmp, "temp_wallpaper.jpg") {}
            } else {
                Toast.makeText(context, "Failed to load wallpaper image", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

private suspend fun applyBitmapWithSystemPicker(
    context: Context,
    bitmap: Bitmap,
    cacheFileName: String,
    onComplete: () -> Unit
) {
    val intent = withContext(Dispatchers.IO) {
        val cacheFile = java.io.File(context.cacheDir, cacheFileName)
        java.io.FileOutputStream(cacheFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "com.notayan.wallwidgy.fileprovider",
            cacheFile
        )
        Intent(Intent.ACTION_ATTACH_DATA).apply {
            setDataAndType(uri, "image/*")
            putExtra("mimeType", "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    context.startActivity(Intent.createChooser(intent, "Set as wallpaper"))
    onComplete()
}

private fun saveBitmapToGallery(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    bitmap: Bitmap,
    title: String
) {
    Toast.makeText(context, "Saving image...", Toast.LENGTH_SHORT).show()
    scope.launch(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val imageCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                android.provider.MediaStore.Images.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val cleanFileName = "${title.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${System.currentTimeMillis()}.jpg"
            val imageDetails = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, cleanFileName)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Wallwidgy")
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val imageUri = resolver.insert(imageCollection, imageDetails)
            if (imageUri != null) {
                resolver.openOutputStream(imageUri).use { out ->
                    if (out != null) bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    imageDetails.clear()
                    imageDetails.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(imageUri, imageDetails, null, null)
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Saved to Pictures/Wallwidgy", Toast.LENGTH_SHORT).show()
                }
            } else {
                throw Exception("Failed to insert media store row")
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

private fun applyEditedWallpaper(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    bitmap: Bitmap,
    flags: Int,
    onComplete: () -> Unit
) {
    scope.launch {
        try {
            withContext(Dispatchers.IO) {
                com.notayan.wallwidgy.wallpaper.WallpaperSetter.applyFixedWallpaper(
                    context = context,
                    bitmap = bitmap,
                    flags = flags
                )
            }
            Toast.makeText(context, "Wallpaper applied", Toast.LENGTH_SHORT).show()
            onComplete()
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to apply: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun applyEditedUsingSystem(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    bitmap: Bitmap,
    onComplete: () -> Unit
) {
    Toast.makeText(context, "Preparing system picker...", Toast.LENGTH_SHORT).show()
    scope.launch {
        try {
            applyBitmapWithSystemPicker(context, bitmap, "temp_edited_wallpaper.jpg", onComplete)
        } catch (e: Exception) {
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
