package com.notayan.wallwidgy.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.notayan.wallwidgy.auth.AuthState
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.cacheUrl
import com.notayan.wallwidgy.ui.components.feedbackClick
import com.notayan.wallwidgy.ui.components.artworkGlass
import com.notayan.wallwidgy.ui.components.captureGlass
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.components.CategoryBar
import com.notayan.wallwidgy.ui.components.VerticalStaggeredGridScrollbar
import com.notayan.wallwidgy.ui.components.WallBackToTopButton
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallMotion
import com.notayan.wallwidgy.ui.components.WallEmptyState
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallpaperCard
import com.notayan.wallwidgy.ui.components.WallpaperShimmerGrid
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.components.smoothScrollToTop
import com.notayan.wallwidgy.ui.icons.CloudOff
import com.notayan.wallwidgy.ui.icons.ImageSearch
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.viewmodel.UiState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

private val HeroFrostedBg = Color(0x6E000000)
private val HeroFrostedBorder = Color(0x2EFFFFFF)
private val HeroSelectedBg = Color(0xFFF6F6F4)
private val HeroSelectedFg = Color(0xFF10120E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    backdrop: LayerBackdrop? = null,
    viewModel: WallpaperViewModel,
    reselectSignal: Int = 0,
    isSearchExpanded: Boolean = false,
    hasUpdateAvailable: Boolean = false,
    onToggleSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onWallpaperClick: (Wallpaper) -> Unit,
    onReturnToWallpaper: (fileName: String, fromFavorites: Boolean) -> Unit = { _, _ -> }
) {
    val layout = rememberWallLayout()
    val density = LocalDensity.current

    val uiState by viewModel.uiState.collectAsState()
    val feedState by viewModel.feedState.collectAsState()
    val filteredWallpapers = feedState.wallpapers
    val categories by viewModel.availableCategories.collectAsState()
    val selectedCategories by viewModel.selectedCategories.collectAsState()
    val selectedOrientation by viewModel.selectedOrientation.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val tagFilterOrigin by viewModel.tagFilterOrigin.collectAsState()
    val isRandomSort by viewModel.isRandomSort.collectAsState()
    val heroHeaderEnabled by viewModel.heroHeaderEnabled.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val authState by viewModel.authState.collectAsState()

    var scrollToTopRequest by remember { mutableIntStateOf(0) }
    var handledScrollToTopRequest by remember { mutableIntStateOf(0) }

    // State objects passed down cleanly so scrolling state transitions NEVER recompose HomeScreen root
    val isGridScrolledOverHeroState = remember { mutableStateOf(true) }
    val isHeroVisibleState = remember { mutableStateOf(true) }
    val canBackScrollToTopState = remember { mutableStateOf(false) }
    var topChromeHeightPx by remember { mutableIntStateOf(0) }

    val showHero = heroHeaderEnabled &&
        uiState is UiState.Success &&
        feedState.heroWallpapers.isNotEmpty()

    val topChromeHeightDp = with(density) { topChromeHeightPx.toDp() }
        .coerceAtLeast(if (layout.isWide) 112.dp else 120.dp)

    LaunchedEffect(reselectSignal) {
        if (reselectSignal > 0) {
            scrollToTopRequest++
        }
    }

    LaunchedEffect(feedState.filterKey, showHero) {
        canBackScrollToTopState.value = false
        isGridScrolledOverHeroState.value = showHero
        isHeroVisibleState.value = showHero
    }

    val backEnabled by remember(
        searchQuery,
        selectedCategories,
        selectedOrientation,
        isRandomSort
    ) {
        derivedStateOf {
            searchQuery.isNotBlank() ||
                selectedCategories.isNotEmpty() ||
                selectedOrientation != null ||
                isRandomSort ||
                canBackScrollToTopState.value
        }
    }

    BackHandler(enabled = backEnabled && !isSearchExpanded) {
        when {
            searchQuery.isNotBlank() -> {
                val origin = viewModel.consumeTagFilterOrigin()
                viewModel.setSearchQuery("")
                if (origin != null) {
                    onReturnToWallpaper(origin.fileName, origin.fromFavorites)
                }
            }
            selectedCategories.isNotEmpty() -> {
                viewModel.clearCategories()
            }
            selectedOrientation != null -> {
                viewModel.setOrientation(null)
            }
            isRandomSort -> {
                viewModel.toggleRandomSort()
            }
            canBackScrollToTopState.value -> {
                scrollToTopRequest++
            }
        }
    }

    val columns = layout.wallpaperColumns(isDesktopOrientation = selectedOrientation == "Desktop")
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gridBottomPadding = (if (layout.isWide) 104.dp else 94.dp) + navBottomInset
    val overlayBottomOffset = (if (layout.isWide) 96.dp else 86.dp) + navBottomInset
    val refreshState = rememberPullToRefreshState()

    val heroHeight = remember(layout.heightDp, selectedOrientation) {
        (layout.heightDp * if (selectedOrientation == "Desktop") 0.42f else 0.56f)
            .coerceIn(340.dp, 500.dp)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            state = refreshState,
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refreshWallpapers() },
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = refreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topChromeHeightDp)
                )
            },
            modifier = Modifier.fillMaxSize().captureGlass(backdrop, WallTheme.tokens.bg)
        ) {
            when (uiState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topChromeHeightDp)
                    ) {
                        WallpaperShimmerGrid(
                            columns = columns,
                            isDesktop = selectedOrientation == "Desktop",
                            horizontalPadding = layout.horizontalPadding
                        )
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topChromeHeightDp)
                    ) {
                        WallEmptyState(
                            icon = Icons.Outlined.CloudOff,
                            title = "Couldn't load wallpapers",
                            message = (uiState as UiState.Error).message,
                            actionLabel = "Retry",
                            onAction = { viewModel.refreshWallpapers() }
                        )
                    }
                }

                is UiState.Success -> {
                    if (filteredWallpapers.isEmpty()) {
                        canBackScrollToTopState.value = false
                        isHeroVisibleState.value = false
                        isGridScrolledOverHeroState.value = false
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topChromeHeightDp)
                        ) {
                            WallEmptyState(
                                icon = Icons.Outlined.ImageSearch,
                                title = "No matching wallpapers",
                                message = "Try adjusting your search query, orientation, or category filter.",
                                actionLabel = if (searchQuery.isNotEmpty() || selectedCategories.isNotEmpty() || selectedOrientation != null) {
                                    "Reset filters"
                                } else null,
                                onAction = {
                                    viewModel.setSearchQuery("")
                                    viewModel.clearCategories()
                                    viewModel.setOrientation(null)
                                    if (isSearchExpanded) onToggleSearch()
                                }
                            )
                        }
                    } else {
                        key(feedState.filterKey) {
                            val savedPos = remember(feedState.filterKey) {
                                viewModel.getScrollPosition(feedState.filterKey)
                            }
                            val gridState = rememberLazyStaggeredGridState(
                                initialFirstVisibleItemIndex = savedPos?.first ?: 0,
                                initialFirstVisibleItemScrollOffset = savedPos?.second ?: 0
                            )

                            DisposableEffect(feedState.filterKey) {
                                onDispose {
                                    viewModel.saveScrollPosition(
                                        feedState.filterKey,
                                        gridState.firstVisibleItemIndex,
                                        gridState.firstVisibleItemScrollOffset
                                    )
                                }
                            }

                            val heroFadeThresholdPx = with(density) { 100.dp.roundToPx() }
                            val backToTopThresholdIndex = (columns * 2).coerceAtLeast(2)
                            LaunchedEffect(gridState, showHero, heroFadeThresholdPx, backToTopThresholdIndex) {
                                snapshotFlow {
                                    val firstIdx = gridState.firstVisibleItemIndex
                                    val firstOffset = gridState.firstVisibleItemScrollOffset
                                    val canBack = gridState.canScrollBackward
                                    var mask = 0
                                    if (showHero && firstIdx == 0 && firstOffset < heroFadeThresholdPx) mask = mask or 1
                                    if (showHero && firstIdx == 0) mask = mask or 2
                                    if (firstIdx >= backToTopThresholdIndex && canBack) mask = mask or 4
                                    mask
                                }
                                    .distinctUntilChanged()
                                    .collect { mask ->
                                        isGridScrolledOverHeroState.value = (mask and 1) != 0
                                        isHeroVisibleState.value = (mask and 2) != 0
                                        canBackScrollToTopState.value = (mask and 4) != 0
                                    }
                            }

                            LaunchedEffect(scrollToTopRequest) {
                                if (scrollToTopRequest != handledScrollToTopRequest) {
                                    handledScrollToTopRequest = scrollToTopRequest
                                    gridState.smoothScrollToTop()
                                }
                            }

                            Box(modifier = Modifier.fillMaxSize()) {
                                HomeWallpaperGrid(
                                    gridState = gridState,
                                    columns = columns,
                                    horizontalPadding = layout.horizontalPadding,
                                    topPadding = if (showHero) 0.dp else topChromeHeightDp + 4.dp,
                                    bottomPadding = gridBottomPadding,
                                    heroWallpapers = if (showHero) feedState.heroWallpapers else emptyList(),
                                    heroHeight = heroHeight,
                                    isDesktopMode = selectedOrientation == "Desktop",
                                    isHeroVisibleState = isHeroVisibleState,
                                    wallpapers = filteredWallpapers,
                                    viewModel = viewModel,
                                    onRefreshHero = { viewModel.refreshHeroIfStale() },
                                    onWallpaperClick = onWallpaperClick
                                )
                                VerticalStaggeredGridScrollbar(
                                    gridState = gridState,
                                    topPadding = topChromeHeightDp + 6.dp,
                                    bottomPadding = overlayBottomOffset
                                )
                            }
                        }
                    }
                }
            }
        }

        val showBackToTop by canBackScrollToTopState
        WallBackToTopButton(
            visible = showBackToTop && uiState is UiState.Success && filteredWallpapers.isNotEmpty(),
            backdrop = backdrop,
            paddingValues = PaddingValues(
                end = layout.horizontalPadding,
                bottom = overlayBottomOffset
            ),
            onClick = { scrollToTopRequest++ }
        )

        HomeTopNavigationOverlay(
            backdrop = backdrop,
            showHero = showHero,
            isGridScrolledOverHeroState = isGridScrolledOverHeroState,
            isWide = layout.isWide,
            horizontalPadding = layout.horizontalPadding,
            selectedOrientation = selectedOrientation,
            isSearchExpanded = isSearchExpanded,
            isRandomSort = isRandomSort,
            hasUpdateAvailable = hasUpdateAvailable,
            authState = authState,
            categories = categories,
            selectedCategories = selectedCategories,
            searchQuery = searchQuery,
            resultCount = filteredWallpapers.size,
            onBackFromSearch = {
                val origin = viewModel.consumeTagFilterOrigin()
                viewModel.setSearchQuery("")
                if (origin != null) {
                    onReturnToWallpaper(origin.fileName, origin.fromFavorites)
                }
            },
            onClearSearch = { viewModel.setSearchQuery("") },
            onSelectOrientation = viewModel::setOrientation,
            onToggleSearch = onToggleSearch,
            onToggleRandomSort = viewModel::toggleRandomSort,
            onReshuffleRandomSort = viewModel::reshuffleRandomSort,
            onOpenSettings = onOpenSettings,
            onOpenProfile = onOpenProfile,
            onCategoryClick = viewModel::toggleCategory,
            onAllCategoriesClick = {
                if (selectedCategories.isEmpty()) {
                    scrollToTopRequest++
                } else {
                    viewModel.clearCategories()
                }
            },
            onHeightChanged = { h ->
                if (topChromeHeightPx != h) {
                    topChromeHeightPx = h
                }
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun HomeTopNavigationOverlay(
    backdrop: LayerBackdrop?,
    showHero: Boolean,
    isGridScrolledOverHeroState: State<Boolean>,
    isWide: Boolean,
    horizontalPadding: Dp,
    selectedOrientation: String?,
    isSearchExpanded: Boolean,
    isRandomSort: Boolean,
    hasUpdateAvailable: Boolean,
    authState: AuthState,
    categories: List<String>,
    selectedCategories: Set<String>,
    searchQuery: String,
    resultCount: Int,
    onBackFromSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onSelectOrientation: (String?) -> Unit,
    onToggleSearch: () -> Unit,
    onToggleRandomSort: () -> Unit,
    onReshuffleRandomSort: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onAllCategoriesClick: () -> Unit,
    onHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val haptic = LocalHapticFeedback.current
    val isOverHero = showHero && isGridScrolledOverHeroState.value

    // Animates in Draw phase only (zero recomposition during fade transition)
    val solidBackdropAnim = remember { Animatable(if (isOverHero) 0f else 1f) }
    LaunchedEffect(isOverHero) {
        solidBackdropAnim.animateTo(
            targetValue = if (isOverHero) 0f else 1f,
            animationSpec = tween(durationMillis = 200, easing = WallMotion.MoveEase)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { onHeightChanged(it.height) }
            .drawWithCache {
                val heroGradient = Brush.verticalGradient(
                    0.0f to Color(0x88000000),
                    0.72f to Color(0x40000000),
                    1.0f to Color.Transparent,
                    startY = 0f,
                    endY = size.height
                )
                val featherHeight = 24.dp.toPx().coerceAtMost(size.height * 0.3f)
                val solidEndFraction = ((size.height - featherHeight) / size.height.coerceAtLeast(1f))
                    .coerceIn(0.65f, 0.95f)
                val scrolledBackdrop = Brush.verticalGradient(
                    0.0f to tokens.bg,
                    solidEndFraction to tokens.bg.copy(alpha = 0.96f),
                    1.0f to Color.Transparent,
                    startY = 0f,
                    endY = size.height
                )
                onDrawBehind {
                    val solidAlpha = solidBackdropAnim.value
                    if (solidAlpha < 0.99f) {
                        drawRect(brush = heroGradient, alpha = 1f - solidAlpha)
                    }
                    if (solidAlpha > 0.01f) {
                        drawRect(brush = scrolledBackdrop, alpha = solidAlpha)
                    }
                }
            }
            .statusBarsPadding()
            .padding(bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = horizontalPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isWide) {
                    Text(
                        text = "#wallwidgy",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.sp
                        ),
                        color = if (isOverHero) Color.White else tokens.textPrimary,
                        maxLines = 1
                    )
                    OrientationControlPill(
                        backdrop = backdrop,
                        selectedOrientation = selectedOrientation,
                        onSelect = onSelectOrientation,
                        overHero = isOverHero,
                        compactIconsOnly = false
                    )
                } else {
                    OrientationControlPill(
                        backdrop = backdrop,
                        selectedOrientation = selectedOrientation,
                        onSelect = onSelectOrientation,
                        overHero = isOverHero,
                        compactIconsOnly = true
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 6.dp)
            ) {
                val topIconSize = if (isWide) 40.dp else 38.dp
                WallCircleIconButton(
                    icon = WallIcons.Dice,
                    contentDescription = if (isRandomSort) "Shuffle sort active (tap for default order)" else "Shuffle wallpaper order",
                    size = topIconSize,
                    backdrop = backdrop.takeUnless { isRandomSort },
                    containerColor = when {
                        isRandomSort && isOverHero -> HeroSelectedBg
                        isRandomSort -> tokens.accent
                        isOverHero -> HeroFrostedBg
                        else -> tokens.card
                    },
                    iconTint = when {
                        isRandomSort && isOverHero -> HeroSelectedFg
                        isRandomSort -> tokens.onAccent
                        isOverHero && backdrop == null -> Color.White
                        else -> tokens.textPrimary
                    },
                    borderColor = when {
                        isRandomSort && isOverHero -> HeroSelectedBg
                        isRandomSort -> tokens.accent
                        isOverHero -> HeroFrostedBorder
                        else -> tokens.border
                    },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleRandomSort()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onReshuffleRandomSort()
                    }
                )
                Box(contentAlignment = Alignment.TopEnd) {
                    WallCircleIconButton(
                        icon = WallIcons.SettingsOutlined,
                        contentDescription = "Settings",
                        size = topIconSize,
                        backdrop = backdrop,
                        containerColor = if (isOverHero) HeroFrostedBg else tokens.card,
                        iconTint = if (isOverHero && backdrop == null) Color.White else tokens.textPrimary,
                        borderColor = if (isOverHero) HeroFrostedBorder else tokens.border,
                        onClick = onOpenSettings
                    )
                    if (hasUpdateAvailable) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp, end = 4.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(tokens.accent)
                        )
                    }
                }
                HomeProfileIconButton(
                    backdrop = backdrop,
                    authState = authState,
                    isOverHero = isOverHero,
                    onClick = onOpenProfile
                )
            }
        }

        if (categories.isNotEmpty()) {
            CategoryBar(
                backdrop = backdrop,
                categories = categories,
                selectedCategories = selectedCategories,
                onCategoryClick = onCategoryClick,
                onAllClick = onAllCategoriesClick,
                horizontalPadding = horizontalPadding,
                overHero = isOverHero,
                modifier = Modifier.padding(bottom = if (searchQuery.isNotBlank()) 8.dp else 10.dp)
            )
        }

        AnimatedVisibility(
            visible = searchQuery.isNotBlank(),
            enter = expandVertically(tween(200, easing = WallMotion.MoveEase)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180, easing = WallMotion.MoveEase)) + fadeOut(tween(140))
        ) {
            ActiveTagFilterBanner(
                query = searchQuery.trim(),
                resultCount = resultCount,
                overHero = isOverHero,
                horizontalPadding = horizontalPadding,
                onBack = onBackFromSearch,
                onClear = onClearSearch
            )
        }
    }
}

