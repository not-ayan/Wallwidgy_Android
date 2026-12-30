package com.notayan.wallwidgy.ui.screens

import android.app.Activity
import android.app.ActivityManager
import android.app.DownloadManager
import android.app.WallpaperManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.imageLoader
import coil.memory.MemoryCache
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import com.notayan.wallwidgy.auth.AuthState
import com.notayan.wallwidgy.community.COMMUNITY_REPORT_REASONS
import com.notayan.wallwidgy.community.CommunitySubmission
import com.notayan.wallwidgy.community.cleanedMetadataItems
import com.notayan.wallwidgy.community.formatFileSize
import com.notayan.wallwidgy.community.needsAuthHeaderForUrl
import com.notayan.wallwidgy.community.parseHexColorOrNull
import com.notayan.wallwidgy.community.resolveMediaUrl
import com.notayan.wallwidgy.ui.components.feedbackClick
import com.notayan.wallwidgy.ui.components.artworkGlass
import com.notayan.wallwidgy.ui.components.captureGlass
import com.notayan.wallwidgy.ui.components.rememberGlassBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallHairlineCard
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallMotion
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallSecondaryPillButton
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityWallpaperDetailScreen(
    viewModel: WallpaperViewModel,
    onBack: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val withGalleryAccess = rememberGalleryWriteRequest()
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val layout = rememberWallLayout()
    val config = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val client = viewModel.communityClient

    val items by viewModel.communityDetailList.collectAsState()
    val selectedId by viewModel.selectedCommunityId.collectAsState()
    val authState by viewModel.authState.collectAsState()
    val applyingSlotId by viewModel.applyingSetupSlotId.collectAsState()
    val isAdmin = (authState as? AuthState.SignedIn)?.snapshot?.user?.isAdmin == true

    var currentIndex by remember(selectedId, items) {
        mutableIntStateOf(
            items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
        )
    }
    val current = items.getOrNull(currentIndex)
    if (current == null) {
        var didPop by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (!didPop) {
                didPop = true
                onBack()
            }
        }
        return
    }

    var mediaToken by remember { mutableStateOf<String?>(client.cachedMediaAccessToken()) }
    LaunchedEffect(Unit) {
        mediaToken = client.getMediaAccessToken()
    }

    val isLowRamDevice = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true || Runtime.getRuntime().maxMemory() <= 256L * 1024L * 1024L
    }
    val density = LocalDensity.current
    val decodeWidth = remember(config.screenWidthDp, density) {
        (config.screenWidthDp * density.density).roundToInt().coerceAtLeast(720)
    }
    val decodeHeight = remember(config.screenHeightDp, density) {
        (config.screenHeightDp * density.density).roundToInt().coerceAtLeast(720)
    }

    val thumbUrl = remember(current.thumbUrl, client.baseUrl) {
        resolveMediaUrl(current.thumbUrl, client.baseUrl)
    }
    val fullUrl = remember(current.fullUrl, client.baseUrl) {
        resolveMediaUrl(current.fullUrl, client.baseUrl)
    }

    var isHdLoaded by remember(current.id) { mutableStateOf(fullUrl == thumbUrl) }
    var isHdLoading by remember(current.id) { mutableStateOf(fullUrl != thumbUrl) }
    var hdMemoryKey by remember(current.id) { mutableStateOf<MemoryCache.Key?>(null) }
    var isSheetExpanded by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }
    var showSetWallpaperDialog by remember { mutableStateOf(false) }
    var showReportForm by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("copyright") }
    var reportDetails by remember { mutableStateOf("") }
    var showLikeAnimTrigger by remember { mutableStateOf(false) }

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
    val sheetBackProgress = remember { Animatable(0f) }
    var predictiveBackSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    PredictiveBackHandler(enabled = true) { progressFlow ->
        val hasBlockingOverlay = showSetWallpaperDialog || isZoomed || isFullScreen
        val sheetOnly = !hasBlockingOverlay && isSheetExpanded && !layout.isWide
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
                isZoomed -> {
                    scale = 1f
                    offset = Offset.Zero
                }
                isFullScreen -> isFullScreen = false
                sheetOnly -> {
                    isSheetExpanded = false
                    sheetBackProgress.snapTo(0f)
                }
                else -> onBack()
            }
        } catch (_: CancellationException) {
            if (sheetOnly) {
                sheetBackProgress.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 420f))
            } else {
                predictiveBackProgress.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 420f))
            }
        }
    }

    LaunchedEffect(currentIndex) {
        isSheetExpanded = false
        showReportForm = false
        scale = 1f
        offset = Offset.Zero
    }

    LaunchedEffect(showLikeAnimTrigger) {
        if (showLikeAnimTrigger) {
            delay(650)
            showLikeAnimTrigger = false
        }
    }

    // Immersive bars in fullscreen matching WallpaperDetailScreen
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

    val onDownloadWallpaper: () -> Unit = {
        withGalleryAccess {
            scope.launch { client.recordDownload(current.id) }
            downloadCommunityWallpaper(context, current, fullUrl, mediaToken)
        }
    }

    // Progressive HD load: starts at once, decodes to screen size, shares memory key with the viewer
    LaunchedEffect(current.id, fullUrl, thumbUrl, mediaToken) {
        if (fullUrl == thumbUrl) {
            isHdLoaded = true
            isHdLoading = false
            return@LaunchedEffect
        }
        if (needsAuthHeaderForUrl(fullUrl) && mediaToken.isNullOrBlank()) {
            isHdLoading = true
            return@LaunchedEffect
        }
        isHdLoaded = false
        isHdLoading = true
        val req = ImageRequest.Builder(context)
            .data(fullUrl)
            .size(decodeWidth, decodeHeight)
            .memoryCacheKey(fullUrl)
            .apply {
                if (needsAuthHeaderForUrl(fullUrl) && !mediaToken.isNullOrBlank()) {
                    addHeader("Authorization", "Bearer $mediaToken")
                }
            }
            .precision(Precision.INEXACT)
            .allowRgb565(isLowRamDevice)
            .build()
        val result = withContext(Dispatchers.IO) {
            runCatching { context.imageLoader.execute(req) }.getOrNull()
        }
        if (result is SuccessResult) {
            hdMemoryKey = result.memoryCacheKey
            isHdLoaded = true
        }
        isHdLoading = false
    }

    // Warm the previous and next thumbnails so swiping shows the artwork without a wait
    LaunchedEffect(items, currentIndex, mediaToken) {
        val loader = context.imageLoader
        listOf(currentIndex - 1, currentIndex + 1).forEach { idx ->
            val neighbor = items.getOrNull(idx) ?: return@forEach
            val url = resolveMediaUrl(neighbor.thumbUrl, client.baseUrl)
            val needsAuth = needsAuthHeaderForUrl(url)
            if (needsAuth && mediaToken.isNullOrBlank()) return@forEach
            val isDesktop = neighbor.orientation.equals("Desktop", ignoreCase = true)
            val req = ImageRequest.Builder(context)
                .data(url)
                .memoryCacheKey(url)
                .size(if (isDesktop) 540 else 340, if (isDesktop) 340 else 600)
                .apply {
                    if (needsAuth) addHeader("Authorization", "Bearer $mediaToken")
                }
                .precision(Precision.INEXACT)
                .allowRgb565(isLowRamDevice)
                .build()
            loader.enqueue(req)
        }
    }

    val displayAccentColor = remember(current.primaryColors, tokens.accent, tokens.frostedGlass) {
        if (tokens.frostedGlass) return@remember tokens.accent
        current.primaryColors.firstNotNullOfOrNull { parseHexColorOrNull(it)?.let { c -> Color(c) } }
            ?: tokens.accent
    }

    val goPrev: () -> Unit = {
        if (currentIndex > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentIndex--
        }
    }
    val goNext: () -> Unit = {
        if (currentIndex < items.lastIndex) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentIndex++
        }
    }
    val toggleLike: () -> Unit = {
        if (current.status == "approved") {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scope.launch {
                client.toggleLike(current.id).onSuccess { likeRes ->
                    viewModel.updateCommunityItem(
                        current.copy(likedByMe = likeRes.liked, likeCount = likeRes.likeCount)
                    )
                }
            }
        }
    }

    val expandedDockHeight = (config.screenHeightDp * 0.72f).dp.coerceIn(400.dp, 640.dp)

    val artworkBackdrop = rememberGlassBackdrop(tokens.frostedGlass)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg)
            .graphicsLayer {
                val p = predictiveBackProgress.value
                if (p > 0f) {
                    val scaleDown = 1f - (p * 0.09f)
                    scaleX = scaleDown
                    scaleY = scaleDown
                    val edgeSign = if (predictiveBackSwipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
                    translationX = edgeSign * p * 56.dp.toPx()
                    alpha = 1f - (p * 0.14f)
                }
            }
    ) {
        if (layout.isWide && !isFullScreen) {
            // Tablet / Foldable / Landscape split-pane inspector matching WallpaperDetailScreen
            val inspectorWidth = if (layout.isExpanded) 420.dp else 350.dp
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color.Black)
                ) {
                    CommunityArtworkStage(
                        current = current,
                        currentIndex = currentIndex,
                        baseUrl = client.baseUrl,
                        mediaToken = mediaToken,
                        isHdLoaded = isHdLoaded,
                        hdMemoryKey = hdMemoryKey,
                        isLowRamDevice = isLowRamDevice,
                        scaleProvider = { scale },
                        offsetProvider = { offset },
                        transformState = transformState,
                        showLikeAnimTrigger = showLikeAnimTrigger,
                        likeTint = displayAccentColor,
                        canSwipeHorizontal = items.size > 1 && !isZoomed,
                        onPrev = goPrev,
                        onNext = goNext,
                        onSwipeUp = null,
                        onSwipeDown = null,
                        onDoubleTap = {
                            if (current.status == "approved" && !isZoomed) {
                                if (!current.likedByMe) toggleLike()
                                showLikeAnimTrigger = true
                            } else {
                                scale = if (isZoomed) 1f else 2.2f
                                offset = Offset.Zero
                            }
                        },
                        onTap = { isFullScreen = true },
                        modifier = Modifier.fillMaxSize().captureGlass(artworkBackdrop, Color.Black)
                    )

                    // Top Floating Controls on Left Stage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CommunityFloatingIconButton(
                            backdrop = artworkBackdrop,
                            icon = WallIcons.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                        CommunityResolutionPill(
                            backdrop = artworkBackdrop,
                            resolution = "${current.width} × ${current.height}",
                            isHdLoaded = isHdLoaded,
                            isHdLoading = isHdLoading,
                            accentColor = displayAccentColor
                        )
                        if (items.size > 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CommunityFloatingIconButton(
                                    backdrop = artworkBackdrop,
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous",
                                    enabled = currentIndex > 0,
                                    onClick = goPrev
                                )
                                CommunityFloatingIconButton(
                                    backdrop = artworkBackdrop,
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next",
                                    enabled = currentIndex < items.lastIndex,
                                    onClick = goNext
                                )
                            }
                        } else {
                            Spacer(Modifier.width(40.dp))
                        }
                    }

                    // Zoom Reset Pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isZoomed,
                        enter = fadeIn(tween(160, easing = WallEase)) + scaleIn(WallMotion.PopSpring, initialScale = 0.86f),
                        exit = fadeOut(tween(120, easing = WallMotion.ExitEase)) + scaleOut(tween(140, easing = WallMotion.ExitEase), targetScale = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 66.dp)
                    ) {
                        Surface(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            },
                            shape = RoundedCornerShape(WallRadius.pill),
                            color = Color(0x9E000000),
                            border = BorderStroke(1.dp, displayAccentColor.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = zoomLabel,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium.tabular,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Right Inspector Pane
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(tokens.border)
                )
                Column(
                    modifier = Modifier
                        .width(inspectorWidth)
                        .fillMaxHeight()
                        .background(tokens.card)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 21.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = tokens.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${current.author.name} · ${current.width}×${current.height} · ${formatFileSize(current.fileSize)}",
                            style = MaterialTheme.typography.bodySmall.tabular,
                            color = tokens.textSecondary
                        )
                    }

                    CommunityPrimaryActionsRow(
                        current = current,
                        applyingSlotId = applyingSlotId,
                        accentColor = displayAccentColor,
                        onSetWallpaper = { showSetWallpaperDialog = true },
                        onToggleLike = toggleLike,
                        onDownload = onDownloadWallpaper
                    )

                    WallHairlineDivider()

                    CommunityEditorialDetailsBody(
                        current = current,
                        isAdmin = isAdmin,
                        showReportForm = showReportForm,
                        reportReason = reportReason,
                        reportDetails = reportDetails,
                        onToggleReport = { showReportForm = !showReportForm },
                        onReportReasonChange = { reportReason = it },
                        onReportDetailsChange = { reportDetails = it },
                        onDownload = onDownloadWallpaper,
                        onDelete = {
                            scope.launch {
                                client.deleteSubmission(current.id).onSuccess {
                                    viewModel.removeCommunityItem(current.id)
                                    Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                                    onBack()
                                }.onFailure {
                                    Toast.makeText(context, it.message ?: "Delete failed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onSendReport = {
                            scope.launch {
                                client.reportSubmission(
                                    current.id,
                                    reportReason,
                                    reportDetails.trim().takeIf { it.isNotEmpty() }
                                ).onSuccess { res ->
                                    showReportForm = false
                                    reportDetails = ""
                                    if (res.autoHidden) {
                                        viewModel.removeCommunityItem(current.id)
                                        Toast.makeText(context, "Reported and queued for review", Toast.LENGTH_SHORT).show()
                                        onBack()
                                    } else {
                                        Toast.makeText(context, "Report sent", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    )
                }
            }
        } else {
            // Compact Phone + Fullscreen Viewer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                CommunityArtworkStage(
                    current = current,
                    currentIndex = currentIndex,
                    baseUrl = client.baseUrl,
                    mediaToken = mediaToken,
                    isHdLoaded = isHdLoaded,
                    hdMemoryKey = hdMemoryKey,
                    isLowRamDevice = isLowRamDevice,
                    scaleProvider = { scale },
                    offsetProvider = { offset },
                    transformState = transformState,
                    showLikeAnimTrigger = showLikeAnimTrigger,
                    likeTint = displayAccentColor,
                    canSwipeHorizontal = items.size > 1 && !isZoomed,
                    onPrev = goPrev,
                    onNext = goNext,
                    onSwipeUp = {
                        if (isFullScreen) isFullScreen = false
                        if (!isSheetExpanded) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isSheetExpanded = true
                        }
                    },
                    onSwipeDown = {
                        if (isSheetExpanded) {
                            isSheetExpanded = false
                        } else if (!isFullScreen) {
                            onBack()
                        }
                    },
                    onDoubleTap = {
                        if (current.status == "approved" && !isZoomed) {
                            if (!current.likedByMe) toggleLike()
                            showLikeAnimTrigger = true
                        } else {
                            scale = if (isZoomed) 1f else 2.4f
                            offset = Offset.Zero
                        }
                    },
                    onTap = {
                        if (isSheetExpanded) isSheetExpanded = false
                        else isFullScreen = !isFullScreen
                    },
                    modifier = Modifier.fillMaxSize().captureGlass(artworkBackdrop, Color.Black)
                )

                // Top Floating Controls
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CommunityFloatingIconButton(
                            backdrop = artworkBackdrop,
                            icon = WallIcons.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )

                        CommunityResolutionPill(
                            backdrop = artworkBackdrop,
                            resolution = "${current.width} × ${current.height}",
                            isHdLoaded = isHdLoaded,
                            isHdLoading = isHdLoading,
                            accentColor = displayAccentColor
                        )

                        if (current.status == "approved") {
                            CommunityFloatingIconButton(
                                backdrop = artworkBackdrop,
                                icon = if (current.likedByMe) WallIcons.HeartFilled else WallIcons.HeartOutlined,
                                contentDescription = if (current.likedByMe) "Unlike" else "Like",
                                tint = if (current.likedByMe) displayAccentColor else Color.White,
                                onClick = toggleLike
                            )
                        } else {
                            Spacer(Modifier.width(40.dp))
                        }
                    }
                }

                // Floating Zoom Reset Pill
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

                // Dimmed scrim behind expanded sheet
                AnimatedVisibility(
                    visible = !isFullScreen && isSheetExpanded,
                    enter = fadeIn(tween(220, easing = WallMotion.MoveEase)),
                    exit = fadeOut(tween(160, easing = WallMotion.ExitEase)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.52f))
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                onClick = { isSheetExpanded = false }
                            )
                    )
                }

                // Compact Floating Bottom Dock (drag up or tap Details to expand)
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
                        color = if (artworkBackdrop == null) tokens.card.copy(alpha = 0.92f) else Color.Transparent,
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
                                        .background(tokens.textSecondary.copy(alpha = 0.30f))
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
                                        text = current.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${current.author.name} · ${current.category} · ${formatFileSize(current.fileSize)}",
                                        style = MaterialTheme.typography.bodySmall.tabular,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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

                            CommunityPrimaryActionsRow(
                                current = current,
                                applyingSlotId = applyingSlotId,
                                accentColor = displayAccentColor,
                                onSetWallpaper = { showSetWallpaperDialog = true },
                                onToggleLike = toggleLike,
                                onDownload = onDownloadWallpaper
                            )
                        }
                    }
                }

                // Expanded Editorial Details Sheet (wraps content snugly up to expandedDockHeight)
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isFullScreen && isSheetExpanded,
                    enter = fadeIn(tween(200, easing = WallEase)) + slideInVertically(WallMotion.SheetSpring) { it },
                    exit = fadeOut(tween(140, easing = WallMotion.ExitEase)) + slideOutVertically(tween(190, easing = WallMotion.ExitEase)) { it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .widthIn(max = 580.dp)
                        .fillMaxWidth()
                        .heightIn(max = expandedDockHeight)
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
                        modifier = Modifier.fillMaxWidth().artworkGlass(artworkBackdrop, RoundedCornerShape(26.dp), broadSurface = true, opacity = 0.68f),
                        shape = RoundedCornerShape(26.dp),
                        color = if (artworkBackdrop == null) tokens.card else Color.Transparent,
                        border = if (artworkBackdrop == null) BorderStroke(1.dp, tokens.borderStrong) else null,
                        shadowElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                                    .nestedScroll(dismissOnPullNestedConnection)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(sheetScrollState)
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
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
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = current.title,
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontSize = 21.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = tokens.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${current.author.name} · ${current.width}×${current.height} · ${formatFileSize(current.fileSize)}",
                                                    style = MaterialTheme.typography.bodySmall.tabular,
                                                    color = tokens.textSecondary
                                                )
                                            }
                                            WallCircleIconButton(
                                                icon = Icons.Outlined.KeyboardArrowDown,
                                                contentDescription = "Collapse details",
                                                onClick = { isSheetExpanded = false }
                                            )
                                        }
                                    }

                                    CommunityEditorialDetailsBody(
                                        current = current,
                                        isAdmin = isAdmin,
                                        showReportForm = showReportForm,
                                        reportReason = reportReason,
                                        reportDetails = reportDetails,
                                        onToggleReport = { showReportForm = !showReportForm },
                                        onReportReasonChange = { reportReason = it },
                                        onReportDetailsChange = { reportDetails = it },
                                        onDownload = onDownloadWallpaper,
                                        onDelete = {
                                            scope.launch {
                                                client.deleteSubmission(current.id).onSuccess {
                                                    viewModel.removeCommunityItem(current.id)
                                                    Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                                                    onBack()
                                                }.onFailure {
                                                    Toast.makeText(context, it.message ?: "Delete failed", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        onSendReport = {
                                            scope.launch {
                                                client.reportSubmission(
                                                    current.id,
                                                    reportReason,
                                                    reportDetails.trim().takeIf { it.isNotEmpty() }
                                                ).onSuccess { res ->
                                                    showReportForm = false
                                                    reportDetails = ""
                                                    if (res.autoHidden) {
                                                        viewModel.removeCommunityItem(current.id)
                                                        Toast.makeText(context, "Reported and queued for review", Toast.LENGTH_SHORT).show()
                                                        onBack()
                                                    } else {
                                                        Toast.makeText(context, "Report sent", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            WallHairlineDivider()
                            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                                CommunityPrimaryActionsRow(
                                    current = current,
                                    applyingSlotId = applyingSlotId,
                                    accentColor = displayAccentColor,
                                    onSetWallpaper = { showSetWallpaperDialog = true },
                                    onToggleLike = toggleLike,
                                    onDownload = onDownloadWallpaper
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSetWallpaperDialog) {
        Dialog(onDismissRequest = { showSetWallpaperDialog = false }) {
            Surface(
                shape = RoundedCornerShape(WallRadius.card),
                color = tokens.card,
                border = BorderStroke(1.dp, tokens.borderStrong)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Set wallpaper",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                    WallSecondaryPillButton(
                        text = "Home screen",
                        icon = Icons.Outlined.Home,
                        onClick = {
                            showSetWallpaperDialog = false
                            scope.launch { client.recordDownload(current.id) }
                            viewModel.applySetupWallpaper(context, "community_${current.id}_home", fullUrl, WallpaperManager.FLAG_SYSTEM)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    WallSecondaryPillButton(
                        text = "Lock screen",
                        icon = Icons.Outlined.Lock,
                        onClick = {
                            showSetWallpaperDialog = false
                            scope.launch { client.recordDownload(current.id) }
                            viewModel.applySetupWallpaper(context, "community_${current.id}_lock", fullUrl, WallpaperManager.FLAG_LOCK)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    WallPrimaryPillButton(
                        text = "Both screens",
                        icon = WallIcons.Wallpaper,
                        onClick = {
                            showSetWallpaperDialog = false
                            scope.launch { client.recordDownload(current.id) }
                            viewModel.applySetupWallpaper(context, "community_${current.id}_both", fullUrl, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunityArtworkStage(
    current: CommunitySubmission,
    currentIndex: Int,
    baseUrl: String,
    mediaToken: String?,
    isHdLoaded: Boolean,
    hdMemoryKey: MemoryCache.Key?,
    isLowRamDevice: Boolean,
    scaleProvider: () -> Float,
    offsetProvider: () -> Offset,
    transformState: androidx.compose.foundation.gestures.TransformableState,
    showLikeAnimTrigger: Boolean,
    likeTint: Color,
    canSwipeHorizontal: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSwipeUp: (() -> Unit)?,
    onSwipeDown: (() -> Unit)?,
    onDoubleTap: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestScale by rememberUpdatedState(scaleProvider)
    val latestCanSwipeH by rememberUpdatedState(canSwipeHorizontal)
    val latestOnPrev by rememberUpdatedState(onPrev)
    val latestOnNext by rememberUpdatedState(onNext)
    val latestOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val latestOnSwipeDown by rememberUpdatedState(onSwipeDown)

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalX = 0f
                    var totalY = 0f
                    var lockedAxis = 0 // 0=none, 1=horizontal, 2=vertical
                    var triggeredUp = false
                    var triggeredDown = false
                    while (true) {
                        val event = awaitPointerEvent()
                        if (latestScale() > 1.05f || event.changes.count { it.pressed } > 1) {
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            if (lockedAxis == 1 && latestCanSwipeH) {
                                if (totalX > 100f) latestOnPrev()
                                else if (totalX < -100f) latestOnNext()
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
                            if (abs(totalX) > touchSlop || abs(totalY) > touchSlop) {
                                lockedAxis = if (abs(totalX) >= abs(totalY)) 1 else 2
                            }
                        }

                        if (lockedAxis == 1 && latestCanSwipeH) {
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
            .transformable(
                state = transformState,
                canPan = { latestScale() > 1.02f }
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = currentIndex to current,
            contentKey = { it.second.id },
            transitionSpec = {
                val dir = if (targetState.first >= initialState.first) 1 else -1
                (fadeIn(tween(220, easing = WallEase)) +
                    slideInHorizontally(WallMotion.SpatialSpring) { dir * (it / 4) }) togetherWith
                    (fadeOut(tween(150, easing = WallMotion.ExitEase)) +
                        slideOutHorizontally(tween(180, easing = WallMotion.ExitEase)) { -dir * (it / 4) })
            },
            label = "community_artwork_slide"
        ) { (_, item) ->
            val itemThumbUrl = remember(item.thumbUrl, baseUrl) {
                resolveMediaUrl(item.thumbUrl, baseUrl)
            }
            val itemFullUrl = remember(item.fullUrl, baseUrl) {
                resolveMediaUrl(item.fullUrl, baseUrl)
            }
            val thumbNeedsAuth = needsAuthHeaderForUrl(itemThumbUrl)
            val thumbReq = remember(itemThumbUrl, mediaToken, thumbNeedsAuth, isLowRamDevice, context) {
                ImageRequest.Builder(context)
                    .data(if (thumbNeedsAuth && mediaToken.isNullOrBlank()) null else itemThumbUrl)
                    .memoryCacheKey(itemThumbUrl)
                    .apply {
                        if (thumbNeedsAuth && !mediaToken.isNullOrBlank()) {
                            addHeader("Authorization", "Bearer $mediaToken")
                        }
                    }
                    .precision(Precision.INEXACT)
                    .allowRgb565(isLowRamDevice)
                    .build()
            }
            val fullNeedsAuth = needsAuthHeaderForUrl(itemFullUrl)
            val fullReq = remember(itemFullUrl, mediaToken, fullNeedsAuth, isLowRamDevice, context) {
                ImageRequest.Builder(context)
                    .data(if (fullNeedsAuth && mediaToken.isNullOrBlank()) null else itemFullUrl)
                    .memoryCacheKey(itemFullUrl)
                    .apply {
                        if (fullNeedsAuth && !mediaToken.isNullOrBlank()) {
                            addHeader("Authorization", "Bearer $mediaToken")
                        }
                    }
                    .precision(Precision.INEXACT)
                    .allowRgb565(isLowRamDevice)
                    .crossfade(160)
                    .build()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = scaleProvider()
                        val o = offsetProvider()
                        scaleX = s
                        scaleY = s
                        translationX = o.x
                        translationY = o.y
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = thumbReq,
                    contentDescription = item.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                if (item.id == current.id && isHdLoaded) {
                    AsyncImage(
                        model = fullReq,
                        contentDescription = item.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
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

@Composable
private fun CommunityPrimaryActionsRow(
    current: CommunitySubmission,
    applyingSlotId: String?,
    accentColor: Color,
    onSetWallpaper: () -> Unit,
    onToggleLike: () -> Unit,
    onDownload: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (current.status == "approved") {
            WallPrimaryPillButton(
                text = if (applyingSlotId?.startsWith("community_${current.id}") == true) "Applying..." else "Set wallpaper",
                icon = WallIcons.Wallpaper,
                enabled = applyingSlotId == null,
                onClick = onSetWallpaper,
                modifier = Modifier.weight(1f)
            )
            val tint by animateColorAsState(
                targetValue = if (current.likedByMe) accentColor else WallTheme.tokens.textPrimary,
                animationSpec = WallMotion.ColorSpring,
                label = "community_like_tint"
            )
            val tokens = WallTheme.tokens
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.92f else 1f,
                animationSpec = WallMotion.PressSpring,
                label = "community_like_press"
            )
            Surface(
                onClick = onToggleLike,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(WallRadius.pill),
                color = if (current.likedByMe) accentColor.copy(alpha = 0.14f) else tokens.control,
                border = BorderStroke(
                    1.dp,
                    if (current.likedByMe) accentColor.copy(alpha = 0.36f) else tokens.border
                ),
                modifier = Modifier
                    .height(46.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (current.likedByMe) WallIcons.HeartFilled else WallIcons.HeartOutlined,
                        contentDescription = if (current.likedByMe) "Unlike" else "Like",
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = current.likeCount.toString(),
                        style = MaterialTheme.typography.labelLarge.tabular.copy(fontWeight = FontWeight.Medium),
                        color = tint
                    )
                }
            }
        } else {
            WallPrimaryPillButton(
                text = "Download",
                icon = WallIcons.Download,
                onClick = onDownload,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunityEditorialDetailsBody(
    current: CommunitySubmission,
    isAdmin: Boolean,
    showReportForm: Boolean,
    reportReason: String,
    reportDetails: String,
    onToggleReport: () -> Unit,
    onReportReasonChange: (String) -> Unit,
    onReportDetailsChange: (String) -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onSendReport: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (!current.description.isNullOrBlank()) {
            Text(
                text = current.description,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }

        if (current.status == "rejected" && !current.rejectReason.isNullOrBlank()) {
            Text(
                text = "Rejected: ${current.rejectReason}",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.danger
            )
        }

        if (current.primaryColors.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Color palette",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "Tap to copy",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary.copy(alpha = 0.72f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, tokens.border, RoundedCornerShape(12.dp)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    current.primaryColors.take(6).forEach { hex ->
                        val parsed = parseHexColorOrNull(hex)
                        val swatchColor = if (parsed != null) Color(parsed) else tokens.control
                        val labelHex = hex.removePrefix("#").uppercase()
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Color", "#$labelHex"))
                                    Toast.makeText(context, "Copied #$labelHex", Toast.LENGTH_SHORT).show()
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 34.dp)
                                    .background(swatchColor)
                            )
                            Text(
                                text = labelHex.take(6),
                                style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                color = tokens.textSecondary,
                                maxLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(tokens.control)
                                    .padding(vertical = 4.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        WallHairlineCard(contentPadding = PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailMetaRow("Category", current.category)
                DetailMetaRow("Layout", current.orientation)
                current.series?.let { DetailMetaRow("Series", it) }
                current.artStyle?.let { DetailMetaRow("Style", it) }
                current.mood?.let { DetailMetaRow("Mood", it) }
                val cleanCharacters = remember(current.characterNames) {
                    current.characterNames.cleanedMetadataItems()
                }
                if (cleanCharacters.isNotEmpty()) {
                    DetailMetaRow("Characters", cleanCharacters.joinToString(", "))
                }
            }
        }

        val cleanTags = remember(current.tags) {
            current.tags.cleanedMetadataItems()
        }
        if (cleanTags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cleanTags.forEach { tag ->
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(WallRadius.pill))
                            .background(tokens.bg)
                            .border(1.dp, tokens.border, RoundedCornerShape(WallRadius.pill))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WallSecondaryPillButton(
                text = "Download",
                icon = WallIcons.Download,
                onClick = onDownload,
                modifier = Modifier.weight(1f)
            )
            if (current.status == "approved") {
                WallCircleIconButton(
                    icon = WallIcons.Flag,
                    contentDescription = "Report wallpaper",
                    size = 46.dp,
                    containerColor = tokens.control,
                    iconTint = tokens.textPrimary,
                    borderColor = tokens.border,
                    onClick = onToggleReport
                )
            }
            if (current.isOwner || isAdmin) {
                WallCircleIconButton(
                    icon = WallIcons.Trash,
                    contentDescription = "Delete wallpaper",
                    size = 46.dp,
                    containerColor = tokens.danger.copy(alpha = 0.12f),
                    iconTint = tokens.danger,
                    borderColor = tokens.danger.copy(alpha = 0.30f),
                    onClick = onDelete
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showReportForm,
            enter = fadeIn(tween(180, easing = WallEase)) + slideInVertically(WallMotion.SheetSpring) { -it / 4 },
            exit = fadeOut(tween(120, easing = WallMotion.ExitEase))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    COMMUNITY_REPORT_REASONS.forEach { (id, label) ->
                        Surface(
                            onClick = { onReportReasonChange(id) },
                            shape = RoundedCornerShape(WallRadius.pill),
                            color = if (reportReason == id) tokens.accent else tokens.bg,
                            border = BorderStroke(1.dp, if (reportReason == id) tokens.accent else tokens.border)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reportReason == id) tokens.onAccent else tokens.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reportDetails,
                    onValueChange = { onReportDetailsChange(it.take(240)) },
                    placeholder = { Text("Optional details", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                WallPrimaryPillButton(
                    text = "Send report",
                    onClick = onSendReport,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CommunityFloatingIconButton(
    backdrop: LayerBackdrop?,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    enabled: Boolean = true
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
        targetValue = if (pressed && enabled) 0.88f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "comm_float_press"
    )
    val animatedTint by animateColorAsState(
        targetValue = if (enabled) iconTint else iconTint.copy(alpha = 0.38f),
        animationSpec = WallMotion.ColorSpring,
        label = "comm_float_tint"
    )
    Surface(
        onClick = feedbackClick(onClick),
        enabled = enabled,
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
private fun CommunityResolutionPill(
    backdrop: LayerBackdrop?,
    resolution: String,
    isHdLoaded: Boolean,
    isHdLoading: Boolean,
    accentColor: Color
) {
    val foreground = if (backdrop == null) Color.White else WallTheme.tokens.textPrimary
    val borderColor by animateColorAsState(
        targetValue = if (isHdLoaded) accentColor.copy(alpha = 0.65f) else Color(0x2EFFFFFF),
        animationSpec = WallMotion.ColorSpring,
        label = "comm_res_border"
    )
    Surface(
        shape = RoundedCornerShape(WallRadius.pill),
        color = if (backdrop == null) Color(0x75000000) else Color.Transparent,
        border = if (backdrop == null) BorderStroke(1.dp, borderColor) else null,
        modifier = Modifier.height(if (backdrop == null) 40.dp else 48.dp).artworkGlass(backdrop, RoundedCornerShape(WallRadius.pill), opacity = 0.72f, castShadow = false)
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
                    color = foreground,
                    strokeWidth = 1.5.dp,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Text(
                    text = if (isHdLoaded) "HD" else "SD",
                    color = if (isHdLoaded) accentColor else foreground.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

private fun downloadCommunityWallpaper(
    context: Context,
    item: CommunitySubmission,
    fullUrl: String,
    mediaToken: String?
) {
    try {
        val ext = when (item.mimeType.lowercase()) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val safeName = item.title
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { item.id }
        val request = DownloadManager.Request(Uri.parse(fullUrl))
            .setTitle(item.title)
            .setDescription("Downloading from Wallwidgy")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "Wallwidgy/$safeName.$ext")
        if (needsAuthHeaderForUrl(fullUrl) && !mediaToken.isNullOrBlank()) {
            request.addRequestHeader("Authorization", "Bearer $mediaToken")
        }
        (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        Toast.makeText(context, "Download started", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Download failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    val tokens = WallTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
