package com.notayan.wallwidgy.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private class ShimmerNode(var isDark: Boolean) : Modifier.Node(), DrawModifierNode {
    private var progress = 0f
    private var animJob: Job? = null
    private var cachedWidth = -1f
    private var cachedHeight = -1f
    private var cachedDark = isDark
    private var cachedBrush: Brush? = null

    override fun onAttach() {
        animJob = coroutineScope.launch {
            val durationMs = 1200L
            val startTime = withInfiniteAnimationFrameMillis { it }
            while (isActive) {
                withInfiniteAnimationFrameMillis { frameTime ->
                    val elapsed = (frameTime - startTime) % durationMs
                    progress = elapsed.toFloat() / durationMs.toFloat()
                    invalidateDraw()
                }
            }
        }
    }

    override fun onDetach() {
        animJob?.cancel()
        animJob = null
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return
        if (cachedBrush == null || cachedWidth != w || cachedHeight != h || cachedDark != isDark) {
            val highlight = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.5f)
            cachedBrush = Brush.linearGradient(
                colors = listOf(Color.Transparent, highlight, Color.Transparent),
                start = Offset.Zero,
                end = Offset(w, h)
            )
            cachedWidth = w
            cachedHeight = h
            cachedDark = isDark
        }
        val brush = cachedBrush ?: return
        val offsetX = (-2f * w) + progress * (4f * w)
        clipRect {
            translate(left = offsetX) {
                drawRect(brush = brush, size = Size(w, h))
            }
        }
    }
}

private data class ShimmerElement(val isDark: Boolean) : ModifierNodeElement<ShimmerNode>() {
    override fun create(): ShimmerNode = ShimmerNode(isDark)
    override fun update(node: ShimmerNode) {
        if (node.isDark != isDark) {
            node.isDark = isDark
            node.invalidateDraw()
        }
    }
    override fun InspectorInfo.inspectableProperties() {
        name = "shimmerEffect"
        properties["isDark"] = isDark
    }
}

fun Modifier.shimmerEffect(isDark: Boolean): Modifier = this.then(ShimmerElement(isDark))

@Composable
fun Modifier.shimmerEffect(): Modifier = shimmerEffect(isSystemInDarkTheme())

@Composable
fun WallpaperGridSkeleton(
    isDesktopSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val skeletonItems = remember(isDesktopSelected) {
        if (isDesktopSelected) {
            List(8) { 1.77f }
        } else {
            listOf(
                0.7f,   // Mobile
                1.77f,  // Desktop
                0.7f,   // Mobile
                0.7f,   // Mobile
                1.77f,  // Desktop
                0.7f,   // Mobile
                0.7f,   // Mobile
                1.77f   // Desktop
            )
        }
    }

    LazyVerticalStaggeredGrid(
        columns = if (isDesktopSelected) StaggeredGridCells.Fixed(1) else StaggeredGridCells.Fixed(2),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalItemSpacing = 16.dp,
        modifier = modifier.fillMaxSize()
    ) {
        items(skeletonItems.size) { index ->
            val aspectRatio = skeletonItems[index]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .shimmerEffect(isDark)
            )
        }
    }
}
