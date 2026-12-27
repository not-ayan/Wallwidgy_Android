package com.notayan.wallwidgy.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.theme.WallTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ScrollbarPillShape = RoundedCornerShape(WallRadius.pill)

// Encodes (scrollFraction, thumbSizeFraction) inside a value-class Offset (zero heap allocation).
private val HiddenScrollbarSpec = Offset(-1f, 0f)

@Composable
fun BoxScope.VerticalStaggeredGridScrollbar(
    gridState: LazyStaggeredGridState,
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp,
    bottomPadding: Dp = 14.dp,
    endPadding: Dp = 3.dp
) {
    val coroutineScope = rememberCoroutineScope()
    val isVisible by remember(gridState) {
        derivedStateOf {
            (gridState.canScrollBackward || gridState.canScrollForward) &&
                gridState.layoutInfo.totalItemsCount > 0
        }
    }
    if (!isVisible) return

    var lastScrubIndex = remember(gridState) { -1 }

    VerticalScrollbarTrack(
        specProvider = {
            val layoutInfo = gridState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val visible = layoutInfo.visibleItemsInfo
            if (total <= 0 || visible.isEmpty()) {
                HiddenScrollbarSpec
            } else {
                var firstIndex = Int.MAX_VALUE
                var lastIndex = 0
                var firstTopOffset = 0
                var heightSum = 0L
                var heightCount = 0

                for (i in visible.indices) {
                    val item = visible[i]
                    val idx = item.index
                    if (idx < firstIndex) {
                        firstIndex = idx
                        firstTopOffset = -(item.offset.y.coerceAtMost(0))
                    }
                    if (idx > lastIndex) {
                        lastIndex = idx
                    }
                    val h = item.size.height
                    if (h > 0) {
                        heightSum += h
                        heightCount++
                    }
                }

                val visibleSpan = (lastIndex - firstIndex + 1).coerceAtLeast(1)
                val thumbSizeFraction = (visibleSpan.toFloat() / total.toFloat()).coerceIn(0.08f, 0.45f)
                val progress = when {
                    !gridState.canScrollBackward -> 0f
                    !gridState.canScrollForward -> 1f
                    else -> {
                        val avgHeight = if (heightCount > 0) {
                            (heightSum.toFloat() / heightCount).coerceAtLeast(1f)
                        } else {
                            240f
                        }
                        val partialItem = (firstTopOffset / avgHeight).coerceIn(0f, 1f)
                        val maxScrollableItems = (total - visibleSpan).coerceAtLeast(1).toFloat()
                        ((firstIndex + partialItem) / maxScrollableItems).coerceIn(0f, 1f)
                    }
                }
                Offset(progress, thumbSizeFraction)
            }
        },
        isScrollInProgressProvider = { gridState.isScrollInProgress },
        onScrubToFraction = { fraction ->
            val maxIndex = (gridState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            val targetIndex = (fraction.coerceIn(0f, 1f) * maxIndex).roundToInt()
            if (targetIndex != lastScrubIndex) {
                lastScrubIndex = targetIndex
                coroutineScope.launch {
                    gridState.scrollToItem(targetIndex)
                }
            }
        },
        onScrubEnd = { lastScrubIndex = -1 },
        modifier = modifier
            .align(Alignment.CenterEnd)
            .padding(top = topPadding, bottom = bottomPadding, end = endPadding)
    )
}

@Composable
fun BoxScope.VerticalLazyListScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp,
    bottomPadding: Dp = 14.dp,
    endPadding: Dp = 3.dp
) {
    val coroutineScope = rememberCoroutineScope()
    val isVisible by remember(listState) {
        derivedStateOf {
            (listState.canScrollBackward || listState.canScrollForward) &&
                listState.layoutInfo.totalItemsCount > 0
        }
    }
    if (!isVisible) return

    var lastScrubIndex = remember(listState) { -1 }

    VerticalScrollbarTrack(
        specProvider = {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val visible = layoutInfo.visibleItemsInfo
            if (total <= 0 || visible.isEmpty()) {
                HiddenScrollbarSpec
            } else {
                val visibleCount = visible.size.coerceAtLeast(1)
                val firstItem = visible[0]
                val thumbSizeFraction = (visibleCount.toFloat() / total.toFloat()).coerceIn(0.10f, 0.50f)
                val progress = when {
                    !listState.canScrollBackward -> 0f
                    !listState.canScrollForward -> 1f
                    else -> {
                        val itemH = firstItem.size.coerceAtLeast(1).toFloat()
                        val partial = (-firstItem.offset / itemH).coerceIn(0f, 1f)
                        val maxItems = (total - visibleCount).coerceAtLeast(1).toFloat()
                        ((firstItem.index + partial) / maxItems).coerceIn(0f, 1f)
                    }
                }
                Offset(progress, thumbSizeFraction)
            }
        },
        isScrollInProgressProvider = { listState.isScrollInProgress },
        onScrubToFraction = { fraction ->
            val maxIndex = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            val targetIndex = (fraction.coerceIn(0f, 1f) * maxIndex).roundToInt()
            if (targetIndex != lastScrubIndex) {
                lastScrubIndex = targetIndex
                coroutineScope.launch {
                    listState.scrollToItem(targetIndex)
                }
            }
        },
        onScrubEnd = { lastScrubIndex = -1 },
        modifier = modifier
            .align(Alignment.CenterEnd)
            .padding(top = topPadding, bottom = bottomPadding, end = endPadding)
    )
}

