package com.notayan.wallwidgy.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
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
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.cacheUrl
import com.notayan.wallwidgy.ui.components.CategoryBar
import com.notayan.wallwidgy.ui.components.InteractiveSearchModal
import com.notayan.wallwidgy.ui.components.VerticalStaggeredGridScrollbar
import com.notayan.wallwidgy.ui.components.WallBackToTopButton
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallEmptyState
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallpaperCard
import com.notayan.wallwidgy.ui.components.WallpaperShimmerGrid
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.components.smoothScrollToTop
import com.notayan.wallwidgy.ui.icons.Casino
import com.notayan.wallwidgy.ui.icons.CloudOff
import com.notayan.wallwidgy.ui.icons.DesktopWindows
import com.notayan.wallwidgy.ui.icons.ImageSearch
import com.notayan.wallwidgy.ui.icons.StayCurrentPortrait
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.viewmodel.UiState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val HeroFrostedBg = Color(0x6E000000)
private val HeroFrostedBorder = Color(0x2EFFFFFF)
private val HeroSelectedBg = Color(0xFFF6F6F4)
private val HeroSelectedFg = Color(0xFF10120E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: WallpaperViewModel,
    reselectSignal: Int = 0,
    onWallpaperClick: (Wallpaper) -> Unit
) {
    val layout = rememberWallLayout()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val uiState by viewModel.uiState.collectAsState()
    val feedState by viewModel.feedState.collectAsState()
    val filteredWallpapers = feedState.wallpapers
    val categories by viewModel.availableCategories.collectAsState()
    val selectedCategories by viewModel.selectedCategories.collectAsState()
    val selectedOrientation by viewModel.selectedOrientation.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isRandomSort by viewModel.isRandomSort.collectAsState()
    val heroHeaderEnabled by viewModel.heroHeaderEnabled.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()

    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var scrollToTopRequest by remember { mutableIntStateOf(0) }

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
        selectedCategories,
        selectedOrientation,
        isRandomSort
    ) {
        derivedStateOf {
            selectedCategories.isNotEmpty() ||
                selectedOrientation != null ||
                isRandomSort ||
                canBackScrollToTopState.value
        }
    }

    BackHandler(enabled = backEnabled && !isSearchExpanded) {
        when {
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
    val navBottomInset = if (layout.isWide) {
        0.dp
    } else {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    }
    val gridBottomPadding = if (layout.isWide) 20.dp else 94.dp + navBottomInset
    val overlayBottomOffset = if (layout.isWide) 16.dp else 86.dp + navBottomInset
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
            modifier = Modifier.fillMaxSize()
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
                                    isSearchExpanded = false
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

                            val heroFadeThresholdPx = with(density) { 180.dp.roundToPx() }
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
                                if (scrollToTopRequest > 0) {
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
                                    onWallpaperClick = onWallpaperClick
                                )
                                VerticalStaggeredGridScrollbar(
                                    gridState = gridState,
                                    topPadding = topChromeHeightDp + 6.dp,
                                    bottomPadding = overlayBottomOffset
                                )
                                val showBackToTop by canBackScrollToTopState
                                WallBackToTopButton(
                                    visible = showBackToTop,
                                    paddingValues = PaddingValues(bottom = overlayBottomOffset),
                                    onClick = { scope.launch { gridState.smoothScrollToTop() } }
                                )
                            }
                        }
                    }
                }
            }
        }

        HomeTopNavigationOverlay(
            showHero = showHero,
            isGridScrolledOverHeroState = isGridScrolledOverHeroState,
            isWide = layout.isWide,
            horizontalPadding = layout.horizontalPadding,
            selectedOrientation = selectedOrientation,
            isSearchExpanded = isSearchExpanded,
            isRandomSort = isRandomSort,
            categories = categories,
            selectedCategories = selectedCategories,
            onSelectOrientation = viewModel::setOrientation,
            onToggleSearch = { isSearchExpanded = !isSearchExpanded },
            onToggleRandomSort = viewModel::toggleRandomSort,
            onReshuffleRandomSort = viewModel::reshuffleRandomSort,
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

        InteractiveSearchModal(
            visible = isSearchExpanded,
            viewModel = viewModel,
            onDismiss = { isSearchExpanded = false },
            onSelectWallpaper = onWallpaperClick
        )
    }
}