@Composable
private fun ActiveTagFilterBanner(
    query: String,
    resultCount: Int,
    overHero: Boolean,
    horizontalPadding: Dp,
    onBack: () -> Unit,
    onClear: () -> Unit
) {
    val tokens = WallTheme.tokens
    val haptic = LocalHapticFeedback.current
    val countLabel = if (resultCount == 1) "1 wallpaper" else "$resultCount wallpapers"

    Surface(
        shape = CircleShape,
        color = if (overHero) HeroFrostedBg else tokens.card,
        border = BorderStroke(
            width = 1.dp,
            color = if (overHero) HeroFrostedBorder else tokens.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .padding(bottom = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (overHero) Color.White.copy(alpha = 0.14f) else tokens.control,
                modifier = Modifier
                    .size(32.dp)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back to all wallpapers",
                        tint = if (overHero) Color.White else tokens.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "#$query",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (overHero) Color.White else tokens.textPrimary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "· $countLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (overHero) Color.White.copy(alpha = 0.78f) else tokens.textSecondary,
                    maxLines = 1
                )
            }

            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .size(32.dp)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClear()
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear tag filter",
                        tint = if (overHero) Color.White.copy(alpha = 0.85f) else tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeProfileIconButton(
    backdrop: LayerBackdrop?,
    authState: AuthState,
    isOverHero: Boolean,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "home_profile_press"
    )
    val signedInUser = (authState as? AuthState.SignedIn)?.snapshot?.user
    val avatarUrl = signedInUser?.imageUrl?.takeIf { it.isNotBlank() }

    Surface(
        shape = CircleShape,
        color = if (backdrop != null) Color.Transparent else if (isOverHero) HeroFrostedBg else tokens.card,
        border = if (backdrop == null) BorderStroke(1.dp, if (isOverHero) HeroFrostedBorder else tokens.border) else null,
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .artworkGlass(backdrop, CircleShape, castShadow = false)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = feedbackClick(onClick)
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (avatarUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(avatarUrl)
                        .size(108, 108)
                        .precision(Precision.INEXACT)
                        .crossfade(140)
                        .build(),
                    contentDescription = signedInUser.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Profile",
                    tint = if (isOverHero && backdrop == null) Color.White else tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeWallpaperGrid(
    gridState: androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState,
    columns: Int,
    horizontalPadding: Dp,
    topPadding: Dp,
    bottomPadding: Dp,
    heroWallpapers: List<Wallpaper>,
    heroHeight: Dp,
    isDesktopMode: Boolean,
    isHeroVisibleState: State<Boolean>,
    wallpapers: List<Wallpaper>,
    viewModel: WallpaperViewModel,
    onRefreshHero: () -> Unit,
    onWallpaperClick: (Wallpaper) -> Unit
) {
    val favoritesState = viewModel.favorites.collectAsState()
    val onToggleFavorite = remember(viewModel) { { wp: Wallpaper -> viewModel.toggleFavorite(wp) } }

    LazyVerticalStaggeredGrid(
        state = gridState,
        columns = StaggeredGridCells.Fixed(columns),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = topPadding,
            bottom = bottomPadding
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalItemSpacing = 10.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        if (heroWallpapers.isNotEmpty()) {
            item(
                key = "__hero_header__",
                span = StaggeredGridItemSpan.FullLine,
                contentType = { "hero_header" }
            ) {
                AutoScrollHeroHeader(
                    wallpapers = heroWallpapers,
                    heroHeight = heroHeight,
                    horizontalBleed = horizontalPadding,
                    isDesktopMode = isDesktopMode,
                    isHeroVisibleState = isHeroVisibleState,
                    onRefreshHero = onRefreshHero,
                    onWallpaperClick = onWallpaperClick
                )
            }
        }

        items(
            items = wallpapers,
            key = { it.fileName },
            contentType = { "wallpaper" }
        ) { wallpaper ->
            HomeWallpaperGridItem(
                wallpaper = wallpaper,
                favoritesState = favoritesState,
                onFavoriteClick = onToggleFavorite,
                onClick = onWallpaperClick,
                modifier = Modifier.animateItem(
                    fadeInSpec = tween(durationMillis = 220, easing = WallEase),
                    placementSpec = WallMotion.SpatialSpring,
                    fadeOutSpec = tween(durationMillis = 140, easing = WallMotion.ExitEase)
                )
            )
        }
    }
}

@Composable
private fun HomeWallpaperGridItem(
    wallpaper: Wallpaper,
    favoritesState: State<Set<String>>,
    onFavoriteClick: (Wallpaper) -> Unit,
    onClick: (Wallpaper) -> Unit,
    modifier: Modifier = Modifier
) {
    val isFavorite = favoritesState.value.contains(wallpaper.fileName)
    WallpaperCard(
        wallpaper = wallpaper,
        isFavorite = isFavorite,
        onFavoriteClick = onFavoriteClick,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun AutoScrollHeroHeader(
    wallpapers: List<Wallpaper>,
    heroHeight: Dp,
    horizontalBleed: Dp,
    isDesktopMode: Boolean,
    isHeroVisibleState: State<Boolean>,
    onRefreshHero: () -> Unit,
    onWallpaperClick: (Wallpaper) -> Unit
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val pagerState = rememberPagerState(pageCount = { wallpapers.size })

    val (heroDecodeWidth, heroDecodeHeight) = remember(density, config.screenWidthDp, heroHeight, isDesktopMode) {
        val screenWPx = with(density) { config.screenWidthDp.dp.roundToPx() }
        val heroHPx = with(density) { heroHeight.roundToPx() }
        val maxW = when {
            screenWPx >= 1600 -> if (isDesktopMode) 1440 else 1280
            isDesktopMode -> 960
            else -> 760
        }
        val maxH = when {
            screenWPx >= 1600 -> if (isDesktopMode) 900 else 1080
            isDesktopMode -> 600
            else -> 900
        }
        val w = screenWPx.coerceIn(480, maxW)
        val h = heroHPx.coerceIn(360, maxH)
        w to h
    }

    LaunchedEffect(wallpapers) {
        if (wallpapers.isNotEmpty() && pagerState.currentPage != 0 && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(0)
        }
    }

    LaunchedEffect(pagerState, wallpapers.size) {
        if (wallpapers.size <= 1) return@LaunchedEffect
        snapshotFlow { isHeroVisibleState.value }
            .distinctUntilChanged()
            .collect { visible ->
                if (!visible) return@collect
                while (true) {
                    delay(4200L)
                    if (!pagerState.isScrollInProgress && isHeroVisibleState.value) {
                        if (pagerState.currentPage >= wallpapers.lastIndex) {
                            pagerState.animateScrollToPage(
                                page = 0,
                                animationSpec = tween(durationMillis = 680, easing = WallMotion.MoveEase)
                            )
                            onRefreshHero()
                        } else {
                            pagerState.animateScrollToPage(
                                page = pagerState.currentPage + 1,
                                animationSpec = tween(durationMillis = 680, easing = WallMotion.MoveEase)
                            )
                        }
                    }
                }
            }
    }

    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                val bleedPx = horizontalBleed.roundToPx()
                val heightPx = heroHeight.roundToPx()
                val fullWidth = constraints.maxWidth + bleedPx * 2
                val placeable = measurable.measure(Constraints.fixed(fullWidth, heightPx))
                layout(constraints.maxWidth, placeable.height) {
                    placeable.placeRelative(-bleedPx, 0)
                }
            }
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val wallpaper = wallpapers[page]
            val cacheUrl = wallpaper.cacheUrl
            val request = remember(cacheUrl, heroDecodeWidth, heroDecodeHeight) {
                ImageRequest.Builder(context)
                    .data(cacheUrl)
                    .size(heroDecodeWidth, heroDecodeHeight)
                    .precision(Precision.INEXACT)
                    .allowRgb565(true)
                    .crossfade(200)
                    .build()
            }
            val handleHeroClick = remember(wallpaper, onWallpaperClick) { { onWallpaperClick(wallpaper) } }
            val bgColor = tokens.bg
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = handleHeroClick
                    )
                    .then(
                        remember(bgColor) {
                            Modifier.drawWithCache {
                                val fadeTop = size.height * 0.84f
                                val bottomFade = Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.65f to bgColor.copy(alpha = 0.65f),
                                    1.0f to bgColor,
                                    startY = fadeTop,
                                    endY = size.height
                                )
                                onDrawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = bottomFade,
                                        topLeft = Offset(0f, fadeTop),
                                        size = Size(size.width, size.height - fadeTop)
                                    )
                                }
                            }
                        }
                    )
            ) {
                AsyncImage(
                    model = request,
                    contentDescription = wallpaper.data?.title ?: wallpaper.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        HeroBottomOverlayBar(
            pagerState = pagerState,
            wallpapers = wallpapers,
            onWallpaperClick = onWallpaperClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = horizontalBleed, vertical = 14.dp)
        )
    }
}

