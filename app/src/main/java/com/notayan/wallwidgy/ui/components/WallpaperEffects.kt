package com.notayan.wallwidgy.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

enum class WallpaperEffect(
    val label: String,
    val defaultIntensity: Float,
    val defaultScale: Float,
    val supportsScale: Boolean
) {
    None("Original", 0f, 0.5f, false),
    Atmosphere("Atmosphere", 0.70f, 0.5f, false),
    Fluted("Fluted Glass", 0.72f, 0.45f, true),
    GlassH("Ribbed H", 0.65f, 0.45f, true),
    Progressive("Grad Blur", 0.72f, 0.5f, false),
    Blur("Soft Blur", 0.55f, 0.5f, false),
    Liquid("Liquid Glass", 0.52f, 0.38f, true),
    Dots("Dot Matrix", 0.52f, 0.52f, true),
    Grain("Film Grain", 0.50f, 0.5f, false),
    Scanlines("CRT Lines", 0.42f, 0.55f, true)
}

data class WallpaperEffectConfig(
    val effect: WallpaperEffect = WallpaperEffect.None,
    val intensity: Float = 0.72f,
    val scale: Float = 0.45f
)

fun applyWallpaperEffect(
    source: Bitmap,
    config: WallpaperEffectConfig
): Bitmap {
    if (config.effect == WallpaperEffect.None || config.intensity <= 0.01f) {
        return source
    }
    val safeConfig = config.copy(
        intensity = config.intensity.coerceIn(0f, 1f),
        scale = config.scale.coerceIn(0f, 1f)
    )
    return when (safeConfig.effect) {
        WallpaperEffect.None -> source
        WallpaperEffect.Atmosphere -> applyAtmosphereEffect(source, safeConfig.intensity)
        WallpaperEffect.Fluted -> applyFlutedGlass(source, safeConfig.intensity, safeConfig.scale, horizontal = false)
        WallpaperEffect.GlassH -> applyFlutedGlass(source, safeConfig.intensity, safeConfig.scale, horizontal = true)
        WallpaperEffect.Progressive -> applyProgressiveBlur(source, safeConfig.intensity)
        WallpaperEffect.Blur -> applySoftBlur(source, safeConfig.intensity)
        WallpaperEffect.Liquid -> applyLiquidGlass(source, safeConfig.intensity, safeConfig.scale)
        WallpaperEffect.Dots -> applyDotMatrixEffect(source, safeConfig.intensity, safeConfig.scale)
        WallpaperEffect.Grain -> applyGrainVignetteEffect(source, safeConfig.intensity)
        WallpaperEffect.Scanlines -> applyScanlinesEffect(source, safeConfig.intensity, safeConfig.scale)
    }
}

/**
 * Optical cylindrical-lens fluted / reeded glass with:
 * - soft optical pre-diffusion (like real frosted architectural glass)
 * - bilinear sub-pixel sampling (zero jagged aliasing)
 * - asymmetric cylindrical rim lighting + crisp thin dark groove between ribs
 * - subtle chromatic RGB edge dispersion
 */
