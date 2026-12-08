package com.notayan.wallwidgy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notayan.wallwidgy.ui.theme.WallTheme

private val ShimmerShape = RoundedCornerShape(WallRadius.card)

@Composable
fun WallpaperShimmerGrid(
    columns: Int,
    isDesktop: Boolean = false,
    horizontalPadding: Dp = 16.dp
) {
    val tokens = WallTheme.tokens
    val aspectRatios = remember(isDesktop) {
        if (isDesktop) {
            listOf(1.6f, 1.55f, 1.7f, 1.6f, 1.5f, 1.65f)
        } else {
            listOf(0.56f, 0.72f, 0.54f, 0.68f, 0.60f, 0.56f, 0.75f, 0.56f)
        }
    }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(columns),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = 8.dp,
            bottom = 20.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalItemSpacing = 12.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        items(aspectRatios.size, key = { it }) { index ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatios[index])
                    .clip(ShimmerShape)
                    .background(tokens.card)
                    .border(1.dp, tokens.border, ShimmerShape)
            )
        }
    }
}