@Composable
private fun HomeTopNavigationOverlay(
    showHero: Boolean,
    isGridScrolledOverHeroState: State<Boolean>,
    isWide: Boolean,
    horizontalPadding: Dp,
    selectedOrientation: String?,
    isSearchExpanded: Boolean,
    isRandomSort: Boolean,
    categories: List<String>,
    selectedCategories: Set<String>,
    onSelectOrientation: (String?) -> Unit,
    onToggleSearch: () -> Unit,
    onToggleRandomSort: () -> Unit,
    onReshuffleRandomSort: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onAllCategoriesClick: () -> Unit,
    onHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val haptic = LocalHapticFeedback.current
    val isOverHero by remember(showHero) {
        derivedStateOf { showHero && isGridScrolledOverHeroState.value }
    }

    // Animates in Draw phase only (zero recomposition during fade transition)
    val solidBackdropAnim = remember { Animatable(if (isOverHero) 0f else 1f) }
    LaunchedEffect(isOverHero) {
        solidBackdropAnim.animateTo(
            targetValue = if (isOverHero) 0f else 1f,
            animationSpec = tween(durationMillis = 200, easing = WallEase)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { onHeightChanged(it.height) }
            .drawWithCache {
                val heroGradient = Brush.verticalGradient(
                    colors = listOf(
                        Color(0x75000000),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height
                )
                val featherHeight = 10.dp.toPx().coerceAtMost(size.height * 0.25f)
                val solidEndFraction = ((size.height - featherHeight) / size.height.coerceAtLeast(1f))
                    .coerceIn(0.6f, 0.98f)
                val scrolledBackdrop = Brush.verticalGradient(
                    0.0f to tokens.bg.copy(alpha = 0.96f),
                    solidEndFraction to tokens.bg.copy(alpha = 0.94f),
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
                        selectedOrientation = selectedOrientation,
                        onSelect = onSelectOrientation,
                        overHero = isOverHero,
                        compactIconsOnly = false
                    )
                } else {
                    OrientationControlPill(
                        selectedOrientation = selectedOrientation,
                        onSelect = onSelectOrientation,
                        overHero = isOverHero,
                        compactIconsOnly = true
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WallCircleIconButton(
                    icon = if (isSearchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                    contentDescription = if (isSearchExpanded) "Close search" else "Search wallpapers",
                    containerColor = when {
                        isSearchExpanded -> tokens.accent
                        isOverHero -> HeroFrostedBg
                        else -> tokens.card
                    },
                    iconTint = when {
                        isSearchExpanded -> tokens.onAccent
                        isOverHero -> Color.White
                        else -> tokens.textPrimary
                    },
                    borderColor = when {
                        isSearchExpanded -> tokens.accent
                        isOverHero -> HeroFrostedBorder
                        else -> tokens.border
                    },
                    onClick = onToggleSearch
                )
                WallCircleIconButton(
                    icon = Icons.Outlined.Casino,
                    contentDescription = if (isRandomSort) "Shuffle sort active (tap for default order)" else "Shuffle wallpaper order",
                    containerColor = when {
                        isRandomSort && isOverHero -> HeroSelectedBg
                        isRandomSort -> tokens.accent
                        isOverHero -> HeroFrostedBg
                        else -> tokens.card
                    },
                    iconTint = when {
                        isRandomSort && isOverHero -> HeroSelectedFg
                        isRandomSort -> tokens.onAccent
                        isOverHero -> Color.White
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
            }
        }

        if (categories.isNotEmpty()) {
            CategoryBar(
                categories = categories,
                selectedCategories = selectedCategories,
                onCategoryClick = onCategoryClick,
                onAllClick = onAllCategoriesClick,
                horizontalPadding = horizontalPadding,
                overHero = isOverHero,
                modifier = Modifier.padding(bottom = 10.dp)
            )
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
                onClick = onWallpaperClick
            )
        }
    }
}

@Composable
private fun HomeWallpaperGridItem(
    wallpaper: Wallpaper,
    favoritesState: State<Set<String>>,
    onFavoriteClick: (Wallpaper) -> Unit,
    onClick: (Wallpaper) -> Unit
) {
    val isFavorite = favoritesState.value.contains(wallpaper.fileName)
    WallpaperCard(
        wallpaper = wallpaper,
        isFavorite = isFavorite,
        onFavoriteClick = onFavoriteClick,
        onClick = onClick
    )
}

@Composable
private fun AutoScrollHeroHeader(
    wallpapers: List<Wallpaper>,
    heroHeight: Dp,
    horizontalBleed: Dp,
    isDesktopMode: Boolean,
    isHeroVisibleState: State<Boolean>,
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
        val w = screenWPx.coerceIn(480, if (isDesktopMode) 840 else 720)
        val h = heroHPx.coerceIn(360, if (isDesktopMode) 540 else 860)
        w to h
    }

    LaunchedEffect(pagerState, wallpapers) {
        if (wallpapers.size <= 1) return@LaunchedEffect
        snapshotFlow { isHeroVisibleState.value }
            .distinctUntilChanged()
            .collect { visible ->
                if (!visible) return@collect
                while (true) {
                    delay(4200L)
                    if (!pagerState.isScrollInProgress && isHeroVisibleState.value) {
                        val nextPage = (pagerState.currentPage + 1) % wallpapers.size
                        pagerState.animateScrollToPage(
                            page = nextPage,
                            animationSpec = tween(durationMillis = 550, easing = WallEase)
                        )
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
                    .allowHardware(false)
                    .allowRgb565(true)
                    .crossfade(false)
                    .build()
            }
            val handleHeroClick = remember(wallpaper, onWallpaperClick) { { onWallpaperClick(wallpaper) } }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = handleHeroClick
                    )
                    .drawWithCache {
                        val fadeTop = size.height * 0.55f
                        val bottomFade = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.64f to tokens.bg.copy(alpha = 0.72f),
                            1.0f to tokens.bg,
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
        Canvas(
            modifier = Modifier
                .width(dotsWidthDp)
                .height(4.dp)
        ) {
            val active = pagerState.currentPage
            val gapPx = 5.dp.toPx()
            val inactiveW = 10.dp.toPx()
            val activeW = 22.dp.toPx()
            val h = 3.5.dp.toPx()
            val radius = CornerRadius(h * 0.5f, h * 0.5f)
            val y = (size.height - h) * 0.5f
            var x = 0f
            for (i in 0 until pageCount) {
                val w = if (i == active) activeW else inactiveW
                drawRoundRect(
                    color = if (i == active) Color.White else Color.White.copy(alpha = 0.36f),
                    topLeft = Offset(x, y),
                    size = Size(w, h),
                    cornerRadius = radius
                )
                x += w + gapPx
            }
        }

        if (activeWp != null) {
            val catLabel = activeWp.category.removePrefix("#").trim()
            val titleLabel = activeWp.data?.title?.takeIf { it.isNotBlank() }
                ?: catLabel.replaceFirstChar { it.uppercase() }
            if (titleLabel.isNotBlank()) {
                Surface(
                    onClick = { onWallpaperClick(activeWp) },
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
    selectedOrientation: String?,
    onSelect: (String?) -> Unit,
    overHero: Boolean,
    compactIconsOnly: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    Surface(
        shape = RoundedCornerShape(WallRadius.pill),
        color = if (overHero) HeroFrostedBg else tokens.card,
        border = BorderStroke(1.dp, if (overHero) HeroFrostedBorder else tokens.border),
        modifier = modifier.height(40.dp)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            OrientationSegmentItem(
                selected = selectedOrientation == null,
                label = "All",
                icon = null,
                contentDescription = "All orientations",
                overHero = overHero,
                onClick = { onSelect(null) }
            )
            OrientationSegmentItem(
                selected = selectedOrientation == "Mobile",
                label = if (compactIconsOnly) null else "Mobile",
                icon = Icons.Outlined.StayCurrentPortrait,
                contentDescription = "Mobile wallpapers",
                overHero = overHero,
                onClick = { onSelect("Mobile") }
            )
            OrientationSegmentItem(
                selected = selectedOrientation == "Desktop",
                label = if (compactIconsOnly) null else "Desktop",
                icon = Icons.Outlined.DesktopWindows,
                contentDescription = "Desktop wallpapers",
                overHero = overHero,
                onClick = { onSelect("Desktop") }
            )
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
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val activeBg = if (overHero) HeroSelectedBg else tokens.accent
    val activeFg = if (overHero) HeroSelectedFg else tokens.onAccent
    val inactiveFg = if (overHero) Color.White.copy(alpha = 0.84f) else tokens.textSecondary

    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(WallRadius.pill))
            .background(if (selected) activeBg else Color.Transparent)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = if (label == null) 11.dp else 13.dp),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null && label == null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) activeFg else inactiveFg,
                modifier = Modifier.size(17.dp)
            )
        } else if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) activeFg else inactiveFg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
