package com.notayan.wallwidgy.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

enum class WallpaperEffect(
    val label: String,
    val defaultIntensity: Float
) {
    None("Original", 0f),
    Atmosphere("Atmosphere", 0.70f)
}

data class WallpaperEffectConfig(
    val effect: WallpaperEffect = WallpaperEffect.None,
    val intensity: Float = 0.70f
)

fun applyWallpaperEffect(
    source: Bitmap,
    config: WallpaperEffectConfig
): Bitmap {
    if (config.effect == WallpaperEffect.None || config.intensity <= 0.01f) {
        return source
    }
    return when (config.effect) {
        WallpaperEffect.None -> source
        WallpaperEffect.Atmosphere -> applyAtmosphereEffect(source, config.intensity.coerceIn(0f, 1f))
    }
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
    val out = Bitmap.createBitmap(blurred.width, blurred.height, Bitmap.Config.ARGB_8888)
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
