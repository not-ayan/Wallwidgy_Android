package com.notayan.wallwidgy.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val EditorAdjustmentTabs = listOf("Brightness", "Contrast", "Saturation")
private val EditorModeTabs = listOf("Effects", "Adjust", "Crop")

@Stable
private class CropBoundsState {
    var left by mutableFloatStateOf(0f)
    var top by mutableFloatStateOf(0f)
    var right by mutableFloatStateOf(1f)
    var bottom by mutableFloatStateOf(1f)

    fun reset() {
        left = 0f
        top = 0f
        right = 1f
        bottom = 1f
    }
}

@Composable
fun WallpaperEditor(
    bitmap: Bitmap,
    onCancel: () -> Unit,
    onDone: (Bitmap) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()

    var isProcessing by remember { mutableStateOf(false) }
    var editorMode by remember { mutableStateOf("Effects") }
    var activeTab by remember { mutableStateOf("Brightness") }
    var isComparingOriginal by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }

    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var effectConfig by remember { mutableStateOf(WallpaperEffectConfig()) }

    val cropBounds = remember(bitmap) { CropBoundsState() }
    val hasChanges = brightness != 0f ||
        contrast != 1f ||
        saturation != 1f ||
        effectConfig.effect != WallpaperEffect.None ||
        cropBounds.left > 0.001f ||
        cropBounds.top > 0.001f ||
        cropBounds.right < 0.999f ||
        cropBounds.bottom < 0.999f

    val sharpImageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    val basePreviewBitmap by produceState<Bitmap?>(initialValue = null, key1 = bitmap, key2 = layout.widthDp, key3 = layout.heightDp) {
        value = withContext(Dispatchers.Default) {
            val maxSide = if (layout.isWide) 1280 else 1080
            val w = bitmap.width
            val h = bitmap.height
            if (w <= maxSide && h <= maxSide) {
                bitmap
            } else {
                val scale = maxSide.toFloat() / maxOf(w, h).toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1),
                    true
                )
            }
        }
    }

    val previewImageBitmap by produceState<ImageBitmap?>(
        initialValue = sharpImageBitmap,
        key1 = basePreviewBitmap,
        key2 = effectConfig,
        key3 = sharpImageBitmap
    ) {
        if (effectConfig.effect == WallpaperEffect.None) {
            value = sharpImageBitmap
            return@produceState
        }
        val base = basePreviewBitmap ?: return@produceState
        // Light debounce while scrubbing sliders so rendering stays silky smooth
        delay(24)
        value = withContext(Dispatchers.Default) {
            applyWallpaperEffect(base, effectConfig).asImageBitmap()
        }
    }

    // Fullscreen preview renders the active effect at full native editor bitmap resolution
    val fullScreenEffectBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = isFullScreen,
        key2 = bitmap,
        key3 = effectConfig
    ) {
        if (!isFullScreen) {
            value = null
            return@produceState
        }
        if (effectConfig.effect == WallpaperEffect.None) {
            value = sharpImageBitmap
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            applyWallpaperEffect(bitmap, effectConfig).asImageBitmap()
        }
    }

    val applyEditsAndFinish: () -> Unit = {
        isProcessing = true
        scope.launch {
            val edited = withContext(Dispatchers.Default) {
                processBitmap(
                    bitmap,
                    cropBounds.left,
                    cropBounds.top,
                    cropBounds.right,
                    cropBounds.bottom,
                    brightness,
                    contrast,
                    saturation,
                    effectConfig
                )
            }
            isProcessing = false
            onDone(edited)
        }
    }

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

    val onSliderChange: (Int) -> Unit = { newValue ->
        val floatVal = getValueFromDisplay(activeTab, newValue)
        when (activeTab) {
            "Brightness" -> brightness = floatVal
            "Contrast" -> contrast = floatVal
            "Saturation" -> saturation = floatVal
        }
    }

    val onResetActiveTab: () -> Unit = {
        when (activeTab) {
            "Brightness" -> brightness = 0f
            "Contrast" -> contrast = 1f
            "Saturation" -> saturation = 1f
        }
    }

    val onResetAll: () -> Unit = {
        brightness = 0f
        contrast = 1f
        saturation = 1f
        effectConfig = WallpaperEffectConfig()
        cropBounds.reset()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.bg)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = {}
            )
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
        } else if (isFullScreen) {
            // Edge-to-edge fullscreen preview — tap anywhere to exit, hold to peek original
            val colorFilter = remember(brightness, contrast, saturation, isComparingOriginal) {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        buildColorMatrixValues(
                            if (isComparingOriginal) 0f else brightness,
                            if (isComparingOriginal) 1f else contrast,
                            if (isComparingOriginal) 1f else saturation
                        )
                    )
                )
            }
            val previewBackdrop = rememberGlassBackdrop(tokens.frostedGlass)
            val fullPreviewBitmap = if (isComparingOriginal) {
                sharpImageBitmap
            } else {
                fullScreenEffectBitmap ?: previewImageBitmap ?: sharpImageBitmap
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(hasChanges) {
                        detectTapGestures(
                            onTap = { isFullScreen = false },
                            onLongPress = if (hasChanges) { { isComparingOriginal = true } } else null
                        )
                    }
                    .pointerInput(isComparingOriginal) {
                        if (!isComparingOriginal) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.all { !it.pressed }) {
                                    isComparingOriginal = false
                                    break
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (fullPreviewBitmap != null) {
                    Image(
                        bitmap = fullPreviewBitmap,
                        contentDescription = "Fullscreen preview",
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize().captureGlass(previewBackdrop)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(WallRadius.pill),
                    color = if (previewBackdrop == null) Color.Black.copy(alpha = 0.56f) else Color.Transparent,
                    border = if (previewBackdrop == null) BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)) else null,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 22.dp)
                        .artworkGlass(previewBackdrop, RoundedCornerShape(WallRadius.pill))
                ) {
                    Text(
                        text = if (isComparingOriginal) "Original" else "Tap to exit fullscreen",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (previewBackdrop == null) Color.White else tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        } else if (layout.isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    EditorTopBar(
                        onCancel = onCancel,
                        hasChanges = hasChanges,
                        onResetAll = onResetAll,
                        horizontalPadding = layout.horizontalPadding
                    )
                    EditorPreviewCanvas(
                        sourceWidth = bitmap.width,
                        sourceHeight = bitmap.height,
                        previewBitmap = if (isComparingOriginal) sharpImageBitmap else previewImageBitmap,
                        brightness = if (isComparingOriginal) 0f else brightness,
                        contrast = if (isComparingOriginal) 1f else contrast,
                        saturation = if (isComparingOriginal) 1f else saturation,
                        cropBounds = cropBounds,
                        showCropOverlay = editorMode == "Crop",
                        isComparingOriginal = isComparingOriginal,
                        canCompare = hasChanges && editorMode != "Crop",
                        onTapFullScreen = { isFullScreen = true },
                        onCompareChange = { isComparingOriginal = it },
                        accentColor = accentColor,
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

                Surface(
                    color = tokens.card,
                    modifier = Modifier
                        .width(360.dp)
                        .fillMaxHeight()
                ) {
                    EditorControlsPanel(
                        editorMode = editorMode,
                        activeTab = activeTab,
                        activeDisplayValue = activeDisplayValue,
                        effectConfig = effectConfig,
                        accentColor = accentColor,
                        showHeaderAndResetAll = true,
                        onSelectMode = { editorMode = it },
                        onSelectTab = { activeTab = it },
                        onSliderChange = onSliderChange,
                        onEffectChange = { effectConfig = it },
                        onResetActiveTab = onResetActiveTab,
                        onResetAll = onResetAll,
                        onDone = applyEditsAndFinish,
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(24.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                EditorTopBar(
                    onCancel = onCancel,
                    hasChanges = hasChanges,
                    onResetAll = onResetAll,
                    horizontalPadding = layout.horizontalPadding
                )

                EditorPreviewCanvas(
                    sourceWidth = bitmap.width,
                    sourceHeight = bitmap.height,
                    previewBitmap = if (isComparingOriginal) sharpImageBitmap else previewImageBitmap,
                    brightness = if (isComparingOriginal) 0f else brightness,
                    contrast = if (isComparingOriginal) 1f else contrast,
                    saturation = if (isComparingOriginal) 1f else saturation,
                    cropBounds = cropBounds,
                    showCropOverlay = editorMode == "Crop",
                    isComparingOriginal = isComparingOriginal,
                    canCompare = hasChanges && editorMode != "Crop",
                    onTapFullScreen = { isFullScreen = true },
                    onCompareChange = { isComparingOriginal = it },
                    accentColor = accentColor,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.card,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    border = BorderStroke(1.dp, tokens.border)
                ) {
                    EditorControlsPanel(
                        editorMode = editorMode,
                        activeTab = activeTab,
                        activeDisplayValue = activeDisplayValue,
                        effectConfig = effectConfig,
                        accentColor = accentColor,
                        showHeaderAndResetAll = false,
                        onSelectMode = { editorMode = it },
                        onSelectTab = { activeTab = it },
                        onSliderChange = onSliderChange,
                        onEffectChange = { effectConfig = it },
                        onResetActiveTab = onResetActiveTab,
                        onResetAll = onResetAll,
                        onDone = applyEditsAndFinish,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorControlsPanel(
    editorMode: String,
    activeTab: String,
    activeDisplayValue: Int,
    effectConfig: WallpaperEffectConfig,
    accentColor: Color,
    showHeaderAndResetAll: Boolean,
    onSelectMode: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onSliderChange: (Int) -> Unit,
    onEffectChange: (WallpaperEffectConfig) -> Unit,
    onResetActiveTab: () -> Unit,
    onResetAll: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    Column(
        modifier = modifier,
        verticalArrangement = if (showHeaderAndResetAll) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (showHeaderAndResetAll) 18.dp else 12.dp)) {
            if (showHeaderAndResetAll) {
                Text(
                    text = "Studio",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
            }

            // Primary mode switcher: Adjust | Effects
            AdjustmentTabSelector(
                tabs = EditorModeTabs,
                activeTab = editorMode,
                onSelectTab = onSelectMode
            )

            if (editorMode == "Crop") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Drag the corner handles to crop",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    WallSecondaryPillButton(
                        text = "Reset crop",
                        onClick = onResetAll,
                        modifier = Modifier
                    )
                }
            } else if (editorMode == "Adjust") {
                AdjustmentTabSelector(
                    tabs = EditorAdjustmentTabs,
                    activeTab = activeTab,
                    onSelectTab = onSelectTab
                )

                WheelSlider(
                    label = activeTab,
                    value = activeDisplayValue,
                    onValueChange = onSliderChange,
                    onReset = onResetActiveTab,
                    accentColor = accentColor,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(WallpaperEffect.entries, key = { it.name }) { effect ->
                        val isSelected = effectConfig.effect == effect
                        Surface(
                            onClick = feedbackClick {
                                onEffectChange(
                                    WallpaperEffectConfig(
                                        effect = effect,
                                        intensity = effect.defaultIntensity,
                                        scale = effect.defaultScale
                                    )
                                )
                            },
                            shape = RoundedCornerShape(WallRadius.pill),
                            color = if (isSelected) tokens.accent else tokens.control,
                            border = BorderStroke(1.dp, if (isSelected) tokens.accent else tokens.border)
                        ) {
                            Text(
                                text = effect.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) tokens.onAccent else tokens.textSecondary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                val effect = effectConfig.effect
                if (effect != WallpaperEffect.None) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        EffectValueSlider(
                            label = "Intensity",
                            value = effectConfig.intensity,
                            percentRange = 5..100,
                            onValueChange = { onEffectChange(effectConfig.copy(intensity = it)) },
                            onReset = { onEffectChange(effectConfig.copy(intensity = effect.defaultIntensity)) },
                            accentColor = accentColor
                        )

                        if (effect.supportsScale) {
                            val scaleLabel = when (effect) {
                                WallpaperEffect.Waves -> "Wave density"
                                WallpaperEffect.Pixelate -> "Tile density"
                                WallpaperEffect.Hexagons -> "Hex density"
                                WallpaperEffect.Grid -> "Grid density"
                                WallpaperEffect.DotGrid -> "Dot density"
                                else -> "Scale"
                            }
                            EffectValueSlider(
                                label = scaleLabel,
                                value = effectConfig.scale,
                                percentRange = 0..100,
                                onValueChange = { onEffectChange(effectConfig.copy(scale = it)) },
                                onReset = { onEffectChange(effectConfig.copy(scale = effect.defaultScale)) },
                                accentColor = accentColor
                            )
                        }
                    }
                }
            }

            if (showHeaderAndResetAll) {
                WallSecondaryPillButton(
                    text = "Reset crop, effects & adjust",
                    icon = Icons.Outlined.Refresh,
                    onClick = onResetAll,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        WallPrimaryPillButton(
            text = "Save & apply",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EditorTopBar(
    onCancel: () -> Unit,
    hasChanges: Boolean,
    onResetAll: () -> Unit,
    horizontalPadding: Dp
) {
    val tokens = WallTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Studio",
            color = tokens.textPrimary,
            style = MaterialTheme.typography.titleLarge
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasChanges) {
                WallCircleIconButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "Reset all",
                    onClick = onResetAll
                )
            }
            WallCircleIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = "Cancel editing",
                onClick = onCancel
            )
        }
    }
}

@Composable
private fun EditorPreviewCanvas(
    sourceWidth: Int,
    sourceHeight: Int,
    previewBitmap: ImageBitmap?,
    brightness: Float,
    contrast: Float,
    saturation: Float,
    cropBounds: CropBoundsState,
    showCropOverlay: Boolean,
    isComparingOriginal: Boolean,
    canCompare: Boolean,
    onTapFullScreen: () -> Unit,
    onCompareChange: (Boolean) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val colorFilter = remember(brightness, contrast, saturation) {
        ColorFilter.colorMatrix(ColorMatrix(buildColorMatrixValues(brightness, contrast, saturation)))
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val bitmapRatio = sourceWidth.toFloat() / sourceHeight.toFloat().coerceAtLeast(1f)
        val pad = if (showCropOverlay) 24.dp else 4.dp
        val maxAvailableWidth = (maxWidth - pad).coerceAtLeast(64.dp)
        val maxAvailableHeight = (maxHeight - pad).coerceAtLeast(64.dp)

        val containerRatio = maxAvailableWidth.value / maxAvailableHeight.value
        val (imageWidth, imageHeight) = if (bitmapRatio > containerRatio) {
            Pair(maxAvailableWidth, maxAvailableWidth / bitmapRatio)
        } else {
            Pair(maxAvailableHeight * bitmapRatio, maxAvailableHeight)
        }

        Box(
            modifier = Modifier
                .size(imageWidth + pad, imageHeight + pad)
                .then(
                    if (!showCropOverlay) {
                        Modifier
                            .pointerInput(canCompare) {
                                detectTapGestures(
                                    onTap = { onTapFullScreen() },
                                    onLongPress = if (canCompare) { { onCompareChange(true) } } else null
                                )
                            }
                            .pointerInput(isComparingOriginal) {
                                if (!isComparingOriginal) return@pointerInput
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.changes.all { !it.pressed }) {
                                            onCompareChange(false)
                                            break
                                        }
                                    }
                                }
                            }
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .size(imageWidth, imageHeight)
                        .clip(RoundedCornerShape(WallRadius.card)),
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter
                )
            } else {
                CircularProgressIndicator(color = accentColor)
            }

            if (showCropOverlay) {
                CropOverlay(
                    cropBounds = cropBounds,
                    modifier = Modifier
                        .size(imageWidth, imageHeight)
                        .align(Alignment.Center)
                )
            } else if (isComparingOriginal) {
                Surface(
                    shape = RoundedCornerShape(WallRadius.pill),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = "Original",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(WallRadius.pill),
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = if (canCompare) "Tap fullscreen · Hold to compare" else "Tap for fullscreen",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textPrimary.copy(alpha = 0.88f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdjustmentTabSelector(
    tabs: List<String>,
    activeTab: String,
    onSelectTab: (String) -> Unit
) {
    val tokens = WallTheme.tokens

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
                            interactionSource = null,
                            indication = null,
                            onClick = feedbackClick { onSelectTab(tab) }
                        )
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
private fun EffectValueSlider(
    label: String,
    value: Float,
    percentRange: IntRange,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    accentColor: Color
) {
    val tokens = WallTheme.tokens
    val feedback = LocalWallFeedback.current
    val percent = (value * 100).roundToInt()
    var editing by remember(label) { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
        TextButton(
            onClick = {
                feedback?.tap()
                editing = true
            },
            modifier = Modifier
                .then(
                    if (tokens.frostedGlass) Modifier
                        .background(tokens.control, CircleShape)
                        .glassControlSheen(CircleShape)
                    else Modifier
                )
                .semantics {
                    onClick(label = "Edit $label") {
                        editing = true
                        true
                    }
                }
        ) {
            Text("$percent%", style = MaterialTheme.typography.labelSmall.tabular, color = tokens.textPrimary)
        }
    }
    Slider(
        value = value,
        onValueChange = { next ->
            if ((next * 20).roundToInt() != (value * 20).roundToInt()) feedback?.adjustmentTick()
            onValueChange(next)
        },
        valueRange = percentRange.first / 100f..percentRange.last / 100f,
        modifier = if (tokens.frostedGlass) {
            Modifier
                .fillMaxWidth()
                .background(tokens.control, CircleShape)
                .glassControlSheen(CircleShape)
                .padding(horizontal = 10.dp)
        } else Modifier,
        colors = SliderDefaults.colors(
            thumbColor = accentColor,
            activeTrackColor = accentColor,
            inactiveTrackColor = tokens.border
        )
    )
    if (editing) {
        EditorValueDialog(
            label = label,
            value = percent,
            range = percentRange,
            suffix = "%",
            onDismiss = { editing = false },
            onApply = { onValueChange(it / 100f) },
            onReset = onReset
        )
    }
}

@Composable
private fun EditorValueDialog(
    label: String,
    value: Int,
    range: IntRange,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit,
    onReset: () -> Unit,
    suffix: String = ""
) {
    var input by remember { mutableStateOf(value.toString()) }
    val parsed = input.trim().toIntOrNull()?.takeIf { it in range }
    val apply = {
        parsed?.let {
            onApply(it)
            onDismiss()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(label) },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Value") },
                    suffix = if (suffix.isEmpty()) null else ({ Text(suffix) }),
                    supportingText = { Text("${range.first} to ${range.last}$suffix") },
                    isError = parsed == null && input.isNotEmpty() && input != "-",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (range.first < 0) KeyboardType.Ascii else KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { apply() })
                )
                TextButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    }
                ) { Text("Reset") }
            }
        },
        confirmButton = {
            TextButton(onClick = feedbackClick { apply() }, enabled = parsed != null) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun WheelSlider(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    onReset: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val feedback = LocalWallFeedback.current
    var editing by remember(label) { mutableStateOf(false) }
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
    val currentFeedback by rememberUpdatedState(feedback)

    val shape = RoundedCornerShape(WallRadius.pill)
    Surface(
        shape = shape,
        color = tokens.control,
        border = wallSurfaceBorder(tokens.border, tokens.control),
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .glassControlSheen(shape)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    feedback?.tap()
                    editing = true
                },
                shape = CircleShape,
                color = tokens.card,
                border = wallSurfaceBorder(tokens.border, tokens.card),
                modifier = Modifier
                    .size(44.dp)
                    .semantics {
                        onClick(label = "Edit $label") {
                            editing = true
                            true
                        }
                    }
            ) {
                Box(Modifier.fillMaxSize().glassControlSheen(CircleShape), contentAlignment = Alignment.Center) {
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
                                if ((floatValue / 5).roundToInt() != (newFloatValue / 5).roundToInt()) {
                                    currentFeedback?.adjustmentTick()
                                }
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
                onClick = feedbackClick(onReset),
                modifier = Modifier
                    .size(44.dp)
                    .background(tokens.card, CircleShape)
                    .glassControlSheen(CircleShape)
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
    if (editing) {
        EditorValueDialog(
            label = label,
            value = value,
            range = -100..100,
            onDismiss = { editing = false },
            onApply = onValueChange,
            onReset = onReset
        )
    }
}

@Composable
private fun CropOverlay(
    cropBounds: CropBoundsState,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val touchSize = 44.dp
    val halfTouchPx = remember(density) { with(density) { (touchSize / 2).toPx() } }
    val outlineStroke = remember(density) { Stroke(width = with(density) { 1.dp.toPx() }) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val l = cropBounds.left * size.width
            val t = cropBounds.top * size.height
            val r = cropBounds.right * size.width
            val b = cropBounds.bottom * size.height

            drawRect(Color.Black.copy(alpha = 0.56f), size = Size(size.width, t))
            drawRect(Color.Black.copy(alpha = 0.56f), topLeft = Offset(0f, b), size = Size(size.width, size.height - b))
            drawRect(Color.Black.copy(alpha = 0.56f), topLeft = Offset(0f, t), size = Size(l, b - t))
            drawRect(Color.Black.copy(alpha = 0.56f), topLeft = Offset(r, t), size = Size(size.width - r, b - t))

            drawRect(
                color = Color.White.copy(alpha = 0.78f),
                topLeft = Offset(l, t),
                size = Size(r - l, b - t),
                style = outlineStroke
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

        // Corner handles update solely in layout phase via IntOffset lambda (zero recomposition during drag)
        Box(
            modifier = Modifier
                .size(touchSize)
                .offset {
                    IntOffset(
                        (cropBounds.left * wPx - halfTouchPx).roundToInt(),
                        (cropBounds.top * hPx - halfTouchPx).roundToInt()
                    )
                }
                .pointerInput(wPx, hPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        cropBounds.left = ((cropBounds.left * wPx + dragAmount.x) / wPx).coerceIn(0f, cropBounds.right - 0.15f)
                        cropBounds.top = ((cropBounds.top * hPx + dragAmount.y) / hPx).coerceIn(0f, cropBounds.bottom - 0.15f)
                    }
                }
        )

        Box(
            modifier = Modifier
                .size(touchSize)
                .offset {
                    IntOffset(
                        (cropBounds.right * wPx - halfTouchPx).roundToInt(),
                        (cropBounds.top * hPx - halfTouchPx).roundToInt()
                    )
                }
                .pointerInput(wPx, hPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        cropBounds.right = ((cropBounds.right * wPx + dragAmount.x) / wPx).coerceIn(cropBounds.left + 0.15f, 1f)
                        cropBounds.top = ((cropBounds.top * hPx + dragAmount.y) / hPx).coerceIn(0f, cropBounds.bottom - 0.15f)
                    }
                }
        )

        Box(
            modifier = Modifier
                .size(touchSize)
                .offset {
                    IntOffset(
                        (cropBounds.left * wPx - halfTouchPx).roundToInt(),
                        (cropBounds.bottom * hPx - halfTouchPx).roundToInt()
                    )
                }
                .pointerInput(wPx, hPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        cropBounds.left = ((cropBounds.left * wPx + dragAmount.x) / wPx).coerceIn(0f, cropBounds.right - 0.15f)
                        cropBounds.bottom = ((cropBounds.bottom * hPx + dragAmount.y) / hPx).coerceIn(cropBounds.top + 0.15f, 1f)
                    }
                }
        )

        Box(
            modifier = Modifier
                .size(touchSize)
                .offset {
                    IntOffset(
                        (cropBounds.right * wPx - halfTouchPx).roundToInt(),
                        (cropBounds.bottom * hPx - halfTouchPx).roundToInt()
                    )
                }
                .pointerInput(wPx, hPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        cropBounds.right = ((cropBounds.right * wPx + dragAmount.x) / wPx).coerceIn(cropBounds.left + 0.15f, 1f)
                        cropBounds.bottom = ((cropBounds.bottom * hPx + dragAmount.y) / hPx).coerceIn(cropBounds.top + 0.15f, 1f)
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

private fun buildColorMatrixValues(brightness: Float, contrast: Float, saturation: Float): FloatArray {
    val s = saturation
    val c = contrast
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

    val o = brightness * 255f + 128f * (1f - c)

    return floatArrayOf(
        c * sr, c * sg, c * sb, 0f, o,
        c * srG, c * sgG, c * sbG, 0f, o,
        c * srB, c * sgB, c * sbB, 0f, o,
        0f, 0f, 0f, 1f, 0f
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
    saturation: Float,
    effectConfig: WallpaperEffectConfig
): Bitmap {
    val width = original.width
    val height = original.height

    val x = (cropLeft * width).toInt().coerceIn(0, width - 1)
    val y = (cropTop * height).toInt().coerceIn(0, height - 1)
    val w = ((cropRight - cropLeft) * width).toInt().coerceIn(1, width - x)
    val h = ((cropBottom - cropTop) * height).toInt().coerceIn(1, height - y)

    val cropped = Bitmap.createBitmap(original, x, y, w, h)
    val withEffect = if (effectConfig.effect != WallpaperEffect.None && effectConfig.intensity > 0.01f) {
        applyWallpaperEffect(cropped, effectConfig).also {
            if (it !== cropped && cropped !== original) cropped.recycle()
        }
    } else {
        cropped
    }

    if (brightness == 0f && contrast == 1f && saturation == 1f) {
        return withEffect
    }

    val adjusted = Bitmap.createBitmap(withEffect.width, withEffect.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(adjusted)
    val paint = android.graphics.Paint().apply {
        colorFilter = android.graphics.ColorMatrixColorFilter(
            android.graphics.ColorMatrix(buildColorMatrixValues(brightness, contrast, saturation))
        )
    }
    canvas.drawBitmap(withEffect, 0f, 0f, paint)

    if (withEffect !== original && withEffect !== adjusted) {
        withEffect.recycle()
    }

    return adjusted
}
