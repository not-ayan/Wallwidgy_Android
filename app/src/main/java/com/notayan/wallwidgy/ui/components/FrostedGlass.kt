package com.notayan.wallwidgy.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.layerBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.drawBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.effects.blur
import com.notayan.wallwidgy.ui.components.backdrop.effects.colorControls
import com.notayan.wallwidgy.ui.components.backdrop.effects.lens
import com.notayan.wallwidgy.ui.components.backdrop.highlight.Highlight
import com.notayan.wallwidgy.ui.components.backdrop.shadow.Shadow
import com.notayan.wallwidgy.ui.theme.WallTheme

@Composable
internal fun rememberGlassBackdrop(enabled: Boolean): LayerBackdrop? =
    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) rememberLayerBackdrop() else null

internal fun Modifier.captureGlass(backdrop: LayerBackdrop?, background: Color = Color.Transparent): Modifier =
    if (backdrop == null) this else layerBackdrop(backdrop).background(background)

@Composable
internal fun Modifier.artworkGlass(
    backdrop: LayerBackdrop?,
    shape: Shape,
    broadSurface: Boolean = false,
    opacity: Float = if (broadSurface) 0.90f else 0.79f,
    castShadow: Boolean = !broadSurface
): Modifier = frostedBackdrop(
    backdrop = backdrop,
    shape = shape,
    tint = WallTheme.tokens.card.copy(alpha = opacity),
    broadSurface = broadSurface,
    castShadow = castShadow
)

@Composable
internal fun Modifier.frostedBackdrop(
    backdrop: LayerBackdrop?,
    shape: Shape,
    tint: Color,
    broadSurface: Boolean = false,
    castShadow: Boolean = !broadSurface
): Modifier {
    if (backdrop == null) return this

    val resolutionScale = if (broadSurface) 0.33f else 0.5f
    val density = LocalDensity.current
    val blurRadius = with(density) { (if (broadSurface) 20.dp else 12.dp).toPx() } * resolutionScale
    val lensHeight = with(density) { 12.dp.toPx() } * resolutionScale
    val lensAmount = with(density) { 16.dp.toPx() } * resolutionScale
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 0.70f)
            blur(blurRadius)
            if (!broadSurface && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(lensHeight, lensAmount, depthEffect = true, chromaticAberration = false)
            }
        },
        highlight = { Highlight(alpha = 0.72f) },
        shadow = if (castShadow) ({ Shadow.Default }) else null,
        onDrawSurface = { drawRect(tint) },
        backdropScale = resolutionScale
    )
}


// Controls on opaque surfaces use a soft highlight without sampling their own content.
@Composable
internal fun Modifier.glassControlSheen(shape: Shape): Modifier {
    val tokens = WallTheme.tokens
    if (!tokens.frostedGlass) return this
    return clip(shape).drawWithCache {
        val sheen = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (tokens.isDark) 0.10f else 0.31f), Color.Transparent)
        )
        onDrawBehind { drawRect(sheen) }
    }
}
