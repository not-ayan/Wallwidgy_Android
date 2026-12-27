package com.notayan.wallwidgy.ui.components

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

internal class GlassBackdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf<Offset?>(null)
        private set

    // Only route content is recorded. The floating controls are drawn separately.
    fun Modifier.recordBackdrop(): Modifier = this
        .onGloballyPositioned { origin = it.positionInWindow() }
        .drawWithContent {
            var hardwareAccelerated = false
            drawIntoCanvas { hardwareAccelerated = it.nativeCanvas.isHardwareAccelerated }
            if (hardwareAccelerated) {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            } else {
                drawContent()
            }
        }
}

@Composable
internal fun rememberGlassBackdrop(enabled: Boolean): GlassBackdrop? {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}

@Composable
internal fun Modifier.frostedBackdrop(backdrop: GlassBackdrop?, shape: Shape): Modifier {
    if (backdrop == null) return this

    var origin by remember { mutableStateOf<Offset?>(null) }
    val blurred = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { 18.dp.toPx() }
    val effect = remember(radius) { BlurEffect(radius, radius, TileMode.Clamp) }
    // Include neighboring pixels around the pill so the blur doesn't stop at its edge.
    val padding = ceil(radius * 2).toInt()

    return this
        .onGloballyPositioned { origin = it.positionInWindow() }
        .clip(shape)
        .drawWithContent {
            val sourceOrigin = backdrop.origin
            val targetOrigin = origin
            if (sourceOrigin != null && targetOrigin != null && backdrop.layer.size != IntSize.Zero) {
                val offset = sourceOrigin - targetOrigin
                blurred.renderEffect = effect
                blurred.record(
                    size = IntSize(
                        ceil(size.width).toInt() + 2 * padding,
                        ceil(size.height).toInt() + 2 * padding
                    )
                ) {
                    translate(offset.x + padding, offset.y + padding) {
                        drawLayer(backdrop.layer)
                    }
                }
                translate(-padding.toFloat(), -padding.toFloat()) { drawLayer(blurred) }
            }
            drawContent()
        }
}
