package com.notayan.wallwidgy.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.ui.components.WallEmptyState
import com.notayan.wallwidgy.ui.components.WallScreenHeader
import com.notayan.wallwidgy.ui.components.WallpaperCard
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.UiState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel

@Composable
fun FavoritesScreen(
    viewModel: WallpaperViewModel,
    onBrowseWallpapers: () -> Unit = {},
    onWallpaperClick: (Wallpaper) -> Unit
) {
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()
    val uiState by viewModel.uiState.collectAsState()
    val favorites by viewModel.favorites.collectAsState()

    val favoriteWallpapers = remember(uiState, favorites) {
        if (uiState is UiState.Success) {
            (uiState as UiState.Success).wallpapers.filter { favorites.contains(it.fileName) }
        } else {
            emptyList()
        }
    }

    val columns = layout.wallpaperColumns(isDesktopOrientation = false)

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
            if (favoriteWallpapers.isNotEmpty()) {
                Text(
                    text = "${favoriteWallpapers.size}",
                    style = MaterialTheme.typography.labelLarge.tabular,
                    color = tokens.textSecondary,
                    modifier = Modifier.padding(end = 4.dp)
                )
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
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(columns),
                contentPadding = PaddingValues(
                    start = layout.horizontalPadding,
                    end = layout.horizontalPadding,
                    top = 6.dp,
                    bottom = 20.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = favoriteWallpapers,
                    key = { it.fileName },
                    contentType = { "wallpaper" }
                ) { wallpaper ->
                    WallpaperCard(
                        wallpaper = wallpaper,
                        isFavorite = true,
                        onFavoriteClick = { viewModel.toggleFavorite(wallpaper) },
                        onClick = { onWallpaperClick(wallpaper) }
                    )
                }
            }
        }
    }
}
