package com.notayan.wallwidgy.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class CropBounds(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

internal fun calculateCenterCropBounds(
    srcWidth: Int,
    srcHeight: Int,
    targetWidth: Int,
    targetHeight: Int
): CropBounds {
    if (srcWidth <= 0 || srcHeight <= 0 || targetWidth <= 0 || targetHeight <= 0) {
        return CropBounds(0, 0, srcWidth.coerceAtLeast(1), srcHeight.coerceAtLeast(1))
    }

    val srcRatio = srcWidth.toDouble() / srcHeight.toDouble()
    val targetRatio = targetWidth.toDouble() / targetHeight.toDouble()
    if (abs(srcRatio - targetRatio) < 0.002) {
        return CropBounds(0, 0, srcWidth, srcHeight)
    }

    return if (srcRatio > targetRatio) {
        val cropW = (srcHeight * targetRatio).roundToInt().coerceIn(1, srcWidth)
        val left = ((srcWidth - cropW) / 2).coerceAtLeast(0)
        CropBounds(left = left, top = 0, width = cropW, height = srcHeight)
    } else {
        val cropH = (srcWidth / targetRatio).roundToInt().coerceIn(1, srcHeight)
        val top = ((srcHeight - cropH) / 2).coerceAtLeast(0)
        CropBounds(left = 0, top = top, width = srcWidth, height = cropH)
    }
}

object WallpaperSetter {

    fun resolveFixedDisplaySize(context: Context): Pair<Int, Int> {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (windowManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bounds = windowManager.maximumWindowMetrics.bounds
                if (bounds.width() > 0 && bounds.height() > 0) {
                    return bounds.width() to bounds.height()
                }
            } else {
                val realDm = DisplayMetrics()
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay?.getRealMetrics(realDm)
                if (realDm.widthPixels > 0 && realDm.heightPixels > 0) {
                    return realDm.widthPixels to realDm.heightPixels
                }
            }
        }
        val dm = context.resources.displayMetrics
        return dm.widthPixels.coerceAtLeast(1) to dm.heightPixels.coerceAtLeast(1)
    }

    fun prepareFixedBitmap(context: Context, source: Bitmap): Bitmap {
        val (screenW, screenH) = resolveFixedDisplaySize(context)
        val crop = calculateCenterCropBounds(source.width, source.height, screenW, screenH)

        val cropped = if (
            crop.left > 0 ||
            crop.top > 0 ||
            crop.width != source.width ||
            crop.height != source.height
        ) {
            Bitmap.createBitmap(source, crop.left, crop.top, crop.width, crop.height)
        } else {
            source
        }

        return if (cropped.width > screenW && cropped.height > screenH) {
            val scaled = Bitmap.createScaledBitmap(cropped, screenW, screenH, true)
            if (cropped !== source && cropped !== scaled) {
                cropped.recycle()
            }
            scaled
        } else {
            cropped
        }
    }

    fun applyFixedWallpaper(
        context: Context,
        bitmap: Bitmap,
        flags: Int,
        wallpaperManager: WallpaperManager = WallpaperManager.getInstance(context)
    ) {
        val fixed = prepareFixedBitmap(context, bitmap)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val cropHint = Rect(0, 0, fixed.width, fixed.height)
                wallpaperManager.setBitmap(fixed, cropHint, true, flags)
            } else {
                wallpaperManager.setBitmap(fixed)
            }
        } finally {
            if (fixed !== bitmap && !fixed.isRecycled) {
                fixed.recycle()
            }
        }
    }
}
