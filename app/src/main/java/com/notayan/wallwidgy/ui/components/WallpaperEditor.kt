package com.notayan.wallwidgy.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun WallpaperEditor(
    bitmap: Bitmap,
    onCancel: () -> Unit,
    onDone: (Bitmap) -> Unit,
    isSystemDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()

    var isProcessing by remember { androidx.compose.runtime.mutableStateOf(false) }
    var activeTab by remember { androidx.compose.runtime.mutableStateOf("Brightness") }

    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }

    var cropLeft by remember { mutableFloatStateOf(0f) }
    var cropTop by remember { mutableFloatStateOf(0f) }
    var cropRight by remember { mutableFloatStateOf(1f) }
    var cropBottom by remember { mutableFloatStateOf(1f) }

    val applyEditsAndFinish: () -> Unit = {
        isProcessing = true
        scope.launch {
            val edited = withContext(Dispatchers.IO) {
                processBitmap(
                    bitmap,
                    cropLeft,
                    cropTop,
                    cropRight,
                    cropBottom,
                    brightness,
                    contrast,
                    saturation
                )
            }
            isProcessing = false
            onDone(edited)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* Consume background clicks */ }
    ) {
        if (isProcessing) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = accentColor)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Processing image...",
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else if (layout.isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left: Studio crop/preview area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    EditorTopBar(onCancel = onCancel, horizontalPadding = layout.horizontalPadding)
                    EditorPreviewCanvas(
                        bitmap = bitmap,
                        brightness = brightness,
                        contrast = contrast,
                        saturation = saturation,
                        cropLeft = cropLeft,
                        cropTop = cropTop,
                        cropRight = cropRight,
                        cropBottom = cropBottom,
                        onCropChanged = { l, t, r, b ->
                            cropLeft = l
                            cropTop = t
                            cropRight = r
                            cropBottom = b
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(tokens.border)
                )

                // Right: Controls rail
                Surface(
                    color = tokens.card,
                    modifier = Modifier
                        .width(360.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            Text(
                                text = "Adjustments",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary
                            )

                            AdjustmentTabSelector(
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it }
                            )

                            val activeDisplayValue = remember(activeTab, brightness, contrast, saturation) {
                                getDisplayValue(
                                    activeTab,
                                    when (activeTab) {
                                        "Brightness" -> brightness
                                        "Contrast" -> contrast
                                        "Saturation" -> saturation
                                        else -> 0f
                                    }
                                )
                            }

                            WheelSlider(
                                value = activeDisplayValue,
                                onValueChange = { newValue ->
                                    val floatVal = getValueFromDisplay(activeTab, newValue)
                                    when (activeTab) {
                                        "Brightness" -> brightness = floatVal
                                        "Contrast" -> contrast = floatVal
                                        "Saturation" -> saturation = floatVal
                                    }
                                },
                                onReset = {
                                    when (activeTab) {
                                        "Brightness" -> brightness = 0f
                                        "Contrast" -> contrast = 1f
                                        "Saturation" -> saturation = 1f
                                    }
                                },
                                accentColor = accentColor,
                                modifier = Modifier.fillMaxWidth()
                            )

                            WallSecondaryPillButton(
                                text = "Reset crop & adjustments",
                                icon = Icons.Outlined.Refresh,
                                onClick = {
                                    brightness = 0f
                                    contrast = 1f
                                    saturation = 1f
                                    cropLeft = 0f
                                    cropTop = 0f
                                    cropRight = 1f
                                    cropBottom = 1f
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        WallPrimaryPillButton(
                            text = "Done",
                            onClick = applyEditsAndFinish,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                EditorTopBar(onCancel = onCancel, horizontalPadding = layout.horizontalPadding)

                EditorPreviewCanvas(
                    bitmap = bitmap,
                    brightness = brightness,
                    contrast = contrast,
                    saturation = saturation,
                    cropLeft = cropLeft,
                    cropTop = cropTop,
                    cropRight = cropRight,
                    cropBottom = cropBottom,
                    onCropChanged = { l, t, r, b ->
                        cropLeft = l
                        cropTop = t
                        cropRight = r
                        cropBottom = b
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.card,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    border = BorderStroke(1.dp, tokens.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AdjustmentTabSelector(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it }
                        )

                        val activeDisplayValue = remember(activeTab, brightness, contrast, saturation) {
                            getDisplayValue(
                                activeTab,
                                when (activeTab) {
                                    "Brightness" -> brightness
                                    "Contrast" -> contrast
                                    "Saturation" -> saturation
                                    else -> 0f
                                }
                            )
                        }

                        WheelSlider(
                            value = activeDisplayValue,
                            onValueChange = { newValue ->
                                val floatVal = getValueFromDisplay(activeTab, newValue)
                                when (activeTab) {
                                    "Brightness" -> brightness = floatVal
                                    "Contrast" -> contrast = floatVal
                                    "Saturation" -> saturation = floatVal
                                }
                            },
                            onReset = {
                                when (activeTab) {
                                    "Brightness" -> brightness = 0f
                                    "Contrast" -> contrast = 1f
                                    "Saturation" -> saturation = 1f
                                }
                            },
                            accentColor = accentColor,
                            modifier = Modifier.fillMaxWidth()
                        )

                        WallPrimaryPillButton(
                            text = "Done",
                            onClick = applyEditsAndFinish,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorTopBar(
    onCancel: () -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp
) {
    val tokens = WallTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Edit wallpaper",
            color = tokens.textPrimary,
            style = MaterialTheme.typography.titleLarge
        )

        WallCircleIconButton(
            icon = Icons.Outlined.Close,
            contentDescription = "Cancel editing",
            onClick = onCancel
        )
    }
}

@Composable
private fun EditorPreviewCanvas(
    bitmap: Bitmap,
    brightness: Float,
    contrast: Float,
    saturation: Float,
    cropLeft: Float,
    cropTop: Float,
    cropRight: Float,
    cropBottom: Float,
    onCropChanged: (Float, Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val bitmapRatio = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
        val maxAvailableWidth = (maxWidth - 24.dp).coerceAtLeast(64.dp)
        val maxAvailableHeight = (maxHeight - 24.dp).coerceAtLeast(64.dp)

        val containerRatio = maxAvailableWidth.value / maxAvailableHeight.value
        val (imageWidth, imageHeight) = if (bitmapRatio > containerRatio) {
            Pair(maxAvailableWidth, maxAvailableWidth / bitmapRatio)
        } else {
            Pair(maxAvailableHeight * bitmapRatio, maxAvailableHeight)
        }

        val previewImageBitmap = remember(bitmap) {
            val maxSide = 1080
            val w = bitmap.width
            val h = bitmap.height
            if (w <= maxSide && h <= maxSide) {
                bitmap.asImageBitmap()
            } else {
                val scale = maxSide.toFloat() / maxOf(w, h).toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1),
                    true
                ).asImageBitmap()
            }
        }

        Box(
            modifier = Modifier.size(imageWidth + 24.dp, imageHeight + 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = previewImageBitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(imageWidth, imageHeight)
                    .clip(RoundedCornerShape(WallRadius.card)),
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(
                    getAdjustedColorMatrix(brightness, contrast, saturation)
                )
            )

            CropOverlay(
                left = cropLeft,
                top = cropTop,
                right = cropRight,
                bottom = cropBottom,
                onCropChanged = onCropChanged,
                modifier = Modifier
                    .size(imageWidth, imageHeight)
                    .align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun AdjustmentTabSelector(
    activeTab: String,
    onSelectTab: (String) -> Unit
) {
    val tokens = WallTheme.tokens
    val tabs = listOf("Brightness", "Contrast", "Saturation")

    Surface(
        shape = RoundedCornerShape(WallRadius.pill),
        color = tokens.control,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            color = if (isSelected) tokens.accent else Color.Transparent,
                            shape = RoundedCornerShape(WallRadius.pill)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab) }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab,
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

@Composable
private fun WheelSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    onReset: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    var lastValue by remember { mutableIntStateOf(value) }
    var floatValue by remember { mutableFloatStateOf(value.toFloat()) }

    if (value != lastValue) {
        lastValue = value
        if (value != floatValue.roundToInt()) {
            floatValue = value.toFloat()
        }
    }

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)

    Surface(
        shape = RoundedCornerShape(WallRadius.pill),
        color = tokens.control,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = tokens.card,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (value > 0) "+$value" else value.toString(),
                        color = tokens.textPrimary,
                        style = MaterialTheme.typography.labelLarge.tabular.copy(fontWeight = FontWeight.Medium)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val tickSpacingPx = 10.dp.toPx()
                            val delta = -dragAmount.x / tickSpacingPx
                            val newFloatValue = (floatValue + delta).coerceIn(-100f, 100f)
                            if (newFloatValue != floatValue) {
                                floatValue = newFloatValue
                                val newIntValue = newFloatValue.roundToInt()
                                if (newIntValue != currentValue) {
                                    currentOnValueChange(newIntValue)
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    val center = width / 2f
                    val tickSpacing = 10.dp.toPx()

                    val maxTicks = (center / tickSpacing).toInt() + 2
                    val startV = (floatValue - maxTicks).roundToInt().coerceIn(-100, 100)
                    val endV = (floatValue + maxTicks).roundToInt().coerceIn(-100, 100)

                    for (v in startV..endV) {
                        val x = center + (v - floatValue) * tickSpacing
                        if (x in 0f..width) {
                            val isMajor = v % 10 == 0
                            val isMedium = v % 5 == 0
                            val tickHeight = when {
                                isMajor -> height * 0.44f
                                isMedium -> height * 0.30f
                                else -> height * 0.18f
                            }
                            val edgeFade = when {
                                x < width * 0.1f -> x / (width * 0.1f)
                                x > width * 0.9f -> (width - x) / (width * 0.1f)
                                else -> 1f
                            }
                            val tickColor = tokens.textPrimary.copy(
                                alpha = (if (isMajor) 0.65f else 0.28f) * edgeFade
                            )
                            drawLine(
                                color = tickColor,
                                start = Offset(x, (height - tickHeight) / 2),
                                end = Offset(x, (height + tickHeight) / 2),
                                strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
                            )
                        }
                    }

                    val indicatorWidth = 3.dp.toPx()
                    val indicatorHeight = height * 0.68f
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(center - indicatorWidth / 2, (height - indicatorHeight) / 2),
                        size = Size(indicatorWidth, indicatorHeight),
                        cornerRadius = CornerRadius(indicatorWidth / 2)
                    )
                }
            }

            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .size(44.dp)
                    .background(tokens.card, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Reset",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CropOverlay(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    onCropChanged: (Float, Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentLeft by rememberUpdatedState(left)
    val currentTop by rememberUpdatedState(top)
    val currentRight by rememberUpdatedState(right)
    val currentBottom by rememberUpdatedState(bottom)
    val currentOnCropChanged by rememberUpdatedState(onCropChanged)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight

        val density = LocalDensity.current
        val wPx = with(density) { w.toPx() }
        val hPx = with(density) { h.toPx() }

        val l = left * wPx
        val t = top * hPx
        val r = right * wPx
        val b = bottom * hPx

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Color.Black.copy(alpha = 0.56f), size = Size(wPx, t))
            drawRect(Color.Black.copy(alpha = 0.56f), topLeft = Offset(0f, b), size = Size(wPx, hPx - b))
            drawRect(Color.Black.copy(alpha = 0.56f), topLeft = Offset(0f, t), size = Size(l, b - t))
            drawRect(Color.Black.copy(alpha = 0.56f), topLeft = Offset(r, t), size = Size(wPx - r, b - t))

            drawRect(
                color = Color.White.copy(alpha = 0.78f),
                topLeft = Offset(l, t),
                size = Size(r - l, b - t),
                style = Stroke(width = 1.dp.toPx())
            )

            val lLen = 16.dp.toPx()
            val lThick = 2.5.dp.toPx()

            drawLine(Color.White, Offset(l, t), Offset(l + lLen, t), lThick)
            drawLine(Color.White, Offset(l, t), Offset(l, t + lLen), lThick)

            drawLine(Color.White, Offset(r, t), Offset(r - lLen, t), lThick)
            drawLine(Color.White, Offset(r, t), Offset(r, t + lLen), lThick)

            drawLine(Color.White, Offset(l, b), Offset(l + lLen, b), lThick)
            drawLine(Color.White, Offset(l, b), Offset(l, b - lLen), lThick)

            drawLine(Color.White, Offset(r, b), Offset(r - lLen, b), lThick)
            drawLine(Color.White, Offset(r, b), Offset(r, b - lLen), lThick)
        }

        val touchSize = 44.dp

        Box(
            modifier = Modifier
                .size(touchSize)
                .offset(w * left - touchSize / 2, h * top - touchSize / 2)
                .pointerInput(wPx, hPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val newL = ((currentLeft * wPx + dragAmount.x) / wPx).coerceIn(0f, currentRight - 0.15f)
                        val newT = ((currentTop * hPx + dragAmount.y) / hPx).coerceIn(0f, currentBottom - 0.15f)
                        currentOnCropChanged(newL, newT, currentRight, currentBottom)
                    }
                }
        )

        Box(
            modifier = Modifier
                .size(touchSize)
                .offset(w * right - touchSize / 2, h * top - touchSize / 2)
                .pointerInput(wPx, hPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val newR = ((currentRight * wPx + dragAmount.x) / wPx).coerceIn(currentLeft + 0.15f, 1f)
                        val newT = ((currentTop * hPx + dragAmount.y) / hPx).coerceIn(0f, currentBottom - 0.15f)
                        currentOnCropChanged(currentLeft, newT, newR, currentBottom)
                    }
                }
        )

        Box(
            modifier = Modifier
                .size(touchSize)
                .offset(w * left - touchSize / 2, h * bottom - touchSize / 2)
                .pointerInput(wPx, hPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val newL = ((currentLeft * wPx + dragAmount.x) / wPx).coerceIn(0f, currentRight - 0.15f)
                        val newB = ((currentBottom * hPx + dragAmount.y) / hPx).coerceIn(currentTop + 0.15f, 1f)
                        currentOnCropChanged(newL, currentTop, currentRight, newB)
                    }
                }
        )

        Box(
            modifier = Modifier
                .size(touchSize)
                .offset(w * right - touchSize / 2, h * bottom - touchSize / 2)
                .pointerInput(wPx, hPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val newR = ((currentRight * wPx + dragAmount.x) / wPx).coerceIn(currentLeft + 0.15f, 1f)
                        val newB = ((currentBottom * hPx + dragAmount.y) / hPx).coerceIn(currentTop + 0.15f, 1f)
                        currentOnCropChanged(currentLeft, currentTop, newR, newB)
                    }
                }
        )
    }
}

private fun getDisplayValue(tab: String, value: Float): Int {
    return when (tab) {
        "Brightness" -> (value * 200f).toInt().coerceIn(-100, 100)
        "Contrast" -> ((value - 1.0f) * 200f).toInt().coerceIn(-100, 100)
        "Saturation" -> ((value - 1.0f) * 100f).toInt().coerceIn(-100, 100)
        else -> 0
    }
}

private fun getValueFromDisplay(tab: String, displayVal: Int): Float {
    return when (tab) {
        "Brightness" -> (displayVal / 200f).coerceIn(-0.5f, 0.5f)
        "Contrast" -> (1.0f + displayVal / 200f).coerceIn(0.5f, 1.5f)
        "Saturation" -> (1.0f + displayVal / 100f).coerceIn(0.0f, 2.0f)
        else -> 0f
    }
}

private fun getAdjustedColorMatrix(brightness: Float, contrast: Float, saturation: Float): ColorMatrix {
    val s = saturation
    val c = contrast
    val b = brightness

    val lumR = 0.213f
    val lumG = 0.715f
    val lumB = 0.072f

    val sr = lumR * (1f - s) + s
    val sg = lumG * (1f - s)
    val sb = lumB * (1f - s)

    val srG = lumR * (1f - s)
    val sgG = lumG * (1f - s) + s
    val sbG = lumB * (1f - s)

    val srB = lumR * (1f - s)
    val sgB = lumG * (1f - s)
    val sbB = lumB * (1f - s) + s

    val o = b * 255f + 128f * (1f - c)

    return ColorMatrix(
        floatArrayOf(
            c * sr, c * sg, c * sb, 0f, o,
            c * srG, c * sgG, c * sbG, 0f, o,
            c * srB, c * sgB, c * sbB, 0f, o,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private fun processBitmap(
    original: Bitmap,
    cropLeft: Float,
    cropTop: Float,
    cropRight: Float,
    cropBottom: Float,
    brightness: Float,
    contrast: Float,
    saturation: Float
): Bitmap {
    val width = original.width
    val height = original.height

    val x = (cropLeft * width).toInt().coerceIn(0, width - 1)
    val y = (cropTop * height).toInt().coerceIn(0, height - 1)
    val w = ((cropRight - cropLeft) * width).toInt().coerceIn(1, width - x)
    val h = ((cropBottom - cropTop) * height).toInt().coerceIn(1, height - y)

    val cropped = Bitmap.createBitmap(original, x, y, w, h)

    val adjusted = Bitmap.createBitmap(cropped.width, cropped.height, cropped.config ?: Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(adjusted)
    val paint = android.graphics.Paint()

    val s = saturation
    val c = contrast
    val b = brightness

    val lumR = 0.213f
    val lumG = 0.715f
    val lumB = 0.072f

    val sr = lumR * (1f - s) + s
    val sg = lumG * (1f - s)
    val sb = lumB * (1f - s)

    val srG = lumR * (1f - s)
    val sgG = lumG * (1f - s) + s
    val sbG = lumB * (1f - s)

    val srB = lumR * (1f - s)
    val sgB = lumG * (1f - s)
    val sbB = lumB * (1f - s) + s

    val o = b * 255f + 128f * (1f - c)

    val androidMatrix = android.graphics.ColorMatrix(
        floatArrayOf(
            c * sr, c * sg, c * sb, 0f, o,
            c * srG, c * sgG, c * sbG, 0f, o,
            c * srB, c * sgB, c * sbB, 0f, o,
            0f, 0f, 0f, 1f, 0f
        )
    )
    paint.colorFilter = android.graphics.ColorMatrixColorFilter(androidMatrix)
    canvas.drawBitmap(cropped, 0f, 0f, paint)

    if (cropped != original && cropped != adjusted) {
        cropped.recycle()
    }

    return adjusted
}