@Composable
fun BoxScope.VerticalScrollStateScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp,
    bottomPadding: Dp = 14.dp,
    endPadding: Dp = 3.dp
) {
    val coroutineScope = rememberCoroutineScope()
    val isVisible by remember(scrollState) {
        derivedStateOf { scrollState.maxValue > 0 }
    }
    if (!isVisible) return

    VerticalScrollbarTrack(
        specProvider = {
            val maxVal = scrollState.maxValue
            if (maxVal <= 0) {
                HiddenScrollbarSpec
            } else {
                val viewport = scrollState.viewportSize.coerceAtLeast(1)
                val thumbSizeFraction = (viewport.toFloat() / (viewport + maxVal).toFloat()).coerceIn(0.14f, 0.65f)
                val progress = (scrollState.value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                Offset(progress, thumbSizeFraction)
            }
        },
        isScrollInProgressProvider = { scrollState.isScrollInProgress },
        onScrubToFraction = { fraction ->
            val targetPx = (fraction.coerceIn(0f, 1f) * scrollState.maxValue).roundToInt()
            coroutineScope.launch {
                scrollState.scrollTo(targetPx)
            }
        },
        onScrubEnd = {},
        modifier = modifier
            .align(Alignment.CenterEnd)
            .padding(top = topPadding, bottom = bottomPadding, end = endPadding)
    )
}

@Composable
private fun VerticalScrollbarTrack(
    specProvider: () -> Offset,
    isScrollInProgressProvider: () -> Boolean,
    onScrubToFraction: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val haptic = LocalHapticFeedback.current
    val latestSpecProvider by rememberUpdatedState(specProvider)
    val latestScrollInProgressProvider by rememberUpdatedState(isScrollInProgressProvider)
    val latestOnScrub by rememberUpdatedState(onScrubToFraction)
    val latestOnScrubEnd by rememberUpdatedState(onScrubEnd)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    // 0f = idle, 1f = active/scrolling, 2f = dragging (read solely in Draw phase)
    val emphasisAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        snapshotFlow {
            when {
                isDragging -> 2f
                latestScrollInProgressProvider() -> 1f
                else -> 0f
            }
        }.collectLatest { targetState ->
            if (targetState > 0f) {
                emphasisAnim.animateTo(
                    targetValue = targetState,
                    animationSpec = tween(durationMillis = 160, easing = WallMotion.MoveEase)
                )
            } else {
                delay(850)
                emphasisAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 260, easing = WallMotion.ExitEase)
                )
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxHeight()
            .width(22.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val maxH = size.height.toFloat().coerceAtLeast(1f)
                    val target = (offset.y / maxH).coerceIn(0f, 1f)
                    dragFraction = target
                    latestOnScrub(target)
                    latestOnScrubEnd()
                }
            }
            .pointerInput(Unit) {
                var currentY = 0f
                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        currentY = startOffset.y
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val maxH = size.height.toFloat().coerceAtLeast(1f)
                        val target = (currentY / maxH).coerceIn(0f, 1f)
                        dragFraction = target
                        latestOnScrub(target)
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        currentY += dragAmount
                        val maxH = size.height.toFloat().coerceAtLeast(1f)
                        val target = (currentY / maxH).coerceIn(0f, 1f)
                        dragFraction = target
                        latestOnScrub(target)
                    },
                    onDragEnd = {
                        isDragging = false
                        latestOnScrubEnd()
                    },
                    onDragCancel = {
                        isDragging = false
                        latestOnScrubEnd()
                    }
                )
            }
    ) {
        val spec = latestSpecProvider()
        val scrollFraction = spec.x
        val thumbSizeFraction = spec.y
        if (scrollFraction < 0f || thumbSizeFraction <= 0f) return@Canvas

        val emphasis = emphasisAnim.value
        val activeT = emphasis.coerceIn(0f, 1f)
        val dragT = (emphasis - 1f).coerceIn(0f, 1f)

        val trackHeightPx = size.height
        val minThumbPx = 36.dp.toPx()
        val thumbHeightPx = (trackHeightPx * thumbSizeFraction)
            .coerceIn(minThumbPx.coerceAtMost(trackHeightPx), trackHeightPx)
        val maxOffsetPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
        val displayFraction = if (isDragging) dragFraction else scrollFraction
        val offsetPx = displayFraction.coerceIn(0f, 1f) * maxOffsetPx

        if (dragT > 0.02f) {
            val trackW = 2.dp.toPx()
            val trackRadius = CornerRadius(trackW / 2f, trackW / 2f)
            drawRoundRect(
                color = tokens.border.copy(alpha = 0.65f * dragT),
                topLeft = Offset(size.width - trackW, 0f),
                size = Size(trackW, trackHeightPx),
                cornerRadius = trackRadius
            )
        }

        val thumbWidthDp = 3.5f + (activeT * 1.5f) + (dragT * 1f)
        val thumbWidthPx = thumbWidthDp.dp.toPx()
        val thumbAlpha = 0.42f + (activeT * 0.44f) + (dragT * 0.14f)
        val thumbColor = lerp(tokens.textSecondary, tokens.accent, activeT)
        val cornerRadius = CornerRadius(thumbWidthPx / 2f, thumbWidthPx / 2f)

        drawRoundRect(
            color = thumbColor.copy(alpha = thumbAlpha.coerceIn(0f, 1f)),
            topLeft = Offset(size.width - thumbWidthPx, offsetPx),
            size = Size(thumbWidthPx, thumbHeightPx),
            cornerRadius = cornerRadius
        )
    }
}

