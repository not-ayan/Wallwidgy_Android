package com.notayan.wallwidgy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
    onFavoriteClick: (Wallpaper) -> Unit,
    onClick: (Wallpaper) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tokens = WallTheme.tokens
    val isDesktop = wallpaper.orientation.equals("Desktop", ignoreCase = true)

    val aspectRatio = remember(wallpaper.width, wallpaper.height, isDesktop) {
        if (wallpaper.width > 0 && wallpaper.height > 0) {
            (wallpaper.width.toFloat() / wallpaper.height.toFloat()).coerceIn(0.48f, 2.0f)
        } else {
            if (isDesktop) 16f / 10f else 9f / 16f
        }
    }

    val cacheUrl = wallpaper.cacheUrl
    var retryAttempt by remember(cacheUrl) { mutableIntStateOf(0) }
    val imageRequest = remember(cacheUrl, isDesktop, retryAttempt) {
        ImageRequest.Builder(context)
            .data(cacheUrl)
            .size(if (isDesktop) 480 else 280, if (isDesktop) 300 else 500)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .allowRgb565(true)
            .apply {
                if (retryAttempt > 0) {
                    setParameter("retry", retryAttempt)
                }
            }
            .crossfade(false)
            .build()
    }

    val handleCardClick = remember(wallpaper, onClick) { { onClick(wallpaper) } }
    val handleFavClick = remember(wallpaper, onFavoriteClick, haptic) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onFavoriteClick(wallpaper)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(CardShape)
            .background(tokens.card)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = handleCardClick
            )
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = wallpaper.data?.title ?: wallpaper.fileName,
            contentScale = ContentScale.Crop,
            onError = {
                if (retryAttempt < 1) {
                    retryAttempt++
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(34.dp)
                .drawBehind {
                    drawCircle(color = FavoriteButtonBg)
                    drawCircle(
                        color = FavoriteButtonBorder,
                        radius = size.minDimension * 0.5f - 0.5.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = handleFavClick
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
