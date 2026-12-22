package com.notayan.wallwidgy.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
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
    Waves("Waves", 0.72f, 0.50f, true),
    Pixelate("Pixelate", 0.78f, 0.55f, true),
    Hexagons("Hexagons", 0.75f, 0.55f, true),
    Grid("Grid", 0.52f, 0.50f, true),
    DotGrid("Dot Grid", 0.55f, 0.55f, true)
}

data class WallpaperEffectConfig(
    val effect: WallpaperEffect = WallpaperEffect.None,
    val intensity: Float = 0.70f,
    val scale: Float = 0.50f
)

fun applyWallpaperEffect(
    source: Bitmap,
    config: WallpaperEffectConfig
): Bitmap {
    if (config.effect == WallpaperEffect.None || config.intensity <= 0.01f) {
        return source
    }
    val safeIntensity = config.intensity.coerceIn(0f, 1f)
    val safeScale = config.scale.coerceIn(0f, 1f)
    return when (config.effect) {
        WallpaperEffect.None -> source
        WallpaperEffect.Atmosphere -> applyAtmosphereEffect(source, safeIntensity)
        WallpaperEffect.Waves -> applyWavesGlassEffect(source, safeIntensity, safeScale)
        WallpaperEffect.Pixelate -> applyPixelateMosaicEffect(source, safeIntensity, safeScale)
        WallpaperEffect.Hexagons -> applyHexagonsEffect(source, safeIntensity, safeScale)
        WallpaperEffect.Grid -> applyHairlineGridEffect(source, safeIntensity, safeScale)
        WallpaperEffect.DotGrid -> applyDotGridEffect(source, safeIntensity, safeScale)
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
    // Scale blur radius proportionally to image dimension so small preview,
    // fullscreen preview, and full-res export look identical.
    val maxDim = maxOf(source.width, source.height).toFloat()
    val radiusPx = (maxDim * (0.015f + intensity * 0.045f)).toInt().coerceAtLeast(4)
    val blurred = applyFastBlur(source, radiusPx = radiusPx)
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

/**
 * Spectral "WAVES": Flowing S-curve fluted glass ribs with smooth cylindrical
 * refraction, crisp dark trough seams, specular rim highlights, and bilinear sampling.
 */
private fun applyWavesGlassEffect(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val w = source.width
    val h = source.height
    val srcPixels = IntArray(w * h)
    val dstPixels = IntArray(w * h)
    source.getPixels(srcPixels, 0, w, 0, 0, w, h)

    val ribCount = (18f + scale * 34f).coerceIn(14f, 56f)
    val ribWidth = (w.toFloat() / ribCount).coerceAtLeast(6f)
    val bendStrength = ribWidth * (0.48f + intensity * 0.90f)
    val waveFreq1 = (2.2f + (1f - scale) * 1.4f) * (PI.toFloat() * 2f) / h.coerceAtLeast(1)
    val waveAmp = w * (0.045f + intensity * 0.055f)
    val grooveDark = 0.55f + intensity * 0.36f
    val highlightAmp = (22f + intensity * 34f)
    val chromaPx = w * (0.0008f + intensity * 0.0018f)

    // Precompute vertical S-curve displacement so each row is ultra fast
    val waveShift = FloatArray(h) { y ->
        sin(y * waveFreq1) * waveAmp +
            sin(y * waveFreq1 * 0.52f + 1.15f) * (waveAmp * 0.35f)
    }

    for (y in 0 until h) {
        val row = y * w
        val shift = waveShift[y]
        val fy = y.toFloat()
        for (x in 0 until w) {
            val pos = (x + shift) / ribWidth
            val frac = pos - floor(pos) // 0..1 inside curved rib
            val t = frac * 2f - 1f // -1..1 centered in rib

            // Cylindrical glass refraction curve
            val lens = sin(t * 1.48f)
            val off = -lens * bendStrength
            val fx = x + off

            // Crisp dark ridge shadow on one side, luminous specular edge on the opposite side
            val rightShadow = smoothstep(0.55f, 1.0f, t)
            val leftSeam = smoothstep(0.86f, 1.0f, -t)
            val bevelShade = (1f - rightShadow * grooveDark) * (1f - leftSeam * (grooveDark * 0.65f))
            val ribBody = 0.88f + 0.12f * (1f - abs(t))
            val shade = (bevelShade * ribBody).coerceIn(0.10f, 1.06f)

            val rimDist = t + 0.42f
            val sheen = exp(-rimDist * rimDist * 14f) * highlightAmp

            val cOff = lens * chromaPx
            val r = (sampleBilinearChannel(srcPixels, w, h, fx + cOff, fy, 16) * shade + sheen).toInt().coerceIn(0, 255)
            val g = (sampleBilinearChannel(srcPixels, w, h, fx, fy, 8) * shade + sheen).toInt().coerceIn(0, 255)
            val b = (sampleBilinearChannel(srcPixels, w, h, fx - cOff, fy, 0) * shade + sheen).toInt().coerceIn(0, 255)
            dstPixels[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    return Bitmap.createBitmap(dstPixels, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * Spectral "PIXELATE": Glowing rounded-square micro-LED mosaic tiles over a dark ground.
 * Tile size & brightness respond softly to luminance, matching the Spectral Short cleanly.
 */
private fun applyPixelateMosaicEffect(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val w = source.width
    val h = source.height
    val cols = (22f + scale * 32f).roundToInt().coerceIn(18, 60)
    val cellSize = w.toFloat() / cols
    val rows = (h.toFloat() / cellSize).toInt().coerceAtLeast(1)

    // Sample average color per cell via hardware-filtered downscale (instant & super clean!)
    val avgBmp = Bitmap.createScaledBitmap(source, cols, rows, true)
    val avgPixels = IntArray(cols * rows)
    avgBmp.getPixels(avgPixels, 0, cols, 0, 0, cols, rows)
    if (avgBmp !== source) avgBmp.recycle()

    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    // Dark slate-black matrix backdrop
    canvas.drawColor(0xFF06070A.toInt())

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rect = RectF()
    val maxTile = cellSize * (0.80f + intensity * 0.10f)
    val cornerBase = maxTile * 0.24f
    val boost = 1f + intensity * 0.18f

    for (ry in 0 until rows) {
        val cy = (ry + 0.5f) * cellSize
        val rowOff = ry * cols
        for (cxIdx in 0 until cols) {
            val c = avgPixels[rowOff + cxIdx]
            val rRaw = (c ushr 16) and 0xFF
            val gRaw = (c ushr 8) and 0xFF
            val bRaw = c and 0xFF
            val lum = (0.299f * rRaw + 0.587f * gRaw + 0.114f * bRaw) / 255f

            // Subtle size modulation by luminance so bright highlights glow larger than shadows
            val sizeMul = (0.58f + lum * 0.42f * (0.45f + intensity * 0.55f)).coerceIn(0.42f, 1f)
            val half = (maxTile * sizeMul) * 0.5f
            val cx = (cxIdx + 0.5f) * cellSize

            // Gentle brightness/lift on mid-highs, crisp dark gap around shadows
            val r = (rRaw * (0.82f + lum * 0.35f) * boost).toInt().coerceIn(0, 255)
            val g = (gRaw * (0.82f + lum * 0.35f) * boost).toInt().coerceIn(0, 255)
            val b = (bRaw * (0.82f + lum * 0.35f) * boost).toInt().coerceIn(0, 255)
            paint.color = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

            rect.set(cx - half, cy - half, cx + half, cy + half)
            val corner = (cornerBase * sizeMul).coerceAtLeast(1.5f)
            canvas.drawRoundRect(rect, corner, corner, paint)
        }
    }

    return out
}

/**
 * Spectral "HEXAGONS": Pointy-top honeycomb glass mosaic with crisp thin dark mortar
 * seams and subtle bevel shading across each hex cell.
 */
private fun applyHexagonsEffect(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val w = source.width
    val h = source.height
    val srcPixels = IntArray(w * h)
    val dstPixels = IntArray(w * h)
    source.getPixels(srcPixels, 0, w, 0, 0, w, h)

    // Hex circumradius scales smoothly with screen width so phone & tablet match visually
    val hexRadius = (w / (18f + scale * 32f)).coerceIn(8f, 44f)
    val sqrt3 = 1.7320508f
    val cellW = sqrt3 * hexRadius
    val rowStep = 1.5f * hexRadius
    val borderStart = (hexRadius * sqrt3 * 0.5f) * (0.80f - intensity * 0.08f)
    val borderEnd = (hexRadius * sqrt3 * 0.5f) * 0.99f
    val borderDark = 0.52f + intensity * 0.42f
    val blendWithCell = 0.68f + intensity * 0.24f

    for (y in 0 until h) {
        val fy = y.toFloat()
        val approxRow = floor(fy / rowStep).toInt()
        val rowOut = y * w
        for (x in 0 until w) {
            val fx = x.toFloat()
            // Check 3x3 candidate hex centers for exact nearest honeycomb cell
            var bestD2 = Float.MAX_VALUE
            var bestCx = fx
            var bestCy = fy
            for (dr in -1..1) {
                val rIdx = approxRow + dr
                val cy = rIdx * rowStep
                val xOffset = if ((rIdx and 1) == 1) cellW * 0.5f else 0f
                val approxCol = ((fx - xOffset) / cellW).roundToInt()
                for (dc in -1..1) {
                    val cx = (approxCol + dc) * cellW + xOffset
                    val dx = fx - cx
                    val dy = fy - cy
                    val d2 = dx * dx + dy * dy
                    if (d2 < bestD2) {
                        bestD2 = d2
                        bestCx = cx
                        bestCy = cy
                    }
                }
            }

            // Distance to pointy-top hex edge for crisp even seams
            val lx = abs(fx - bestCx)
            val ly = abs(fy - bestCy)
            val edgeDist = maxOf(lx, lx * 0.5f + ly * (sqrt3 * 0.5f))
            val seam = smoothstep(borderStart, borderEnd, edgeDist)
            val dome = (1f - (edgeDist / borderEnd).coerceIn(0f, 1f) * 0.14f) * (1f - seam * borderDark)

            val scx = bestCx.toInt().coerceIn(0, w - 1)
            val scy = bestCy.toInt().coerceIn(0, h - 1)
            val cellCol = srcPixels[scy * w + scx]
            val origCol = srcPixels[rowOut + x]

            val r = ((((cellCol ushr 16) and 0xFF) * blendWithCell + ((origCol ushr 16) and 0xFF) * (1f - blendWithCell)) * dome)
                .toInt().coerceIn(0, 255)
            val g = ((((cellCol ushr 8) and 0xFF) * blendWithCell + ((origCol ushr 8) and 0xFF) * (1f - blendWithCell)) * dome)
                .toInt().coerceIn(0, 255)
            val b = (((cellCol and 0xFF) * blendWithCell + (origCol and 0xFF) * (1f - blendWithCell)) * dome)
                .toInt().coerceIn(0, 255)

            dstPixels[rowOut + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    return Bitmap.createBitmap(dstPixels, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * Spectral "GRID": Clean, razor-sharp architectural hairline grid over the unblurred wallpaper.
 */
private fun applyHairlineGridEffect(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val out = source.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val w = out.width.toFloat()
    val h = out.height.toFloat()

    val cols = (10f + scale * 18f).roundToInt().coerceIn(8, 32)
    val step = w / cols
    val alpha = (28 + intensity * 72f).toInt().coerceIn(20, 120)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (alpha shl 24) or 0x000A0C10
        strokeWidth = (w / 720f).coerceIn(1f, 2.5f)
    }

    var x = step
    while (x < w) {
        canvas.drawLine(x, 0f, x, h, paint)
        x += step
    }
    var y = step
    while (y < h) {
        canvas.drawLine(0f, y, w, y, paint)
        y += step
    }
    return out
}

/**
 * Spectral "DOT GRID": Delicate drafting-paper micro-dots cleanly over the unblurred wallpaper.
 */
private fun applyDotGridEffect(
    source: Bitmap,
    intensity: Float,
    scale: Float
): Bitmap {
    val out = source.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val w = out.width.toFloat()
    val h = out.height.toFloat()

    val cols = (26f + scale * 38f).roundToInt().coerceIn(22, 72)
    val step = w / cols
    val radius = (step * (0.12f + intensity * 0.08f)).coerceIn(1f, step * 0.28f)
    val alpha = (48 + intensity * 96f).toInt().coerceIn(36, 165)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (alpha shl 24) or 0x00080A0E
    }

    var y = step * 0.5f
    while (y < h) {
        var x = step * 0.5f
        while (x < w) {
            canvas.drawCircle(x, y, radius, paint)
            x += step
        }
        y += step
    }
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
    // Normalize working blur buffer to a consistent long-edge target (~360px)
    // so kernel softness matches identically across preview and full-res bitmaps.
    val targetLongEdge = 360f
    val maxDim = maxOf(origW, origH).toFloat()
    val downScale = (targetLongEdge / maxDim).coerceIn(0.05f, 1f)
    val sw = (origW * downScale).toInt().coerceAtLeast(32)
    val sh = (origH * downScale).toInt().coerceAtLeast(32)
    val scaled = Bitmap.createScaledBitmap(source, sw, sh, true)
    val r = (radiusPx * downScale).toInt().coerceIn(2, 24)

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
