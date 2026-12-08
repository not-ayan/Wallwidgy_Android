package com.notayan.wallwidgy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.cacheUrl
import com.notayan.wallwidgy.ui.theme.WallTheme

private val CardShape = RoundedCornerShape(WallRadius.card)
private val FavoriteButtonBg = Color(0x8F000000)
private val FavoriteButtonBorder = Color(0x24FFFFFF)

@Composable
fun WallpaperCard(
    wallpaper: Wallpaper,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val isDesktop = wallpaper.orientation.equals("Desktop", ignoreCase = true)

    val aspectRatio = remember(wallpaper.width, wallpaper.height, isDesktop) {
        if (wallpaper.width > 0 && wallpaper.height > 0) {
            (wallpaper.width.toFloat() / wallpaper.height.toFloat()).coerceIn(0.48f, 2.0f)
        } else {
            if (isDesktop) 16f / 10f else 9f / 16f
        }
    }

    val imageRequest = remember(wallpaper.cacheUrl, isDesktop) {
        ImageRequest.Builder(context)
            .data(wallpaper.cacheUrl)
            .size(if (isDesktop) 640 else 380, if (isDesktop) 400 else 680)
            .precision(Precision.INEXACT)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(CardShape)
            .background(tokens.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = wallpaper.data?.title ?: wallpaper.fileName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(FavoriteButtonBg)
                .border(1.dp, FavoriteButtonBorder, CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFavoriteClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
                tint = if (isFavorite) tokens.accent else Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
