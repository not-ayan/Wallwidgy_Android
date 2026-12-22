package com.notayan.wallwidgy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.notayan.wallwidgy.ui.icons.WallIcons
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
            .size(if (isDesktop) 540 else 340, if (isDesktop) 340 else 600)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .apply {
                if (retryAttempt > 0) {
                    setParameter("retry", retryAttempt)
                }
            }
            .crossfade(180)
            .build()
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val isCardPressed by cardInteraction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isCardPressed) 0.96f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "card_press_scale"
    )

    val favScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.16f else 1f,
        animationSpec = WallMotion.PopSpring,
        label = "fav_icon_scale"
    )
    val favTint by animateColorAsState(
        targetValue = if (isFavorite) tokens.accent else Color.White,
        animationSpec = WallMotion.ColorSpring,
        label = "fav_icon_tint"
    )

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
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(CardShape)
            .background(tokens.card)
            .clickable(
                interactionSource = cardInteraction,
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
                imageVector = if (isFavorite) WallIcons.HeartFilled else WallIcons.HeartOutlined,
                contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
                tint = favTint,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        scaleX = favScale
                        scaleY = favScale
                    }
            )
        }
    }
}
