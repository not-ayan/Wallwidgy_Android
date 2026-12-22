package com.notayan.wallwidgy.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.abs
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
    None("None", 0f, 0.5f, false),
    Fluted("Fluted", 0.72f, 0.48f, true),
    GlassH("Ribbed H", 0.68f, 0.48f, true),
    Liquid("Liquid", 0.58f, 0.42f, true),
    Blur("Blur", 0.55f, 0.5f, false),
    Atmosphere("Atmosphere", 0.70f, 0.5f, false),
    Progressive("Grad Blur", 0.75f, 0.5f, false),
    Dots("Dot Matrix", 0.62f, 0.45f, true),
    Grain("Grain", 0.52f, 0.5f, false),
    Scanlines("Scanlines", 0.50f, 0.5f, true)
}

data class WallpaperEffectConfig(
    val effect: WallpaperEffect = WallpaperEffect.None,
    val intensity: Float = 0.72f,
    val scale: Float = 0.48f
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
        WallpaperEffect.Fluted -> applyFlutedGlass(source, safeConfig.intensity, safeConfig.scale, horizontal = false)
        WallpaperEffect.GlassH -> applyFlutedGlass(source, safeConfig.intensity, safeConfig.scale, horizontal = true)
        WallpaperEffect.Liquid -> applyLiquidGlass(source, safeConfig.intensity, safeConfig.scale)
        WallpaperEffect.Blur -> applyFastBlur(source, radiusPx = (6 + safeConfig.intensity * 42f).toInt())
        WallpaperEffect.Atmosphere -> applyAtmosphereEffect(source, safeConfig.intensity)
        WallpaperEffect.Progressive -> applyProgressiveBlur(source, safeConfig.intensity)
        WallpaperEffect.Dots -> applyDotMatrixEffect(source, safeConfig.intensity, safeConfig.scale)
        WallpaperEffect.Grain -> applyGrainVignetteEffect(source, safeConfig.intensity)
        WallpaperEffect.Scanlines -> applyScanlinesEffect(source, safeConfig.intensity, safeConfig.scale)
    }
}

/**
 * Optical cylindrical-lens fluted / reeded glass inspired by architectural glass panels:
 * refracts pixels across each rib with dark recessed edge grooves and subtle glass sheen.
 */