@Composable
private fun HeroBottomOverlayBar(
    pagerState: PagerState,
    wallpapers: List<Wallpaper>,
    onWallpaperClick: (Wallpaper) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeWp = wallpapers.getOrNull(pagerState.currentPage)
    val pageCount = wallpapers.size
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val dotsWidthDp = remember(pageCount) {
            if (pageCount <= 0) 0.dp else ((pageCount - 1) * 15 + 22).dp
        }
        Surface(
            shape = RoundedCornerShape(WallRadius.pill),
            color = HeroFrostedBg,
            border = BorderStroke(1.dp, HeroFrostedBorder)
        ) {
            Canvas(
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .width(dotsWidthDp)
                    .height(4.dp)
            ) {
                val position = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                    .coerceIn(0f, (pageCount - 1).coerceAtLeast(0).toFloat())
                val gapPx = 5.dp.toPx()
                val inactiveW = 10.dp.toPx()
                val activeW = 22.dp.toPx()
                val h = 3.5.dp.toPx()
                val radius = CornerRadius(h * 0.5f, h * 0.5f)
                val y = (size.height - h) * 0.5f
                var x = 0f
                for (i in 0 until pageCount) {
                    val emphasis = (1f - kotlin.math.abs(position - i)).coerceIn(0f, 1f)
                    val w = inactiveW + (activeW - inactiveW) * emphasis
                    val dotAlpha = 0.36f + 0.64f * emphasis
                    drawRoundRect(
                        color = Color.White.copy(alpha = dotAlpha),
                        topLeft = Offset(x, y),
                        size = Size(w, h),
                        cornerRadius = radius
                    )
                    x += w + gapPx
                }
            }
        }

        if (activeWp != null) {
            val catLabel = activeWp.category.removePrefix("#").trim()
            val titleLabel = activeWp.data?.title?.takeIf { it.isNotBlank() }
                ?: catLabel.replaceFirstChar { it.uppercase() }
            if (titleLabel.isNotBlank()) {
                Surface(
                    onClick = feedbackClick { onWallpaperClick(activeWp) },
                    shape = RoundedCornerShape(WallRadius.pill),
                    color = HeroFrostedBg,
                    border = BorderStroke(1.dp, HeroFrostedBorder)
                ) {
                    Text(
                        text = titleLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 170.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OrientationControlPill(
    backdrop: LayerBackdrop?,
    selectedOrientation: String?,
    onSelect: (String?) -> Unit,
    overHero: Boolean,
    compactIconsOnly: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val selectedIndex = when (selectedOrientation) {
        "Mobile" -> 1
        "Desktop" -> 2
        else -> 0
    }
    val slideProgress = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = WallMotion.NavSpring,
        label = "orient_pill_slide"
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            overHero && backdrop == null -> Color(0x52000000)
            tokens.frostedGlass -> tokens.card.copy(alpha = 0.38f)
            else -> tokens.card.copy(alpha = 0.94f)
        },
        animationSpec = WallMotion.ColorSpring,
        label = "orient_container_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (overHero && backdrop == null) Color(0x28FFFFFF) else tokens.borderStrong,
        animationSpec = WallMotion.ColorSpring,
        label = "orient_container_border"
    )
    val indicatorColor by animateColorAsState(
        targetValue = if (overHero && backdrop == null) Color(0x3DFFFFFF) else tokens.accent.copy(alpha = 0.22f),
        animationSpec = WallMotion.ColorSpring,
        label = "orient_indicator_bg"
    )
    val indicatorBorder by animateColorAsState(
        targetValue = if (overHero && backdrop == null) Color(0x52FFFFFF) else tokens.accent.copy(alpha = 0.42f),
        animationSpec = WallMotion.ColorSpring,
        label = "orient_indicator_border"
    )

    Surface(
        shape = RoundedCornerShape(WallRadius.pill),
        color = if (backdrop == null) containerColor else Color.Transparent,
        border = if (backdrop == null) BorderStroke(1.dp, borderColor) else null,
        shadowElevation = 0.dp,
        modifier = modifier.height(40.dp).artworkGlass(backdrop, RoundedCornerShape(WallRadius.pill), castShadow = false)
    ) {
        Layout(
            modifier = Modifier.padding(4.dp),
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(WallRadius.pill))
                        .background(indicatorColor)
                        .then(
                            Modifier.drawWithCache {
                                val stroke = 1.dp.toPx()
                                onDrawBehind {
                                    drawRoundRect(
                                        color = indicatorBorder,
                                        cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
                                    )
                                }
                            }
                        )
                )
                OrientationSegmentItem(
                    selected = selectedIndex == 0,
                    label = "All",
                    icon = null,
                    contentDescription = "All orientations",
                    overHero = overHero && backdrop == null,
                    compactIconsOnly = compactIconsOnly,
                    onClick = { onSelect(null) }
                )
                OrientationSegmentItem(
                    selected = selectedIndex == 1,
                    label = if (compactIconsOnly) null else "Mobile",
                    icon = WallIcons.Phone,
                    contentDescription = "Mobile wallpapers",
                    overHero = overHero && backdrop == null,
                    compactIconsOnly = compactIconsOnly,
                    onClick = { onSelect("Mobile") }
                )
                OrientationSegmentItem(
                    selected = selectedIndex == 2,
                    label = if (compactIconsOnly) null else "Desktop",
                    icon = WallIcons.Monitor,
                    contentDescription = "Desktop wallpapers",
                    overHero = overHero && backdrop == null,
                    compactIconsOnly = compactIconsOnly,
                    onClick = { onSelect("Desktop") }
                )
            }
        ) { measurables, constraints ->
            val gapPx = 2.dp.roundToPx()
            val hPx = constraints.maxHeight
            val childLoose = Constraints(minHeight = hPx, maxHeight = hPx)
            val segPlaceables = (1..3).map { i -> measurables[i].measure(childLoose) }
            val segWidths = IntArray(3) { segPlaceables[it].width }
            val segOffsets = IntArray(3)
            var x = 0
            for (i in 0..2) {
                segOffsets[i] = x
                x += segWidths[i] + if (i < 2) gapPx else 0
            }

            val p = slideProgress.value.coerceIn(0f, 2f)
            val lo = p.toInt().coerceIn(0, 2)
            val hi = (lo + 1).coerceIn(0, 2)
            val t = p - lo
            val indX = (segOffsets[lo] + (segOffsets[hi] - segOffsets[lo]) * t).roundToInt()
            val indW = (segWidths[lo] + (segWidths[hi] - segWidths[lo]) * t).roundToInt().coerceAtLeast(1)

            val indicatorPlaceable = measurables[0].measure(Constraints.fixed(indW, hPx))
            layout(x, hPx) {
                indicatorPlaceable.placeRelative(indX, 0)
                for (i in 0..2) {
                    segPlaceables[i].placeRelative(segOffsets[i], 0)
                }
            }
        }
    }
}

@Composable
private fun OrientationSegmentItem(
    selected: Boolean,
    label: String?,
    icon: ImageVector?,
    contentDescription: String,
    overHero: Boolean,
    compactIconsOnly: Boolean,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val activeFg = if (overHero) Color.White else tokens.accent
    val inactiveFg = if (overHero) Color.White.copy(alpha = 0.72f) else tokens.textSecondary
    val fgColor by animateColorAsState(
        targetValue = if (selected) activeFg else inactiveFg,
        animationSpec = WallMotion.ColorSpring,
        label = "orient_fg"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "orient_press"
    )

    Row(
        modifier = Modifier
            .height(32.dp)
            .defaultMinSize(minWidth = if (compactIconsOnly) 38.dp else 68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(WallRadius.pill))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = feedbackClick(onClick)
            )
            .padding(horizontal = if (label == null) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fgColor,
                modifier = Modifier.size(15.dp)
            )
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
