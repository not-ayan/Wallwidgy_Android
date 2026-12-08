package com.notayan.wallwidgy.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.ui.components.CategoryBar
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallEmptyState
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallScreenHeader
import com.notayan.wallwidgy.ui.components.WallpaperCard
import com.notayan.wallwidgy.ui.components.WallpaperShimmerGrid
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.viewmodel.UiState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: WallpaperViewModel,
    onWallpaperClick: (Wallpaper) -> Unit
) {
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()

    val uiState by viewModel.uiState.collectAsState()
    val filteredWallpapers by viewModel.filteredWallpapers.collectAsState()
    val categories by viewModel.availableCategories.collectAsState()
    val selectedCategories by viewModel.selectedCategories.collectAsState()
    val selectedOrientation by viewModel.selectedOrientation.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var isSearchExpanded by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val scrollKey = "${selectedOrientation}_${selectedCategories.sorted().joinToString(",")}"
    val savedPos = remember(scrollKey) { viewModel.getScrollPosition(scrollKey) }
    val gridState = rememberLazyStaggeredGridState(
        initialFirstVisibleItemIndex = savedPos?.first ?: 0,
        initialFirstVisibleItemScrollOffset = savedPos?.second ?: 0
    )

    DisposableEffect(scrollKey) {
        onDispose {
            viewModel.saveScrollPosition(
                scrollKey,
                gridState.firstVisibleItemIndex,
                gridState.firstVisibleItemScrollOffset
            )
        }
    }

    LaunchedEffect(uiState) {
        if (uiState !is UiState.Loading) {
            isRefreshing = false
        }
    }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            focusRequester.requestFocus()
        } else {
            focusManager.clearFocus()
        }
    }

    BackHandler(enabled = isSearchExpanded) {
        isSearchExpanded = false
        viewModel.setSearchQuery("")
    }

    val columns = layout.wallpaperColumns(isDesktopOrientation = selectedOrientation == "Desktop")

    Column(modifier = Modifier.fillMaxSize()) {
        WallScreenHeader(
            title = "#wallwidgy",
            isBrandTitle = true,
            horizontalPadding = layout.horizontalPadding
        ) {
            if (layout.isWide) {
                OrientationSegmentedControl(
                    selectedOrientation = selectedOrientation,
                    onSelect = viewModel::setOrientation,
                    fillWidth = false
                )
            }
            WallCircleIconButton(
                icon = if (isSearchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                contentDescription = if (isSearchExpanded) "Close search" else "Search wallpapers",
                containerColor = if (isSearchExpanded) tokens.accent else tokens.card,
                iconTint = if (isSearchExpanded) tokens.onAccent else tokens.textPrimary,
                borderColor = if (isSearchExpanded) tokens.accent else tokens.border,
                onClick = {
                    if (isSearchExpanded) {
                        viewModel.setSearchQuery("")
                        isSearchExpanded = false
                    } else {
                        isSearchExpanded = true
                    }
                }
            )
        }

        if (!layout.isWide) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layout.horizontalPadding)
                    .padding(bottom = 10.dp)
            ) {
                OrientationSegmentedControl(
                    selectedOrientation = selectedOrientation,
                    onSelect = viewModel::setOrientation,
                    fillWidth = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        AnimatedVisibility(
            visible = isSearchExpanded,
            enter = fadeIn(tween(180, easing = WallEase)) + expandVertically(tween(200, easing = WallEase)),
            exit = fadeOut(tween(150, easing = WallEase)) + shrinkVertically(tween(180, easing = WallEase))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layout.horizontalPadding)
                    .padding(bottom = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(
                    shape = RoundedCornerShape(WallRadius.pill),
                    color = tokens.card,
                    border = BorderStroke(1.dp, tokens.borderStrong),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search wallpapers, colors, moods...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = viewModel::setSearchQuery,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
                                cursorBrush = SolidColor(tokens.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = tokens.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        viewModel.setSearchQuery("")
                                    }
                            )
                        }
                    }
                }
            }
        }

        if (categories.isNotEmpty()) {
            CategoryBar(
                categories = categories,
                selectedCategories = selectedCategories,
                onCategoryClick = viewModel::toggleCategory,
                onAllClick = viewModel::clearCategories,
                horizontalPadding = layout.horizontalPadding,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                isRefreshing = true
                viewModel.refreshWallpapers()
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (uiState) {
                is UiState.Loading -> {
                    WallpaperShimmerGrid(
                        columns = columns,
                        isDesktop = selectedOrientation == "Desktop",
                        horizontalPadding = layout.horizontalPadding
                    )
                }

                is UiState.Error -> {
                    WallEmptyState(
                        icon = Icons.Outlined.CloudOff,
                        title = "Couldn't load wallpapers",
                        message = (uiState as UiState.Error).message,
                        actionLabel = "Retry",
                        onAction = { viewModel.refreshWallpapers() }
                    )
                }

                is UiState.Success -> {
                    if (filteredWallpapers.isEmpty()) {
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
                    } else {
                        HomeWallpaperGrid(
                            gridState = gridState,
                            columns = columns,
                            horizontalPadding = layout.horizontalPadding,
                            wallpapers = filteredWallpapers,
                            viewModel = viewModel,
                            onWallpaperClick = onWallpaperClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeWallpaperGrid(
    gridState: androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState,
    columns: Int,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    wallpapers: List<Wallpaper>,
    viewModel: WallpaperViewModel,
    onWallpaperClick: (Wallpaper) -> Unit
) {
    val favorites by viewModel.favorites.collectAsState()

    LazyVerticalStaggeredGrid(
        state = gridState,
        columns = StaggeredGridCells.Fixed(columns),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = 6.dp,
            bottom = 20.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalItemSpacing = 12.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            items = wallpapers,
            key = { it.fileName },
            contentType = { "wallpaper" }
        ) { wallpaper ->
            WallpaperCard(
                wallpaper = wallpaper,
                isFavorite = favorites.contains(wallpaper.fileName),
                onFavoriteClick = { viewModel.toggleFavorite(wallpaper) },
                onClick = { onWallpaperClick(wallpaper) }
            )
        }
    }
}

@Composable
private fun OrientationSegmentedControl(
    selectedOrientation: String?,
    onSelect: (String?) -> Unit,
    fillWidth: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val options = listOf(
        null to "All",
        "Mobile" to "Mobile",
        "Desktop" to "Desktop"
    )
    Surface(
        shape = RoundedCornerShape(WallRadius.pill),
        color = tokens.card,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier.defaultMinSize(minHeight = 38.dp)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = selectedOrientation == value
                Box(
                    modifier = Modifier
                        .then(if (fillWidth) Modifier.weight(1f) else Modifier)
                        .background(
                            color = if (isSelected) tokens.accent else androidx.compose.ui.graphics.Color.Transparent,
                            shape = RoundedCornerShape(WallRadius.pill)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(value) }
                        .padding(horizontal = if (fillWidth) 8.dp else 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) tokens.onAccent else tokens.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