@Composable
fun BoxScope.WallBackToTopButton(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    paddingValues: PaddingValues = PaddingValues(end = 16.dp, bottom = 16.dp),
    backdrop: LayerBackdrop? = null
) {
    val tokens = WallTheme.tokens
    val haptic = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180, easing = WallEase)) + scaleIn(WallMotion.PopSpring, initialScale = 0.78f),
        exit = fadeOut(tween(140, easing = WallMotion.ExitEase)) + scaleOut(tween(150, easing = WallMotion.ExitEase), targetScale = 0.78f),
        modifier = modifier
            .align(Alignment.BottomEnd)
            .padding(paddingValues)
    ) {
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            shape = CircleShape,
            color = if (backdrop == null) tokens.card.copy(alpha = 0.92f) else Color.Transparent,
            border = if (backdrop == null) wallSurfaceBorder(tokens.borderStrong, tokens.card) else null,
            shadowElevation = if (backdrop == null) 6.dp else 0.dp,
            modifier = Modifier
                .size(if (backdrop == null) 42.dp else 48.dp)
                .artworkGlass(backdrop, CircleShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowUp,
                    contentDescription = "Back to top",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

suspend fun LazyStaggeredGridState.smoothScrollToTop() {
    if (firstVisibleItemIndex > 28) {
        scrollToItem(18)
    }
    animateScrollToItem(0)
}
