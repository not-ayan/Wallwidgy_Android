package com.notayan.wallwidgy.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.notayan.wallwidgy.auth.AuthState
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.ui.components.VerticalStaggeredGridScrollbar
import com.notayan.wallwidgy.ui.components.captureGlass
import com.notayan.wallwidgy.ui.components.rememberGlassBackdrop
import com.notayan.wallwidgy.ui.components.WallBackToTopButton
import com.notayan.wallwidgy.ui.components.WallEmptyState
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallScreenHeader
import com.notayan.wallwidgy.ui.components.WallpaperCard
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.components.smoothScrollToTop
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.launch

@Composable
fun FavoritesScreen(
    viewModel: WallpaperViewModel,
    reselectSignal: Int = 0,
    onBrowseWallpapers: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onWallpaperClick: (Wallpaper) -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val layout = rememberWallLayout()
    val scope = rememberCoroutineScope()
    val allWallpapers by viewModel.allWallpapers.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val authState by viewModel.authState.collectAsState()

    val favoriteWallpapers = remember(allWallpapers, favorites) {
        if (allWallpapers.isNotEmpty() && favorites.isNotEmpty()) {
            allWallpapers.filter { favorites.contains(it.fileName) }
        } else {
            emptyList()
        }
    }

    val columns = layout.wallpaperColumns(isDesktopOrientation = false)
    val gridState = rememberLazyStaggeredGridState()

    LaunchedEffect(reselectSignal) {
        if (reselectSignal > 0 && favoriteWallpapers.isNotEmpty()) {
            gridState.smoothScrollToTop()
        }
    }

    val showBackToTop by remember(gridState, columns) {
        derivedStateOf {
            gridState.firstVisibleItemIndex >= (columns * 2).coerceAtLeast(2) &&
                gridState.canScrollBackward
        }
    }

    BackHandler(enabled = showBackToTop) {
        scope.launch { gridState.smoothScrollToTop() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WallScreenHeader(
            title = "Favorites",
            subtitle = if (favoriteWallpapers.isNotEmpty()) {
                "${favoriteWallpapers.size} saved"
            } else {
                "Your saved collection"
            },
            horizontalPadding = layout.horizontalPadding
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (val auth = authState) {
                is AuthState.SignedIn -> {
                    val user = auth.snapshot.user
                    Surface(
                        shape = RoundedCornerShape(WallRadius.pill),
                        color = tokens.control,
                        border = BorderStroke(
                            1.dp,
                            if (auth.syncError != null) tokens.danger.copy(alpha = 0.45f) else tokens.border
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(WallRadius.pill))
                            .clickable(onClick = onOpenProfile)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(tokens.card),
                                contentAlignment = Alignment.Center
                            ) {
                                if (user.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(user.imageUrl)
                                            .precision(Precision.INEXACT)
                                            .crossfade(140)
                                            .build(),
                                        contentDescription = user.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = tokens.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (auth.syncError != null) tokens.danger else tokens.accent)
                            )
                            Text(
                                text = when {
                                    auth.isSyncing -> "Syncing"
                                    auth.syncError != null -> "Retry"
                                    else -> "Synced"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (auth.syncError != null) tokens.danger else tokens.textPrimary
                            )
                        }
                    }
                }
                AuthState.Authorizing -> {
                    Surface(
                        shape = RoundedCornerShape(WallRadius.pill),
                        color = tokens.control,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(WallRadius.pill))
                            .clickable(onClick = onOpenProfile)
                    ) {
                        Text(
                            text = "Waiting",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                AuthState.SignedOut -> {
                    Surface(
                        shape = RoundedCornerShape(WallRadius.pill),
                        color = tokens.control,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(WallRadius.pill))
                            .clickable { viewModel.startBrowserLogin(context) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Sign in",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
            }
            }
        }

        if (favoriteWallpapers.isEmpty()) {
            WallEmptyState(
                icon = Icons.Outlined.FavoriteBorder,
                title = "No favorites saved",
                message = "Tap the heart on any wallpaper to keep it here for quick access.",
                actionLabel = "Browse wallpapers",
                onAction = onBrowseWallpapers
            )
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val onToggleFavorite = remember(viewModel) { { wp: Wallpaper -> viewModel.toggleFavorite(wp) } }
                val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val gridBottomPadding = (if (layout.isWide) 104.dp else 94.dp) + navBottomInset
                val overlayBottomOffset = (if (layout.isWide) 96.dp else 86.dp) + navBottomInset

                val gridBackdrop = rememberGlassBackdrop(tokens.frostedGlass)
                LazyVerticalStaggeredGrid(
                    state = gridState,
                    columns = StaggeredGridCells.Fixed(columns),
                    contentPadding = PaddingValues(
                        start = layout.horizontalPadding,
                        end = layout.horizontalPadding,
                        top = 6.dp,
                        bottom = gridBottomPadding
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 10.dp,
                    modifier = Modifier.fillMaxSize().captureGlass(gridBackdrop, tokens.bg)
                ) {
                    items(
                        items = favoriteWallpapers,
                        key = { it.fileName },
                        contentType = { "wallpaper" }
                    ) { wallpaper ->
                        WallpaperCard(
                            wallpaper = wallpaper,
                            isFavorite = true,
                            onFavoriteClick = onToggleFavorite,
                            onClick = onWallpaperClick
                        )
                    }
                }
                VerticalStaggeredGridScrollbar(
                    gridState = gridState,
                    bottomPadding = overlayBottomOffset
                )
                WallBackToTopButton(
                    visible = showBackToTop,
                    backdrop = gridBackdrop,
                    paddingValues = PaddingValues(
                        end = layout.horizontalPadding,
                        bottom = overlayBottomOffset
                    ),
                    onClick = { scope.launch { gridState.smoothScrollToTop() } }
                )
            }
        }
    }
}