private fun applyFlutedGlass(
    source: Bitmap,
    intensity: Float,
    scale: Float,
    horizontal: Boolean
): Bitmap {
    val w = source.width
    val h = source.height
    val srcPixels = IntArray(w * h)
    val dstPixels = IntArray(w * h)
    source.getPixels(srcPixels, 0, w, 0, 0, w, h)

    val ribCount = if (horizontal) {
        (16f + scale * 44f).coerceIn(12f, 64f)
    } else {
        (12f + scale * 38f).coerceIn(10f, 56f)
    }
    val axisLen = if (horizontal) h.toFloat() else w.toFloat()
    val ribSizePx = (axisLen / ribCount).coerceAtLeast(4f)
    val bendStrength = ribSizePx * (0.45f + intensity * 1.15f)
    val grooveStrength = 0.42f + intensity * 0.46f
    val sheenStrength = 0.06f + intensity * 0.14f
    val chromaShiftPx = (1.0f + intensity * 2.4f)

    // Precompute 1D lookup tables along the rib axis for huge speedup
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

        // Smooth cylindrical lens curve with sharper edge refraction like real reeded glass
        val lens = t * (0.55f + 0.45f * t * t)
        sampleOffset[i] = -lens * bendStrength

        // Dark vertical/horizontal recessed groove between ribs
        val edge = smoothstep(0.68f, 1.0f, absT)
        shadeMul[i] = (1f - edge * grooveStrength).coerceIn(0.08f, 1f)

        // Subtle off-center specular highlight inside each glass cylinder
        val sDist = t + 0.28f
        sheenAdd[i] = exp(-sDist * sDist * 11f) * sheenStrength * 255f

        // Slight optical chromatic dispersion toward rib edges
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

            val sxR: Int
            val sxG: Int
            val sxB: Int
            val syR: Int
            val syG: Int
            val syB: Int

            if (horizontal) {
                sxR = x; sxG = x; sxB = x
                syG = (y + off).toInt().coerceIn(0, h - 1)
                syR = (y + off + cOff).toInt().coerceIn(0, h - 1)
                syB = (y + off - cOff).toInt().coerceIn(0, h - 1)
            } else {
                syR = y; syG = y; syB = y
                sxG = (x + off).toInt().coerceIn(0, w - 1)
                sxR = (x + off + cOff).toInt().coerceIn(0, w - 1)
                sxB = (x + off - cOff).toInt().coerceIn(0, w - 1)
            }

            val r = (((srcPixels[syR * w + sxR] ushr 16) and 0xFF) * shade + sheen).toInt().coerceIn(0, 255)
            val g = (((srcPixels[syG * w + sxG] ushr 8) and 0xFF) * shade + sheen).toInt().coerceIn(0, 255)
            val b = ((srcPixels[syB * w + sxB] and 0xFF) * shade + sheen).toInt().coerceIn(0, 255)
            dstPixels[rowOffset + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    return Bitmap.createBitmap(dstPixels, w, h, Bitmap.Config.ARGB_8888)
}

private fun applyLiquidGlass(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val w = source.width
    val h = source.height
    val srcPixels = IntArray(w * h)
    val dstPixels = IntArray(w * h)
    source.getPixels(srcPixels, 0, w, 0, 0, w, h)

    val freq = (3f + scale * 9f) * (2f * PI.toFloat())
    val ampX = w * (0.008f + intensity * 0.032f)
    val ampY = h * (0.006f + intensity * 0.022f)

    val sinY = FloatArray(h) { y -> sin((y.toFloat() / h) * freq) }
    val sinX = FloatArray(w) { x -> sin((x.toFloat() / w) * (freq * 0.85f)) }

    for (y in 0 until h) {
        val row = y * w
        val wy = sinY[y]
        for (x in 0 until w) {
            val wx = sinX[x]
            val sx = (x + wy * ampX + wx * ampX * 0.35f).toInt().coerceIn(0, w - 1)
            val sy = (y + wx * ampY + wy * ampY * 0.25f).toInt().coerceIn(0, h - 1)
            val p = srcPixels[sy * w + sx]
            val highlight = ((wx * wy).coerceAtLeast(0f) * intensity * 26f).toInt()
            val r = (((p ushr 16) and 0xFF) + highlight).coerceIn(0, 255)
            val g = (((p ushr 8) and 0xFF) + highlight).coerceIn(0, 255)
            val b = ((p and 0xFF) + highlight).coerceIn(0, 255)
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
 * Clear top/subject fading smoothly into deep frosted blur at the bottom for icons/widgets.
 */
private fun applyProgressiveBlur(
    source: Bitmap,
    intensity: Float
): Bitmap {
    val w = source.width
    val h = source.height
    val blurred = applyFastBlur(source, radiusPx = (12 + intensity * 44f).toInt())
    val srcPixels = IntArray(w * h)
    val blurPixels = IntArray(w * h)
    source.getPixels(srcPixels, 0, w, 0, 0, w, h)
    blurred.getPixels(blurPixels, 0, w, 0, 0, w, h)
    if (blurred !== source) blurred.recycle()

    val startFrac = 0.22f
    val endFrac = 0.86f
    for (y in 0 until h) {
        val yf = y.toFloat() / h.coerceAtLeast(1)
        val t = smoothstep(startFrac, endFrac, yf) * (0.65f + intensity * 0.35f)
        val invT = 1f - t
        val dim = 1f - t * intensity * 0.22f
        val row = y * w
        for (x in 0 until w) {
            val idx = row + x
            val s = srcPixels[idx]
            val b = blurPixels[idx]
            val r = ((((s ushr 16) and 0xFF) * invT + ((b ushr 16) and 0xFF) * t) * dim).toInt().coerceIn(0, 255)
            val g = ((((s ushr 8) and 0xFF) * invT + ((b ushr 8) and 0xFF) * t) * dim).toInt().coerceIn(0, 255)
            val bl = (((s and 0xFF) * invT + (b and 0xFF) * t) * dim).toInt().coerceIn(0, 255)
            srcPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
        }
    }
    return Bitmap.createBitmap(srcPixels, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * Nothing OS inspired dot-matrix grid layered over a soft blur.
 */
private fun applyDotMatrixEffect(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val blurred = applyFastBlur(source, radiusPx = (8 + intensity * 26f).toInt())
    val w = blurred.width
    val h = blurred.height
    val pixels = IntArray(w * h)
    blurred.getPixels(pixels, 0, w, 0, 0, w, h)
    if (blurred !== source) blurred.recycle()

    val cell = (10f + (1f - scale) * 18f).toInt().coerceAtLeast(6)
    val half = cell * 0.5f
    val dotRadius = cell * (0.28f + intensity * 0.14f)
    val darkenBg = 1f - (0.35f + intensity * 0.45f)

    for (y in 0 until h) {
        val dy = (y % cell) + 0.5f - half
        val dy2 = dy * dy
        val row = y * w
        for (x in 0 until w) {
            val dx = (x % cell) + 0.5f - half
            val dist = sqrt(dx * dx + dy2)
            val mask = 1f - smoothstep(dotRadius * 0.72f, dotRadius, dist)
            val mul = darkenBg + (1f - darkenBg) * mask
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
        vignetteStrength = 0.25f + intensity * 0.40f,
        grainStrength = 0.05f + intensity * 0.13f,
        dimFactor = 1f
    )
    return out
}

private fun applyScanlinesEffect(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val w = source.width
    val h = source.height
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)

    val period = (4 + ((1f - scale) * 10f).toInt()).coerceAtLeast(3)
    val darkLine = 1f - (0.18f + intensity * 0.52f)
    val cx = w * 0.5f
    val cy = h * 0.5f
    val maxDist2 = cx * cx + cy * cy

    for (y in 0 until h) {
        val isGap = (y % period) < (period / 2)
        val lineMul = if (isGap) darkLine else 1f
        val dy = y - cy
        val dy2 = dy * dy
        val row = y * w
        for (x in 0 until w) {
            val dx = x - cx
            val vig = 1f - ((dx * dx + dy2) / maxDist2) * (0.22f + intensity * 0.25f)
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
            val vig = (1f - d2 * vignetteStrength).coerceIn(0.2f, 1f) * dimFactor

            // Fast xorshift32 noise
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

/**
 * Fast O(W*H) 3-pass separable box blur approximating a creamy Gaussian blur.
 * Works identically on every Android API level with zero native/RenderScript deps.
 */
private fun applyFastBlur(source: Bitmap, radiusPx: Int): Bitmap {
    if (radiusPx <= 1) return source
    val origW = source.width
    val origH = source.height
    // Downscale moderately for huge speed & creamier wide blur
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
