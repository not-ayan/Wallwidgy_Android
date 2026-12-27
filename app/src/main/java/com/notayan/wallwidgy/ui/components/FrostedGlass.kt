package com.notayan.wallwidgy.ui.components

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.drawBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.effects.blur
import com.notayan.wallwidgy.ui.components.backdrop.effects.colorControls
import com.notayan.wallwidgy.ui.components.backdrop.effects.lens
import com.notayan.wallwidgy.ui.components.backdrop.highlight.Highlight

@Composable
internal fun rememberGlassBackdrop(enabled: Boolean): LayerBackdrop? =
    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) rememberLayerBackdrop() else null

@Composable
internal fun Modifier.frostedBackdrop(
    backdrop: LayerBackdrop?,
    shape: Shape,
    tint: Color
): Modifier {
    if (backdrop == null) return this

    val resolutionScale = 0.5f
    val density = LocalDensity.current
    val blurRadius = with(density) { 12.dp.toPx() } * resolutionScale
    val lensHeight = with(density) { 12.dp.toPx() } * resolutionScale
    val lensAmount = with(density) { 16.dp.toPx() } * resolutionScale
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 0.70f)
            blur(blurRadius)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(lensHeight, lensAmount, depthEffect = true, chromaticAberration = false)
            }
        },
        highlight = { Highlight(alpha = 0.72f) },
        onDrawSurface = { drawRect(tint) },
        backdropScale = resolutionScale
    )
}