private fun applyFlutedGlass(
    source: Bitmap,
    intensity: Float,
    scale: Float,
    horizontal: Boolean
): Bitmap {
    val w = source.width
    val h = source.height
    // Pre-soften subtly so refraction reads as smooth thick glass rather than jagged slices
    val softened = applyFastBlur(source, radiusPx = (3 + intensity * 10f).toInt())
    val srcPixels = IntArray(w * h)
    val dstPixels = IntArray(w * h)
    softened.getPixels(srcPixels, 0, w, 0, 0, w, h)
    if (softened !== source) softened.recycle()

    val ribCount = if (horizontal) {
        (16f + scale * 40f).coerceIn(12f, 60f)
    } else {
        (14f + scale * 36f).coerceIn(10f, 54f)
    }
    val axisLen = if (horizontal) h.toFloat() else w.toFloat()
    val ribSizePx = (axisLen / ribCount).coerceAtLeast(6f)
    val bendStrength = ribSizePx * (0.48f + intensity * 0.95f)
    val chromaShiftPx = 0.6f + intensity * 1.8f

    val axisCount = if (horizontal) h else w
    val sampleOffset = FloatArray(axisCount)
    val shadeMul = FloatArray(axisCount)
    val sheenAdd = FloatArray(axisCount)
    val chromaOffset = FloatArray(axisCount)

    for (i in 0 until axisCount) {
        val pos = i / ribSizePx
        val frac = pos - floor(pos) // 0..1 inside rib
        val t = frac * 2f - 1f // -1..1 centered in rib
        val absT = abs(t)

        // Smooth cylindrical normal curve (stronger bend right near the curved rib edge)
        val lens = sin(t * (PI.toFloat() * 0.48f)) * (0.65f + 0.35f * t * t)
        sampleOffset[i] = -lens * bendStrength

        // Fine, clean architectural groove strictly at the seam between glass ribs
        val seam = smoothstep(0.84f, 1.0f, absT)
        // Subtle asymmetric shadow on right side of cylinder for real 3D thickness
        val cylinderShade = 0.92f + 0.08f * cos(t * 1.35f) - (t.coerceAtLeast(0f) * 0.14f * intensity)
        shadeMul[i] = (cylinderShade * (1f - seam * (0.42f + intensity * 0.34f))).coerceIn(0.18f, 1.05f)

        // Crisp translucent specular highlight along left curvature of each glass rib
        val rimDist = t + 0.56f
        sheenAdd[i] = (exp(-rimDist * rimDist * 28f) * (0.09f + intensity * 0.16f) * 255f) +
            (exp(-(t + 0.12f) * (t + 0.12f) * 7f) * (0.02f + intensity * 0.04f) * 255f)

        chromaOffset[i] = lens * chromaShiftPx
    }

    for (y in 0 until h) {
        val rowOffset = y * w
        for (x in 0 until w) {
            val idx = if (horizontal) y else x
            val off = sampleOffset[idx]
            val cOff = chromaOffset[idx]
            val shade = shadeMul[idx]
            val sheen = sheenAdd[idx]

            val r: Float
            val g: Float
            val b: Float
            if (horizontal) {
                val fy = y + off
                val fx = x.toFloat()
                r = sampleBilinearChannel(srcPixels, w, h, fx, fy + cOff, 16)
                g = sampleBilinearChannel(srcPixels, w, h, fx, fy, 8)
                b = sampleBilinearChannel(srcPixels, w, h, fx, fy - cOff, 0)
            } else {
                val fx = x + off
                val fy = y.toFloat()
                r = sampleBilinearChannel(srcPixels, w, h, fx + cOff, fy, 16)
                g = sampleBilinearChannel(srcPixels, w, h, fx, fy, 8)
                b = sampleBilinearChannel(srcPixels, w, h, fx - cOff, fy, 0)
            }

            val ri = (r * shade + sheen).toInt().coerceIn(0, 255)
            val gi = (g * shade + sheen).toInt().coerceIn(0, 255)
            val bi = (b * shade + sheen).toInt().coerceIn(0, 255)
            dstPixels[rowOffset + x] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
        }
    }

    return Bitmap.createBitmap(dstPixels, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * Silky frosted liquid glass using gentle layered waves over a softened base + bilinear sampling.
 */
private fun applyLiquidGlass(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val w = source.width
    val h = source.height
    val softened = applyFastBlur(source, radiusPx = (5 + intensity * 14f).toInt())
    val srcPixels = IntArray(w * h)
    val dstPixels = IntArray(w * h)
    softened.getPixels(srcPixels, 0, w, 0, 0, w, h)
    if (softened !== source) softened.recycle()

    val twoPi = (2.0 * PI).toFloat()
    val f1 = (1.6f + scale * 3.8f) * twoPi
    val f2 = (3.2f + scale * 6.4f) * twoPi
    val ampX = w * (0.008f + intensity * 0.028f)
    val ampY = h * (0.006f + intensity * 0.022f)

    val sinY1 = FloatArray(h) { y -> sin((y.toFloat() / h) * f1) }
    val sinY2 = FloatArray(h) { y -> sin((y.toFloat() / h) * f2 + 1.1f) }
    val cosX1 = FloatArray(w) { x -> cos((x.toFloat() / w) * f1 * 0.9f) }
    val cosX2 = FloatArray(w) { x -> cos((x.toFloat() / w) * f2 * 0.7f + 0.6f) }

    for (y in 0 until h) {
        val row = y * w
        val wy = sinY1[y] * 0.7f + sinY2[y] * 0.3f
        for (x in 0 until w) {
            val wx = cosX1[x] * 0.7f + cosX2[x] * 0.3f
            val sx = x + wy * ampX
            val sy = y + wx * ampY
            val sheen = ((wy * wx + 0.45f).coerceIn(0f, 1f) * intensity * 18f)
            val r = (sampleBilinearChannel(srcPixels, w, h, sx, sy, 16) + sheen).toInt().coerceIn(0, 255)
            val g = (sampleBilinearChannel(srcPixels, w, h, sx, sy, 8) + sheen).toInt().coerceIn(0, 255)
            val b = (sampleBilinearChannel(srcPixels, w, h, sx, sy, 0) + sheen).toInt().coerceIn(0, 255)
            dstPixels[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    return Bitmap.createBitmap(dstPixels, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * Nothing OS Atmosphere style: deep creamy blur, gentle saturation lift,
 * soft dark edge vignette, and fine analog grain.
 */
private fun applyAtmosphereEffect(
    source: Bitmap,
    intensity: Float
): Bitmap {
    val blurred = applyFastBlur(source, radiusPx = (14 + intensity * 46f).toInt())
    val w = blurred.width
    val h = blurred.height
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val sat = 1f + intensity * 0.22f
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(sat) })
    }
    canvas.drawBitmap(blurred, 0f, 0f, paint)
    if (blurred !== source) blurred.recycle()

    applyVignetteAndGrainInPlace(
        bitmap = out,
        vignetteStrength = 0.22f + intensity * 0.30f,
        grainStrength = 0.03f + intensity * 0.06f,
        dimFactor = 1f - intensity * 0.14f
    )
    return out
}

/**
 * Soft creamy blur with a subtle saturation lift so colors stay rich.
 */
private fun applySoftBlur(
    source: Bitmap,
    intensity: Float
): Bitmap {
    val blurred = applyFastBlur(source, radiusPx = (8 + intensity * 42f).toInt())
    val out = Bitmap.createBitmap(blurred.width, blurred.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.08f) })
    }
    canvas.drawBitmap(blurred, 0f, 0f, paint)
    if (blurred !== source) blurred.recycle()
    return out
}

/**
 * Clear top/subject fading smoothly into deep frosted blur at the bottom for icons/widgets.
 */
private fun applyProgressiveBlur(
    source: Bitmap,
    intensity: Float
): Bitmap {
    val w = source.width
    val h = source.height
    val blurred = applyAtmosphereEffect(source, (0.45f + intensity * 0.45f).coerceIn(0f, 1f))
    val srcPixels = IntArray(w * h)
    val blurPixels = IntArray(w * h)
    source.getPixels(srcPixels, 0, w, 0, 0, w, h)
    blurred.getPixels(blurPixels, 0, w, 0, 0, w, h)
    if (blurred !== source) blurred.recycle()

    val startFrac = 0.25f
    val endFrac = 0.88f
    for (y in 0 until h) {
        val yf = y.toFloat() / h.coerceAtLeast(1)
        val t = smoothstep(startFrac, endFrac, yf) * (0.72f + intensity * 0.28f)
        val invT = 1f - t
        val row = y * w
        for (x in 0 until w) {
            val idx = row + x
            val s = srcPixels[idx]
            val b = blurPixels[idx]
            val r = (((s ushr 16) and 0xFF) * invT + ((b ushr 16) and 0xFF) * t).toInt().coerceIn(0, 255)
            val g = (((s ushr 8) and 0xFF) * invT + ((b ushr 8) and 0xFF) * t).toInt().coerceIn(0, 255)
            val bl = ((s and 0xFF) * invT + (b and 0xFF) * t).toInt().coerceIn(0, 255)
            srcPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
        }
    }
    return Bitmap.createBitmap(srcPixels, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * Refined Nothing-style micro dot-matrix glass over a rich blurred atmosphere.
 */
private fun applyDotMatrixEffect(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val blurred = applyAtmosphereEffect(source, (0.4f + intensity * 0.35f).coerceIn(0f, 1f))
    val w = blurred.width
    val h = blurred.height
    val pixels = IntArray(w * h)
    blurred.getPixels(pixels, 0, w, 0, 0, w, h)
    if (blurred !== source) blurred.recycle()

    val cell = (6f + (1f - scale) * 14f).toInt().coerceAtLeast(5)
    val half = cell * 0.5f
    val dotRadius = cell * 0.34f
    val gapDim = 1f - (0.12f + intensity * 0.26f)
    val dotLift = 1f + intensity * 0.08f

    for (y in 0 until h) {
        val dy = (y % cell) + 0.5f - half
        val dy2 = dy * dy
        val row = y * w
        for (x in 0 until w) {
            val dx = (x % cell) + 0.5f - half
            val dist = sqrt(dx * dx + dy2)
            val mask = 1f - smoothstep(dotRadius * 0.55f, dotRadius, dist)
            val mul = gapDim + (dotLift - gapDim) * mask
            val p = pixels[row + x]
            val r = (((p ushr 16) and 0xFF) * mul).toInt().coerceIn(0, 255)
            val g = (((p ushr 8) and 0xFF) * mul).toInt().coerceIn(0, 255)
            val b = ((p and 0xFF) * mul).toInt().coerceIn(0, 255)
            pixels[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

private fun applyGrainVignetteEffect(
    source: Bitmap,
    intensity: Float
): Bitmap {
    val out = source.copy(Bitmap.Config.ARGB_8888, true)
    applyVignetteAndGrainInPlace(
        bitmap = out,
        vignetteStrength = 0.20f + intensity * 0.32f,
        grainStrength = 0.04f + intensity * 0.09f,
        dimFactor = 1f
    )
    return out
}

/**
 * Smooth sine-wave CRT scanlines with subtle vignette (never harsh square-wave stripes).
 */
private fun applyScanlinesEffect(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val w = source.width
    val h = source.height
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)

    val period = (4f + (1f - scale) * 10f).coerceAtLeast(3.5f)
    val depth = 0.10f + intensity * 0.26f
    val cx = w * 0.5f
    val cy = h * 0.5f
    val maxDist2 = (cx * cx + cy * cy).coerceAtLeast(1f)
    val twoPi = (2.0 * PI).toFloat()

    for (y in 0 until h) {
        val wave = (sin(y / period * twoPi) * 0.5f + 0.5f)
        val lineMul = 1f - wave * depth
        val dy = y - cy
        val dy2 = dy * dy
        val row = y * w
        for (x in 0 until w) {
            val dx = x - cx
            val vig = 1f - ((dx * dx + dy2) / maxDist2) * (0.18f + intensity * 0.22f)
            val mul = (lineMul * vig).coerceIn(0f, 1f)
            val p = pixels[row + x]
            val r = (((p ushr 16) and 0xFF) * mul).toInt().coerceIn(0, 255)
            val g = (((p ushr 8) and 0xFF) * mul).toInt().coerceIn(0, 255)
            val b = ((p and 0xFF) * mul).toInt().coerceIn(0, 255)
            pixels[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

private fun applyVignetteAndGrainInPlace(
    bitmap: Bitmap,
    vignetteStrength: Float,
    grainStrength: Float,
    dimFactor: Float
) {
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

    val cx = w * 0.5f
    val cy = h * 0.5f
    val maxDist2 = (cx * cx + cy * cy).coerceAtLeast(1f)
    val grainAmp = (grainStrength * 255f)

    var seed = 1337
    for (y in 0 until h) {
        val dy = y - cy
        val dy2 = dy * dy
        val row = y * w
        for (x in 0 until w) {
            val dx = x - cx
            val d2 = (dx * dx + dy2) / maxDist2
            val vig = (1f - d2 * vignetteStrength).coerceIn(0.22f, 1f) * dimFactor

            seed = seed xor (seed shl 13)
            seed = seed xor (seed ushr 17)
            seed = seed xor (seed shl 5)
            val noise = (((seed and 0xFF) / 255f) - 0.5f) * grainAmp

            val p = pixels[row + x]
            val r = (((p ushr 16) and 0xFF) * vig + noise).toInt().coerceIn(0, 255)
            val g = (((p ushr 8) and 0xFF) * vig + noise).toInt().coerceIn(0, 255)
            val b = ((p and 0xFF) * vig + noise).toInt().coerceIn(0, 255)
            pixels[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
}

private fun sampleBilinearChannel(
    pixels: IntArray,
    w: Int,
    h: Int,
    fx: Float,
    fy: Float,
    shift: Int
): Float {
    val cx = fx.coerceIn(0f, (w - 1).toFloat())
    val cy = fy.coerceIn(0f, (h - 1).toFloat())
    val x0 = cx.toInt()
    val y0 = cy.toInt()
    val x1 = (x0 + 1).coerceAtMost(w - 1)
    val y1 = (y0 + 1).coerceAtMost(h - 1)
    val tx = cx - x0
    val ty = cy - y0

    val p00 = (pixels[y0 * w + x0] ushr shift) and 0xFF
    val p10 = (pixels[y0 * w + x1] ushr shift) and 0xFF
    val p01 = (pixels[y1 * w + x0] ushr shift) and 0xFF
    val p11 = (pixels[y1 * w + x1] ushr shift) and 0xFF

    val top = p00 + (p10 - p00) * tx
    val bot = p01 + (p11 - p01) * tx
    return top + (bot - top) * ty
}

private fun applyFastBlur(source: Bitmap, radiusPx: Int): Bitmap {
    if (radiusPx <= 1) return source
    val origW = source.width
    val origH = source.height
    val downFactor = when {
        maxOf(origW, origH) > 1400 -> 4
        maxOf(origW, origH) > 800 -> 3
        else -> 2
    }
    val sw = (origW / downFactor).coerceAtLeast(32)
    val sh = (origH / downFactor).coerceAtLeast(32)
    val scaled = Bitmap.createScaledBitmap(source, sw, sh, true)
    val r = (radiusPx / downFactor).coerceIn(2, 24)

    val pixels = IntArray(sw * sh)
    val temp = IntArray(sw * sh)
    scaled.getPixels(pixels, 0, sw, 0, 0, sw, sh)
    scaled.recycle()

    repeat(3) {
        boxBlurHorizontal(pixels, temp, sw, sh, r)
        boxBlurVertical(temp, pixels, sw, sh, r)
    }

    val blurredSmall = Bitmap.createBitmap(pixels, sw, sh, Bitmap.Config.ARGB_8888)
    val result = Bitmap.createScaledBitmap(blurredSmall, origW, origH, true)
    if (result !== blurredSmall) blurredSmall.recycle()
    return result
}

private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
    val div = radius * 2 + 1
    for (y in 0 until h) {
        val row = y * w
        var sumR = 0
        var sumG = 0
        var sumB = 0
        for (i in -radius..radius) {
            val p = src[row + i.coerceIn(0, w - 1)]
            sumR += (p ushr 16) and 0xFF
            sumG += (p ushr 8) and 0xFF
            sumB += p and 0xFF
        }
        for (x in 0 until w) {
            dst[row + x] = (0xFF shl 24) or ((sumR / div) shl 16) or ((sumG / div) shl 8) or (sumB / div)
            val addP = src[row + (x + radius + 1).coerceAtMost(w - 1)]
            val subP = src[row + (x - radius).coerceAtLeast(0)]
            sumR += ((addP ushr 16) and 0xFF) - ((subP ushr 16) and 0xFF)
            sumG += ((addP ushr 8) and 0xFF) - ((subP ushr 8) and 0xFF)
            sumB += (addP and 0xFF) - (subP and 0xFF)
        }
    }
}

private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
    val div = radius * 2 + 1
    for (x in 0 until w) {
        var sumR = 0
        var sumG = 0
        var sumB = 0
        for (i in -radius..radius) {
            val p = src[i.coerceIn(0, h - 1) * w + x]
            sumR += (p ushr 16) and 0xFF
            sumG += (p ushr 8) and 0xFF
            sumB += p and 0xFF
        }
        for (y in 0 until h) {
            dst[y * w + x] = (0xFF shl 24) or ((sumR / div) shl 16) or ((sumG / div) shl 8) or (sumB / div)
            val addP = src[(y + radius + 1).coerceAtMost(h - 1) * w + x]
            val subP = src[(y - radius).coerceAtLeast(0) * w + x]
            sumR += ((addP ushr 16) and 0xFF) - ((subP ushr 16) and 0xFF)
            sumG += ((addP ushr 8) and 0xFF) - ((subP ushr 8) and 0xFF)
            sumB += (addP and 0xFF) - (subP and 0xFF)
        }
    }
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
