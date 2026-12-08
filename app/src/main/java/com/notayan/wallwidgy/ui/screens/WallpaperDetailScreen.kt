package com.notayan.wallwidgy.ui.screens

import android.app.Activity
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
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.cacheUrl
import com.notayan.wallwidgy.data.mainUrl
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallHairlineCard
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallSectionHeading
import com.notayan.wallwidgy.ui.components.WallpaperEditor
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.UiState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WallpaperDetailScreen(
    wallpaper: Wallpaper,
    viewModel: WallpaperViewModel,
    onBack: () -> Unit,
    onNavigateToWallpaper: (Wallpaper) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()

    val favorites by viewModel.favorites.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val wallpapers = remember(uiState) {
        (uiState as? UiState.Success)?.wallpapers ?: emptyList()
    }

    var currentIndex by remember(wallpaper, wallpapers) {
        mutableIntStateOf(
            wallpapers.indexOfFirst { it.fileName == wallpaper.fileName }.coerceAtLeast(0)
        )
    }
    val currentWallpaper = wallpapers.getOrNull(currentIndex) ?: wallpaper
    val isFavorite = favorites.contains(currentWallpaper.fileName)
    val isDesktop = currentWallpaper.orientation.equals("Desktop", ignoreCase = true)

    var showSetWallpaperDialog by remember { mutableStateOf(false) }
    var isHdLoaded by remember { mutableStateOf(false) }
    var isSheetExpanded by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }
    var showAllTags by remember { mutableStateOf(false) }
    var showLikeAnimTrigger by remember { mutableStateOf(false) }

    var isEditing by remember { mutableStateOf(false) }
    var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isBitmapLoading by remember { mutableStateOf(false) }
    var editedBitmapToApply by remember { mutableStateOf<Bitmap?>(null) }

    BackHandler(enabled = isSheetExpanded || isEditing || isFullScreen) {
        when {
            isEditing -> {
                isEditing = false
                baseBitmap = null
            }
            isFullScreen -> isFullScreen = false
            isSheetExpanded -> isSheetExpanded = false
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale > 1.05f) offset + offsetChange else Offset.Zero
    }

    LaunchedEffect(currentIndex) {
        isHdLoaded = false
        isSheetExpanded = false
        showAllTags = false
        scale = 1f
        offset = Offset.Zero
    }

    LaunchedEffect(showLikeAnimTrigger) {
        if (showLikeAnimTrigger) {
            delay(650)
            showLikeAnimTrigger = false
        }
    }

    val metaAccentColor = remember(currentWallpaper) {
        findVibrantColor(currentWallpaper.data?.primaryColors, null)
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
    val displayAccentColor = metaAccentColor ?: extractedColor ?: tokens.accent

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

    val imageUrl = if (isHdLoaded) currentWallpaper.mainUrl else currentWallpaper.cacheUrl
    val formattedResolution = remember(currentWallpaper.resolution) {
        currentWallpaper.resolution
            .replace("x", " × ", ignoreCase = true)
            .replace("  ", " ")
            .trim()
            .ifEmpty { if (currentWallpaper.width > 0) "${currentWallpaper.width} × ${currentWallpaper.height}" else "HD" }
    }

    val onEditClick: () -> Unit = {
        isEditing = true
        isBitmapLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                val loader = context.imageLoader
                val req = ImageRequest.Builder(context)
                    .data(currentWallpaper.mainUrl)
                    .allowHardware(false)
                    .build()
                val res = loader.execute(req)
                if (res is SuccessResult) {
                    val bmp = (res.drawable as? BitmapDrawable)?.bitmap
                    withContext(Dispatchers.Main) { baseBitmap = bmp }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Failed to load HD image: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                withContext(Dispatchers.Main) { isBitmapLoading = false }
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

    Box(
        modifier = Modifier
            .fillMaxSize()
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
                    WallpaperPreviewStage(
                        imageUrl = imageUrl,
                        isHdLoaded = isHdLoaded,
                        contentDescription = currentWallpaper.data?.title,
                        isDesktop = isDesktop,
                        isFullScreen = false,
                        scale = scale,
                        offset = offset,
                        transformState = transformState,
                        showLikeAnimTrigger = showLikeAnimTrigger,
                        likeTint = displayAccentColor,
                        canSwipe = wallpapers.size > 1 && scale <= 1.05f,
                        onPrev = goPrev,
                        onNext = goNext,
                        onDoubleTap = {
                            if (!isFavorite) viewModel.toggleFavorite(currentWallpaper)
                            showLikeAnimTrigger = true
                        },
                        onTap = { isFullScreen = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp, vertical = 72.dp)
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
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )

                        ResolutionPill(
                            resolution = formattedResolution,
                            isHdLoaded = isHdLoaded,
                            accentColor = displayAccentColor,
                            onToggleHd = { isHdLoaded = !isHdLoaded }
                        )

                        if (wallpapers.size > 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FloatingDetailIconButton(
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous wallpaper",
                                    onClick = goPrev
                                )
                                FloatingDetailIconButton(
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
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .statusBarsPadding()
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            WallpaperEditorialDetailsContent(
                                currentWallpaper = currentWallpaper,
                                viewModel = viewModel,
                                context = context,
                                displayAccentColor = displayAccentColor,
                                showAllTags = showAllTags,
                                onToggleAllTags = { showAllTags = !showAllTags },
                                onTagClick = { tag ->
                                    viewModel.setSearchQuery(tag)
                                    viewModel.clearCategories()
                                    onBack()
                                },
                                onNavigateToWallpaper = onNavigateToWallpaper
                            )
                        }

                        WallHairlineDivider()

                        DetailActionBar(
                            isFavorite = isFavorite,
                            accentColor = displayAccentColor,
                            showExpandToggle = false,
                            isExpanded = false,
                            onToggleExpand = {},
                            onEdit = onEditClick,
                            onFavorite = { viewModel.toggleFavorite(currentWallpaper) },
                            onShare = { shareWallpaper(context, currentWallpaper) },
                            onDownload = { downloadWallpaper(context, currentWallpaper) },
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
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val collapsedDockHeight = 140.dp
            val expandedDockHeight = (layout.heightDp * 0.78f)
                .coerceIn(360.dp, 620.dp)
                .coerceAtMost(layout.heightDp - 72.dp)

            val controlsAlpha by animateFloatAsState(
                targetValue = if (isFullScreen) 0f else 1f,
                animationSpec = tween(durationMillis = 220, easing = WallEase),
                label = "controls_alpha"
            )

            val bottomReserved = if (isFullScreen) 0.dp else collapsedDockHeight + navBottom + 24.dp
            val topReserved = if (isFullScreen) 0.dp else 80.dp

            WallpaperPreviewStage(
                imageUrl = imageUrl,
                isHdLoaded = isHdLoaded,
                contentDescription = currentWallpaper.data?.title,
                isDesktop = isDesktop,
                isFullScreen = isFullScreen,
                scale = scale,
                offset = offset,
                transformState = transformState,
                showLikeAnimTrigger = showLikeAnimTrigger,
                likeTint = displayAccentColor,
                canSwipe = wallpapers.size > 1 && !isFullScreen && !isSheetExpanded && scale <= 1.05f,
                onPrev = goPrev,
                onNext = goNext,
                onDoubleTap = {
                    if (!isFavorite) viewModel.toggleFavorite(currentWallpaper)
                    showLikeAnimTrigger = true
                },
                onTap = {
                    if (isSheetExpanded) {
                        isSheetExpanded = false
                    } else {
                        isFullScreen = !isFullScreen
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isFullScreen) 0.dp else 20.dp,
                        end = if (isFullScreen) 0.dp else 20.dp,
                        top = topReserved,
                        bottom = bottomReserved
                    )
            )

            // Floating Top Controls
            if (controlsAlpha > 0.02f) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .graphicsLayer { alpha = controlsAlpha },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FloatingDetailIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack
                    )

                    ResolutionPill(
                        resolution = formattedResolution,
                        isHdLoaded = isHdLoaded,
                        accentColor = displayAccentColor,
                        onToggleHd = { isHdLoaded = !isHdLoaded }
                    )

                    FloatingDetailIconButton(
                        icon = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) displayAccentColor else Color.White,
                        onClick = { viewModel.toggleFavorite(currentWallpaper) }
                    )
                }
            }

            // Bottom Floating Editorial Sheet (GPU-only slide/fade, zero per-frame relayout)
            if (!isFullScreen) {
                AnimatedVisibility(
                    visible = !isSheetExpanded,
                    enter = fadeIn(tween(180, easing = WallEase)),
                    exit = fadeOut(tween(120, easing = WallEase)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .widthIn(max = 580.dp)
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = collapsedDockHeight)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border),
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        if (dragAmount.y < -18f) isSheetExpanded = true
                                    }
                                },
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = getCleanTitle(currentWallpaper),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val metaLine = buildList {
                                        val author = currentWallpaper.data?.author
                                        if (!author.isNullOrBlank()) add(author)
                                        val cat = currentWallpaper.category.removePrefix("#").trim()
                                        if (cat.isNotEmpty()) {
                                            add(cat.replaceFirstChar { it.titlecase(Locale.getDefault()) })
                                        }
                                    }.joinToString(" · ")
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

                                SmallDockIconButton(
                                    icon = Icons.Outlined.KeyboardArrowUp,
                                    contentDescription = "Details",
                                    onClick = { isSheetExpanded = true }
                                )
                            }

                            DetailActionBar(
                                isFavorite = isFavorite,
                                accentColor = displayAccentColor,
                                showExpandToggle = false,
                                isExpanded = false,
                                onToggleExpand = { isSheetExpanded = true },
                                onEdit = onEditClick,
                                onFavorite = { viewModel.toggleFavorite(currentWallpaper) },
                                onShare = { shareWallpaper(context, currentWallpaper) },
                                onDownload = { downloadWallpaper(context, currentWallpaper) },
                                onApply = { showSetWallpaperDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isSheetExpanded,
                    enter = slideInVertically(tween(220, easing = WallEase)) { it },
                    exit = slideOutVertically(tween(180, easing = WallEase)) { it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .widthIn(max = 580.dp)
                        .fillMaxWidth()
                        .height(expandedDockHeight)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(24.dp),
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border),
                        shadowElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                if (dragAmount.y > 18f) isSheetExpanded = false
                                            }
                                        },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = getCleanTitle(currentWallpaper),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = tokens.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp)
                                    )
                                    SmallDockIconButton(
                                        icon = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = "Collapse details",
                                        onClick = { isSheetExpanded = false }
                                    )
                                }

                                WallpaperEditorialDetailsContent(
                                    currentWallpaper = currentWallpaper,
                                    viewModel = viewModel,
                                    context = context,
                                    displayAccentColor = displayAccentColor,
                                    showAllTags = showAllTags,
                                    onToggleAllTags = { showAllTags = !showAllTags },
                                    onTagClick = { tag ->
                                        viewModel.setSearchQuery(tag)
                                        viewModel.clearCategories()
                                        onBack()
                                    },
                                    onNavigateToWallpaper = onNavigateToWallpaper,
                                    omitTitleHeader = true
                                )
                            }

                            WallHairlineDivider()

                            DetailActionBar(
                                isFavorite = isFavorite,
                                accentColor = displayAccentColor,
                                showExpandToggle = false,
                                isExpanded = true,
                                onToggleExpand = { isSheetExpanded = false },
                                onEdit = onEditClick,
                                onFavorite = { viewModel.toggleFavorite(currentWallpaper) },
                                onShare = { shareWallpaper(context, currentWallpaper) },
                                onDownload = { downloadWallpaper(context, currentWallpaper) },
                                onApply = { showSetWallpaperDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Apply Wallpaper Modal
        if (showSetWallpaperDialog) {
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

                        if (editedBitmapToApply != null) {
                            WallpaperOptionCard(
                                title = "Save to gallery",
                                subtext = "Export edited copy to Pictures",
                                icon = Icons.Outlined.SaveAlt
                            ) {
                                showSetWallpaperDialog = false
                                val edited = editedBitmapToApply
                                if (edited != null) {
                                    saveBitmapToGallery(context, scope, edited, getCleanTitle(currentWallpaper))
                                    editedBitmapToApply = null
                                    isEditing = false
                                    baseBitmap = null
                                }
                            }
                        }

                        WallpaperOptionCard(
                            title = "Home screen",
                            subtext = "Set as launcher background",
                            icon = Icons.Outlined.Home
                        ) {
                            showSetWallpaperDialog = false
                            val edited = editedBitmapToApply
                            if (edited != null) {
                                applyEditedWallpaper(context, scope, edited, WallpaperManager.FLAG_SYSTEM) {
                                    editedBitmapToApply = null
                                    isEditing = false
                                    baseBitmap = null
                                }
                            } else {
                                applyWallpaper(context, scope, currentWallpaper, WallpaperManager.FLAG_SYSTEM)
                            }
                        }

                        WallpaperOptionCard(
                            title = "Lock screen",
                            subtext = "Set as device lock wallpaper",
                            icon = Icons.Outlined.Lock
                        ) {
                            showSetWallpaperDialog = false
                            val edited = editedBitmapToApply
                            if (edited != null) {
                                applyEditedWallpaper(context, scope, edited, WallpaperManager.FLAG_LOCK) {
                                    editedBitmapToApply = null
                                    isEditing = false
                                    baseBitmap = null
                                }
                            } else {
                                applyWallpaper(context, scope, currentWallpaper, WallpaperManager.FLAG_LOCK)
                            }
                        }

                        WallpaperOptionCard(
                            title = "Both screens",
                            subtext = "Apply to home and lock screens",
                            icon = Icons.Outlined.StayCurrentPortrait
                        ) {
                            showSetWallpaperDialog = false
                            val edited = editedBitmapToApply
                            if (edited != null) {
                                applyEditedWallpaper(
                                    context,
                                    scope,
                                    edited,
                                    WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                                ) {
                                    editedBitmapToApply = null
                                    isEditing = false
                                    baseBitmap = null
                                }
                            } else {
                                applyWallpaper(
                                    context,
                                    scope,
                                    currentWallpaper,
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
                            val edited = editedBitmapToApply
                            if (edited != null) {
                                applyEditedUsingSystem(context, scope, edited) {
                                    editedBitmapToApply = null
                                    isEditing = false
                                    baseBitmap = null
                                }
                            } else {
                                applyUsingSystem(context, scope, currentWallpaper)
                            }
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

        // Editor Overlay
        if (isEditing) {
            if (isBitmapLoading || baseBitmap == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { },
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
                        baseBitmap = null
                    },
                    onDone = { edited ->
                        editedBitmapToApply = edited
                        showSetWallpaperDialog = true
                    },
                    isSystemDark = tokens.isDark,
                    accentColor = displayAccentColor
                )
            }
        }
    }
}

@Composable
private fun WallpaperPreviewStage(
    imageUrl: String,
    isHdLoaded: Boolean,
    contentDescription: String?,
    isDesktop: Boolean,
    isFullScreen: Boolean,
    scale: Float,
    offset: Offset,
    transformState: androidx.compose.foundation.gestures.TransformableState,
    showLikeAnimTrigger: Boolean,
    likeTint: Color,
    canSwipe: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onDoubleTap: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val cardAspect = if (isDesktop) 1.6f else 0.56f
    val corner = if (isFullScreen) 0.dp else WallRadius.card

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val cardW: Dp
        val cardH: Dp

        if (isFullScreen) {
            cardW = maxWidth
            cardH = maxHeight
        } else {
            val usableW = maxWidth
            val usableH = maxHeight
            if (usableW / usableH <= cardAspect) {
                cardW = usableW
                cardH = usableW / cardAspect
            } else {
                cardH = usableH
                cardW = usableH * cardAspect
            }
        }

        Box(
            modifier = Modifier.size(cardW, cardH),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(corner),
                color = tokens.card,
                border = if (isFullScreen) null else BorderStroke(1.dp, tokens.border),
                shadowElevation = 0.dp
            ) {
                var swipeOffset by remember { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .transformable(transformState)
                        .then(
                            if (canSwipe) {
                                Modifier.pointerInput(canSwipe) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { swipeOffset = 0f },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            swipeOffset += dragAmount
                                        },
                                        onDragEnd = {
                                            if (swipeOffset > 120f) onPrev()
                                            else if (swipeOffset < -120f) onNext()
                                            swipeOffset = 0f
                                        }
                                    )
                                }
                            } else Modifier
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = { onDoubleTap() },
                                onTap = { onTap() }
                            )
                        }
                ) {
                    val request = remember(imageUrl, isHdLoaded) {
                        ImageRequest.Builder(context)
                            .data(imageUrl)
                            .size(if (isHdLoaded) 2048 else 1280)
                            .precision(Precision.INEXACT)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = contentDescription,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                        contentScale = ContentScale.Crop
                    )
                }
            }

            AnimatedVisibility(
                visible = showLikeAnimTrigger,
                enter = scaleIn(tween(180, easing = WallEase)) + fadeIn(tween(140)),
                exit = scaleOut(tween(220)) + fadeOut(tween(200))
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
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Color.White
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ResolutionPill(
    resolution: String,
    isHdLoaded: Boolean,
    accentColor: Color,
    onToggleHd: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(WallRadius.pill),
            color = Color.Black.copy(alpha = 0.56f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier.height(36.dp)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = resolution,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.tabular.copy(fontWeight = FontWeight.Medium)
                )
            }
        }

        Surface(
            onClick = onToggleHd,
            shape = CircleShape,
            color = if (isHdLoaded) accentColor.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.56f),
            border = BorderStroke(
                1.dp,
                if (isHdLoaded) accentColor else Color.White.copy(alpha = 0.14f)
            ),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.HighQuality,
                    contentDescription = "Toggle full resolution",
                    tint = if (isHdLoaded) accentColor else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SmallDockIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = WallTheme.tokens.textPrimary
) {
    val tokens = WallTheme.tokens
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = tokens.control,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DetailActionBar(
    isFavorite: Boolean,
    accentColor: Color,
    showExpandToggle: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    BoxWithConstraints(modifier = modifier) {
        val primaryLabel = if (maxWidth < 360.dp) "Apply" else "Set wallpaper"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallDockIconButton(
                icon = Icons.Outlined.Edit,
                contentDescription = "Edit wallpaper",
                onClick = onEdit
            )
            SmallDockIconButton(
                icon = Icons.Outlined.Share,
                contentDescription = "Share wallpaper",
                onClick = onShare
            )
            SmallDockIconButton(
                icon = Icons.Outlined.Download,
                contentDescription = "Download wallpaper",
                onClick = onDownload
            )
            if (showExpandToggle) {
                SmallDockIconButton(
                    icon = if (isExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowUp,
                    contentDescription = "Details",
                    onClick = onToggleExpand
                )
            }
            SmallDockIconButton(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) accentColor else tokens.textPrimary,
                onClick = onFavorite
            )

            WallPrimaryPillButton(
                text = primaryLabel,
                icon = Icons.Outlined.Wallpaper,
                onClick = onApply,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WallpaperEditorialDetailsContent(
    currentWallpaper: Wallpaper,
    viewModel: WallpaperViewModel,
    context: Context,
    displayAccentColor: Color,
    showAllTags: Boolean,
    onToggleAllTags: () -> Unit,
    onTagClick: (String) -> Unit,
    onNavigateToWallpaper: (Wallpaper) -> Unit,
    omitTitleHeader: Boolean = false
) {
    val tokens = WallTheme.tokens

    if (!omitTitleHeader) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = getCleanTitle(currentWallpaper),
                style = MaterialTheme.typography.headlineSmall,
                color = tokens.textPrimary
            )
            val author = currentWallpaper.data?.author
            val category = currentWallpaper.category.removePrefix("#").trim()
                .replaceFirstChar { it.titlecase(Locale.getDefault()) }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!author.isNullOrBlank()) {
                    Text(
                        text = "by $author",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (category.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(WallRadius.chip),
                        color = displayAccentColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, displayAccentColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = category,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = displayAccentColor
                        )
                    }
                }
            }
        }
    }

    val desc = currentWallpaper.data?.sceneDescription
    if (!desc.isNullOrBlank()) {
        Text(
            text = desc,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )
    }

    val details = buildList {
        add("Resolution" to currentWallpaper.resolution.ifEmpty { "${currentWallpaper.width} × ${currentWallpaper.height}" })
        add("Orientation" to currentWallpaper.orientation.toTitleCase())
        currentWallpaper.data?.artStyle?.takeIf { it.isNotBlank() }?.let { add("Art style" to it.toTitleCase()) }
        currentWallpaper.data?.series?.takeIf { it.isNotBlank() }?.let { add("Series" to it.toTitleCase()) }
        currentWallpaper.data?.mood?.takeIf { it.isNotBlank() }?.let { add("Mood" to it.toTitleCase()) }
    }

    val colors = remember(currentWallpaper.data?.primaryColors) {
        currentWallpaper.data?.primaryColors ?: emptyList()
    }

    WallHairlineCard(
        containerColor = tokens.control,
        contentPadding = PaddingValues(16.dp)
    ) {
        WallSectionHeading(title = "Details")
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            details.forEach { (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall.tabular.copy(fontWeight = FontWeight.Medium),
                        color = tokens.textPrimary,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (colors.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            WallHairlineDivider()
            Spacer(Modifier.height(14.dp))
            WallSectionHeading(title = "Color palette", trailing = "Tap to copy")
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                colors.forEach { hex ->
                    val swatchColor = remember(hex) { parseHexColor(hex, Color.Gray) }
                    val displayHex = remember(hex) { getDisplayHex(hex) }
                    Surface(
                        onClick = { copyToClipboard(context, "Hex code", "#$displayHex") },
                        shape = CircleShape,
                        color = swatchColor,
                        border = BorderStroke(1.dp, tokens.borderStrong),
                        modifier = Modifier.size(34.dp)
                    ) {}
                }
            }
        }
    }

    val tags = currentWallpaper.data?.tags
    if (!tags.isNullOrEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WallSectionHeading(title = "Tags")
            val displayTags = if (showAllTags || tags.size <= 5) tags else tags.take(5)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayTags.forEach { tag ->
                    TagChip(label = tag, onClick = { onTagClick(tag) })
                }
                if (tags.size > 5) {
                    TagChip(
                        label = if (showAllTags) "Show less" else "+${tags.size - 5} more",
                        textColor = displayAccentColor,
                        onClick = onToggleAllTags
                    )
                }
            }
        }
    }

    val similar by produceState(initialValue = emptyList(), key1 = currentWallpaper.fileName) {
        value = withContext(Dispatchers.Default) {
            viewModel.getSimilarWallpapers(currentWallpaper)
        }
    }
    if (similar.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WallSectionHeading(title = "More like this")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(similar, key = { it.fileName }) { s ->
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
        onClick = onClick,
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
    onClick: () -> Unit = {}
) {
    val tokens = WallTheme.tokens
    Surface(
        onClick = onClick,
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
    val aspectRatio = if (isDesktop) 1.6f else 0.56f
    val imageRequest = remember(wallpaper.cacheUrl, isDesktop) {
        ImageRequest.Builder(context)
            .data(wallpaper.cacheUrl)
            .size(if (isDesktop) 420 else 280, if (isDesktop) 265 else 480)
            .precision(Precision.INEXACT)
            .crossfade(false)
            .build()
    }

    Column(
        modifier = Modifier
            .width(if (isDesktop) 156.dp else 96.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(WallRadius.control))
                .background(tokens.control)
                .border(1.dp, tokens.border, RoundedCornerShape(WallRadius.control))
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
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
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

private fun parseHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    val trimmed = hex.trim().lowercase()
    val namedColor = when (trimmed) {
        "red" -> Color(0xFFE53935)
        "blue" -> Color(0xFF1E88E5)
        "green" -> Color(0xFF43A047)
        "black" -> Color(0xFF1A1A1A)
        "white" -> Color(0xFFFFFFFF)
        "gray", "grey" -> Color(0xFF757575)
        "yellow" -> Color(0xFFFFEB3B)
        "orange" -> Color(0xFFFF9800)
        "purple" -> Color(0xFF8E24AA)
        "pink" -> Color(0xFFE91E63)
        "brown" -> Color(0xFF6D4C41)
        "cyan" -> Color(0xFF00ACC1)
        "magenta" -> Color(0xFFD81B60)
        "gold" -> Color(0xFFFFD700)
        "beige" -> Color(0xFFF5F5DC)
        "tan" -> Color(0xFFD2B48C)
        "charcoal" -> Color(0xFF2E2E2E)
        "navy" -> Color(0xFF0D47A1)
        "teal" -> Color(0xFF008080)
        "maroon" -> Color(0xFF800000)
        "amber" -> Color(0xFFFFC107)
        "silver" -> Color(0xFFB0BEC5)
        else -> null
    }
    if (namedColor != null) return namedColor
    return try {
        val cleaned = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        Color(android.graphics.Color.parseColor(cleaned))
    } catch (_: Exception) {
        fallback
    }
}

private fun getDisplayHex(hex: String): String {
    return when (hex.trim().lowercase()) {
        "red" -> "E53935"
        "blue" -> "1E88E5"
        "green" -> "43A047"
        "black" -> "1A1A1A"
        "white" -> "FFFFFF"
        "gray", "grey" -> "757575"
        "yellow" -> "FFEB3B"
        "orange" -> "FF9800"
        "purple" -> "8E24AA"
        "pink" -> "E91E63"
        "brown" -> "6D4C41"
        "cyan" -> "00ACC1"
        "magenta" -> "D81B60"
        "gold" -> "FFD700"
        "beige" -> "F5F5DC"
        "tan" -> "D2B48C"
        "charcoal" -> "2E2E2E"
        "navy" -> "0D47A1"
        "teal" -> "008080"
        "maroon" -> "800000"
        "amber" -> "FFC107"
        "silver" -> "B0BEC5"
        else -> hex.trim().removePrefix("#").uppercase()
    }
}

private fun findVibrantColor(colors: List<String>?, fallback: Color?): Color? {
    if (colors.isNullOrEmpty()) return fallback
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
    return bestColor ?: fallback
}

private fun extractVibrantAccent(bitmap: Bitmap): Color {
    val w = bitmap.width
    val h = bitmap.height
    var maxScore = -1f
    var best = android.graphics.Color.parseColor("#B4CBA4")
    val step = maxOf(1, minOf(w, h) / 30)
    val hsl = FloatArray(3)

    for (x in 0 until w step step) {
        for (y in 0 until h step step) {
            val px = bitmap.getPixel(x, y)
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

    if (maxScore < 0.05f) {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        for (x in 0 until w step step) {
            for (y in 0 until h step step) {
                val px = bitmap.getPixel(x, y)
                rSum += android.graphics.Color.red(px)
                gSum += android.graphics.Color.green(px)
                bSum += android.graphics.Color.blue(px)
                count++
            }
        }
        if (count > 0) {
            best = android.graphics.Color.rgb(
                (rSum / count).toInt(),
                (gSum / count).toInt(),
                (bSum / count).toInt()
            )
        }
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

private fun applyWallpaper(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    wallpaper: Wallpaper,
    flags: Int
) {
    scope.launch(Dispatchers.IO) {
        try {
            val loader = context.imageLoader
            val req = ImageRequest.Builder(context)
                .data(wallpaper.mainUrl)
                .allowHardware(false)
                .build()
            val res = loader.execute(req)
            if (res is SuccessResult) {
                val bmp = (res.drawable as? BitmapDrawable)?.bitmap
                if (bmp != null) {
                    val wm = WallpaperManager.getInstance(context)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) wm.setBitmap(bmp, null, true, flags)
                    else wm.setBitmap(bmp)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Wallpaper applied", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

private fun applyUsingSystem(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    wallpaper: Wallpaper
) {
    Toast.makeText(context, "Preparing system picker...", Toast.LENGTH_SHORT).show()
    scope.launch(Dispatchers.IO) {
        try {
            val loader = context.imageLoader
            val req = ImageRequest.Builder(context)
                .data(wallpaper.mainUrl)
                .allowHardware(false)
                .build()
            val res = loader.execute(req)
            if (res is SuccessResult) {
                val bmp = (res.drawable as? BitmapDrawable)?.bitmap
                if (bmp != null) {
                    val cacheFile = java.io.File(context.cacheDir, "temp_wallpaper.jpg")
                    java.io.FileOutputStream(cacheFile).use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 100, out)
                    }
                    val uri = androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "com.notayan.wallwidgy.fileprovider",
                        cacheFile
                    )
                    val intent = Intent(Intent.ACTION_ATTACH_DATA).apply {
                        setDataAndType(uri, "image/*")
                        putExtra("mimeType", "image/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    withContext(Dispatchers.Main) {
                        context.startActivity(Intent.createChooser(intent, "Set as wallpaper"))
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Failed to load wallpaper image", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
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
    scope.launch(Dispatchers.IO) {
        try {
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) wm.setBitmap(bitmap, null, true, flags)
            else wm.setBitmap(bitmap)
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Wallpaper applied", Toast.LENGTH_SHORT).show()
                onComplete()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Failed to apply: ${e.message}", Toast.LENGTH_SHORT).show()
            }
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
    scope.launch(Dispatchers.IO) {
        try {
            val cacheFile = java.io.File(context.cacheDir, "temp_edited_wallpaper.jpg")
            java.io.FileOutputStream(cacheFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
            }
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "com.notayan.wallwidgy.fileprovider",
                cacheFile
            )
            val intent = Intent(Intent.ACTION_ATTACH_DATA).apply {
                setDataAndType(uri, "image/*")
                putExtra("mimeType", "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(intent, "Set as wallpaper"))
                onComplete()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
