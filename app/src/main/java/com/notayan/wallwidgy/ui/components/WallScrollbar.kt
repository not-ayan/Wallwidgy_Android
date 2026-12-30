package com.notayan.wallwidgy.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

    // Running average item height keeps the thumb size & progress stable as tall/short cards pass by.
    val heightStats = remember(gridState) { floatArrayOf(0f, 0f) } // [weightedSum, count]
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
                var firstTopOffset = 0
                var laneMin = Int.MAX_VALUE
                var laneMax = Int.MIN_VALUE
                var heightSum = 0L
                var heightCount = 0

                for (i in visible.indices) {
                    val item = visible[i]
                    val idx = item.index
                    if (idx < firstIndex) {
                        firstIndex = idx
                        firstTopOffset = -(item.offset.y.coerceAtMost(0))
                    }
                    if (item.lane < laneMin) laneMin = item.lane
                    if (item.lane > laneMax) laneMax = item.lane
                    val h = item.size.height
                    if (h > 0) {
                        heightSum += h
                        heightCount++
                    }
                }

                if (heightCount > 0) {
                    // Exponential smoothing so a single unusually tall card never jumps the thumb
                    val batchAvg = heightSum.toFloat() / heightCount
                    if (heightStats[1] == 0f) {
                        heightStats[0] = batchAvg
                        heightStats[1] = 1f
                    } else {
                        heightStats[0] = heightStats[0] * 0.90f + batchAvg * 0.10f
                        heightStats[1] = (heightStats[1] + 1f).coerceAtMost(1000f)
                    }
                }

                val laneCount = (laneMax - laneMin + 1).coerceAtLeast(1)
                val avgItemH = if (heightStats[1] > 0f) heightStats[0].coerceAtLeast(1f) else 320f
                val spacing = layoutInfo.mainAxisItemSpacing.toFloat()
                val stepH = avgItemH + spacing
                val totalRows = (total + laneCount - 1) / laneCount
                val totalContentPx = (totalRows * stepH + layoutInfo.beforeContentPadding + layoutInfo.afterContentPadding).coerceAtLeast(1f)
                val viewportPx = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1).toFloat()
                val maxScrollPx = (totalContentPx - viewportPx).coerceAtLeast(1f)

                val thumbSizeFraction = (viewportPx / totalContentPx).coerceIn(0.08f, 0.45f)
                val progress = when {
                    !gridState.canScrollBackward -> 0f
                    !gridState.canScrollForward -> 1f
                    else -> {
                        val approxRow = firstIndex.toFloat() / laneCount.toFloat()
                        val scrolledPx = (approxRow * stepH + firstTopOffset).coerceIn(0f, maxScrollPx)
                        (scrolledPx / maxScrollPx).coerceIn(0f, 1f)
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

    // Cache measured item heights so mixed-height pages (Profile, About) never jump or resize while scrolling.
    val measuredHeights = remember(listState) { HashMap<Int, Int>() }

    VerticalScrollbarTrack(
        specProvider = {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val visible = layoutInfo.visibleItemsInfo
            if (total <= 0 || visible.isEmpty()) {
                HiddenScrollbarSpec
            } else {
                for (i in visible.indices) {
                    val info = visible[i]
                    if (info.size > 0) {
                        measuredHeights[info.index] = info.size
                    }
                }

                val spacing = layoutInfo.mainAxisItemSpacing.toFloat()
                val avgHeight = if (measuredHeights.isNotEmpty()) {
                    var sum = 0L
                    for (h in measuredHeights.values) sum += h
                    (sum.toFloat() / measuredHeights.size).coerceAtLeast(1f)
                } else {
                    180f
                }

                val beforePad = layoutInfo.beforeContentPadding.toFloat()
                val afterPad = layoutInfo.afterContentPadding.toFloat()
                var totalContentPx = beforePad + afterPad + (total - 1).coerceAtLeast(0) * spacing
                for (i in 0 until total) {
                    totalContentPx += measuredHeights[i]?.toFloat() ?: avgHeight
                }
                totalContentPx = totalContentPx.coerceAtLeast(1f)

                val viewportPx = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1).toFloat()
                val maxScrollPx = (totalContentPx - viewportPx).coerceAtLeast(1f)
                val thumbSizeFraction = (viewportPx / totalContentPx).coerceIn(0.10f, 0.55f)

                val progress = when {
                    !listState.canScrollBackward -> 0f
                    !listState.canScrollForward -> 1f
                    else -> {
                        val first = visible[0]
                        var scrolledPx = beforePad + first.index * spacing
                        for (i in 0 until first.index) {
                            scrolledPx += measuredHeights[i]?.toFloat() ?: avgHeight
                        }
                        scrolledPx += (-first.offset).coerceAtLeast(0).toFloat()
                        (scrolledPx / maxScrollPx).coerceIn(0f, 1f)
                    }
                }
                Offset(progress, thumbSizeFraction)
            }
        },
        isScrollInProgressProvider = { listState.isScrollInProgress },
        onScrubToFraction = { fraction ->
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            if (total <= 0) return@VerticalScrollbarTrack
            val spacing = layoutInfo.mainAxisItemSpacing.toFloat()
            val avgHeight = if (measuredHeights.isNotEmpty()) {
                var sum = 0L
                for (h in measuredHeights.values) sum += h
                (sum.toFloat() / measuredHeights.size).coerceAtLeast(1f)
            } else {
                180f
            }
            val beforePad = layoutInfo.beforeContentPadding.toFloat()
            val afterPad = layoutInfo.afterContentPadding.toFloat()
            var totalContentPx = beforePad + afterPad + (total - 1).coerceAtLeast(0) * spacing
            for (i in 0 until total) {
                totalContentPx += measuredHeights[i]?.toFloat() ?: avgHeight
            }
            val viewportPx = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1).toFloat()
            val maxScrollPx = (totalContentPx - viewportPx).coerceAtLeast(0f)
            val targetPx = fraction.coerceIn(0f, 1f) * maxScrollPx

            var acc = beforePad
            var targetIndex = 0
            var targetOffset = 0
            for (i in 0 until total) {
                val h = measuredHeights[i]?.toFloat() ?: avgHeight
                if (targetPx <= acc + h || i == total - 1) {
                    targetIndex = i
                    targetOffset = (targetPx - acc).coerceAtLeast(0f).roundToInt()
                    break
                }
                acc += h + spacing
            }

            coroutineScope.launch {
                listState.scrollToItem(targetIndex, targetOffset)
            }
        },
        onScrubEnd = {},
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
                val minThumbPx = 36.dp.toPx()
                fun yToFraction(y: Float): Float {
                    val trackH = size.height.toFloat().coerceAtLeast(1f)
                    val thumbFraction = latestSpecProvider().y.coerceIn(0f, 1f)
                    val thumbH = (trackH * thumbFraction).coerceIn(minThumbPx.coerceAtMost(trackH), trackH)
                    val maxOffset = (trackH - thumbH).coerceAtLeast(1f)
                    return ((y - thumbH * 0.5f) / maxOffset).coerceIn(0f, 1f)
                }
                detectTapGestures { offset ->
                    val target = yToFraction(offset.y)
                    dragFraction = target
                    latestOnScrub(target)
                    latestOnScrubEnd()
                }
            }
            .pointerInput(Unit) {
                val minThumbPx = 36.dp.toPx()
                fun yToFraction(y: Float): Float {
                    val trackH = size.height.toFloat().coerceAtLeast(1f)
                    val thumbFraction = latestSpecProvider().y.coerceIn(0f, 1f)
                    val thumbH = (trackH * thumbFraction).coerceIn(minThumbPx.coerceAtMost(trackH), trackH)
                    val maxOffset = (trackH - thumbH).coerceAtLeast(1f)
                    return ((y - thumbH * 0.5f) / maxOffset).coerceIn(0f, 1f)
                }
                var currentY = 0f
                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        currentY = startOffset.y
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val target = yToFraction(currentY)
                        dragFraction = target
                        latestOnScrub(target)
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        currentY += dragAmount
                        val target = yToFraction(currentY)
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

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180, easing = WallEase)) + scaleIn(WallMotion.PopSpring, initialScale = 0.78f),
        exit = fadeOut(tween(140, easing = WallMotion.ExitEase)) + scaleOut(tween(150, easing = WallMotion.ExitEase), targetScale = 0.78f),
        modifier = modifier
            .align(Alignment.BottomEnd)
            .padding(paddingValues)
    ) {
        Surface(
            onClick = feedbackClick(onClick),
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
