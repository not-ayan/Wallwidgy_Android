package com.notayan.wallwidgy.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notayan.wallwidgy.ui.theme.AppIconManager
import com.notayan.wallwidgy.ui.theme.AppIconOption
import com.notayan.wallwidgy.ui.theme.LocalWallFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

private const val INTRO_DURATION_MS = 1750
private const val HOME_PREPARE_MS = 1480f

private val EaseOutBack = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
private val EaseOutQuint = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val EaseInOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
private val EaseInQuart = CubicBezierEasing(0.5f, 0f, 0.75f, 0f)
private val EaseInSmooth = CubicBezierEasing(0.6f, 0f, 0.85f, 0.25f)

private class OgSplashAssets {
    // Exact finalized Relaxed Grounded Exit path from branding/wallwidgy-og.svg (108x108 space)
    val ogWPath: Path = PathParser().parsePathString(
        "M28.5,40.5 C16.5,49 17,70.5 31,72.8 C45,75 54.5,60.5 52.5,50.5 " +
            "C51,43.2 43.5,44 44.5,53.5 C45.8,64.5 53,73.2 65,72.2 " +
            "C78.5,71 84.5,51 81.5,34.5 C79.5,23.8 68.8,25.2 69.8,40 " +
            "C70.8,54.5 75.5,72.5 88.5,71"
    ).toPath()

    // Smile arc positioned identically beneath the eyes in 108x108 space
    val smilePath: Path = PathParser().parsePathString(
        "M32,57 C41.5,70.5 66.5,70.5 76,55"
    ).toPath()

    val ogMeasure = PathMeasure().apply { setPath(ogWPath, false) }
    val ogLength: Float = ogMeasure.length

    val smileMeasure = PathMeasure().apply { setPath(smilePath, false) }
    val smileLength: Float = smileMeasure.length

    // Reusable segment paths — zero per-frame Path allocations
    val smileSeg = Path()
    val ogSeg = Path()
}

private class LauncherIconAssets {
    val rim: Path = PathParser().parsePathString(
        "M45.28,2.35 L101.71,6.29 A33.68,33.68 49 0 1 132.95,42.24 " +
            "L125.96,142.17 A33.68,33.68 49 0 1 90.02,173.42 " +
            "L33.59,169.47 A33.68,33.68 49 0 1 2.35,133.53 " +
            "L9.34,33.59 A33.68,33.68 49 0 1 45.28,2.35 Z"
    ).toPath()

    val body: Path = PathParser().parsePathString(
        "M45.44,3.83 L101.54,7.75 A32,32 125.78 0 1 131.23,41.9 " +
            "L124.49,138.28 A32,32 59.53 0 1 90.34,167.97 " +
            "L34.23,164.04 A32,32 99.22 0 1 4.54,129.89 " +
            "L11.28,33.52 A32,32 61.85 0 1 45.44,3.83 Z"
    ).toPath()

    val screenClip: Path = PathParser().parsePathString(
        "M46.93,7.56 L98.69,11.18 C115.05,12.33 127.78,26.73 126.65,42.82 " +
            "L120.1,136.54 C118.97,152.64 104.37,165.13 88.01,163.99 " +
            "L36.25,160.37 C19.89,159.22 7.16,144.82 8.29,128.72 " +
            "L14.84,35 C15.97,18.91 30.57,6.42 46.93,7.56 Z"
    ).toPath()

    val sky: Path = PathParser().parsePathString(
        "M130.93,11.39 L14.98,3.28 L4.01,160.16 L119.96,168.27 L130.93,11.39 Z"
    ).toPath()

    val wave1: Path = PathParser().parsePathString(
        "M11.28,56.25 C44.26,40.81 82.81,44.88 126.94,68.43 " +
            "L119.82,170.3 L3.87,162.2 L11.28,56.25 Z"
    ).toPath()

    val wave2: Path = PathParser().parsePathString(
        "M6.61,70.15 C43.95,56.39 84.35,61.26 127.82,84.77 " +
            "L122.54,160.15 L0.91,151.65 L6.61,70.15 Z"
    ).toPath()

    val creature: Path = PathParser().parsePathString(
        "M-0.11,165.74 L4.99,92.8 C31.35,59.43 48.58,90.53 67.92,98.84 " +
            "C82.16,104.95 95.21,103.12 108.27,113.53 " +
            "C120.25,123.08 130.46,143.34 130.29,145.78 L128.26,174.71 L-0.11,165.74 Z"
    ).toPath()

    val eyeL: Path = PathParser().parsePathString(
        "M28.67,121.43 C32.56,121.7 36.07,116.81 36.51,110.51 " +
            "C36.95,104.21 34.15,98.88 30.26,98.61 C26.38,98.33 22.87,103.22 22.43,109.52 " +
            "C21.99,115.82 24.78,121.15 28.67,121.43 Z"
    ).toPath()

    val eyeR: Path = PathParser().parsePathString(
        "M50.41,122.94 C54.3,123.22 57.81,118.33 58.25,112.03 " +
            "C58.69,105.73 55.89,100.4 52.01,100.13 C48.12,99.85 44.61,104.74 44.17,111.04 " +
            "C43.73,117.35 46.52,122.67 50.41,122.94 Z"
    ).toPath()

    val glintL: Path = PathParser().parsePathString(
        "M27.35,107.51 C28.61,107.6 29.7,106.67 29.79,105.43 " +
            "C29.87,104.19 28.92,103.12 27.67,103.03 C26.41,102.94 25.32,103.88 25.23,105.11 " +
            "C25.15,106.35 26.09,107.43 27.35,107.51 Z"
    ).toPath()

    val glintR: Path = PathParser().parsePathString(
        "M49.09,109.03 C50.35,109.12 51.44,108.19 51.53,106.95 " +
            "C51.61,105.71 50.66,104.64 49.41,104.55 C48.15,104.46 47.06,105.39 46.97,106.63 " +
            "C46.89,107.87 47.84,108.94 49.09,109.03 Z"
    ).toPath()

    val unitAuraBrush = Brush.radialGradient(
        0.0f to Color(0xFF3B82F6),
        0.55f to Color(0xFF1D4ED8).copy(alpha = 0.42f),
        1.0f to Color.Transparent,
        center = Offset.Zero,
        radius = 100f
    )

    val bezelBrush = Brush.radialGradient(
        0.0f to Color.White,
        0.6f to Color(0xFFE2E8F0),
        1.0f to Color(0xFF94A3B8),
        center = Offset(39.24f, 23.77f),
        radius = 117.4f
    )

    val skyBrush = Brush.linearGradient(
        0.0f to Color(0xFF1C2A51),
        1.0f to Color(0xFF2563EB),
        start = Offset(110.75f, 12.43f),
        end = Offset(86.36f, 169f)
    )

    val wave1Brush = Brush.linearGradient(
        0.0f to Color(0xFF1D4ED8),
        0.33f to Color(0xFF0F2972),
        start = Offset(70.11f, 48.01f),
        end = Offset(61.84f, 166.25f)
    )

    val wave2Brush = Brush.linearGradient(
        0.0f to Color(0xFF3B82F6),
        1.0f to Color(0xFF234C90),
        start = Offset(68.18f, 63.54f),
        end = Offset(61.73f, 155.9f)
    )

    val creatureBrush = Brush.radialGradient(
        0.0f to Color.White,
        0.55f to Color(0xFFBBCDD8),
        1.0f to Color(0xFFCBD5E1),
        center = Offset(50.03f, 94.34f),
        radius = 109.39f
    )
}

private fun prog(tMs: Float, startMs: Float, endMs: Float): Float {
    return ((tMs - startMs) / (endMs - startMs)).coerceIn(0f, 1f)
}

private fun lerpf(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/**
 * Zero-recomposition opening motion overlay: automatically matches the active launcher icon.
 * - [AppIconOption.Og] (default): Elisa-inspired Smile → wink → tilt → bi-directional OG `w` write-on.
 * - [AppIconOption.Neo]: Tilted card mascot splash with animated waves and blinking eyes.
 */
@Composable
fun OpeningMotionOverlay(
    backgroundColor: Color,
    wordmarkColor: Color,
    accentColor: Color,
    onPrepareHome: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val activeIcon = remember { AppIconManager.getCurrentIcon(context) }

    when (activeIcon) {
        AppIconOption.Og, AppIconOption.Winter -> OgSmileOpeningOverlay(
            backgroundColor = backgroundColor,
            accentColor = accentColor,
            onPrepareHome = onPrepareHome,
            onFinished = onFinished
        )
        AppIconOption.Neo -> NeoCardOpeningOverlay(
            backgroundColor = backgroundColor,
            wordmarkColor = wordmarkColor,
            onPrepareHome = onPrepareHome,
            onFinished = onFinished
        )
    }
}

@Composable
private fun OgSmileOpeningOverlay(
    backgroundColor: Color,
    accentColor: Color,
    onPrepareHome: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val assets = remember { OgSplashAssets() }
    val timeMs = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val animScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)

        if (animScale <= 0f) {
            onPrepareHome()
            onFinished()
            return@LaunchedEffect
        }

        var preparedHome = false
        timeMs.animateTo(
            targetValue = INTRO_DURATION_MS.toFloat(),
            animationSpec = tween(durationMillis = INTRO_DURATION_MS, easing = LinearEasing)
        ) {
            if (!preparedHome && value >= HOME_PREPARE_MS) {
                preparedHome = true
                onPrepareHome()
            }
        }
        if (!preparedHome) onPrepareHome()
        delay(16L)
        onFinished()
    }

    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (timeMs.value < HOME_PREPARE_MS) {
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
    ) {
        val containerHeightPx = with(density) { maxHeight.toPx() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = timeMs.value

            val backdropAlpha = 1f - EaseInOutCubic.transform(prog(t, 1450f, 1745f))
            if (backdropAlpha > 0.005f) {
                drawRect(color = backgroundColor.copy(alpha = backdropAlpha))
            }

            val exitAlpha = 1f - EaseInQuart.transform(prog(t, 1420f, 1700f))
            if (exitAlpha <= 0.005f) return@Canvas

            val targetMarkSize = min(size.width * 0.42f, 168.dp.toPx())
            val unitScale = targetMarkSize / 108f

            val settleProg = prog(t, 1340f, 1560f)
            val settleScale = 1f + if (settleProg > 0f && settleProg < 1f) {
                sin(PI.toFloat() * settleProg) * 0.03f
            } else {
                0f
            }
            val exitScale = lerpf(1.0f, 0.90f, EaseInQuart.transform(prog(t, 1420f, 1700f)))

            val cx = size.width / 2f
            val cy = size.height / 2f

            translate(left = cx - 54f, top = cy - 54f) {
                scale(
                    scaleX = unitScale * settleScale * exitScale,
                    scaleY = unitScale * settleScale * exitScale,
                    pivot = Offset(54f, 54f)
                ) {
                    // 1) Smile draws outward from bottom-center dot -> softens -> tilts -> hands off cleanly
                    val sDraw = EaseOutQuint.transform(prog(t, 140f, 400f))
                    val sStart = lerpf(0.5f, 0.0f, sDraw)
                    val sEnd = lerpf(0.5f, 1.0f, sDraw)

                    val dimDown = EaseInOutCubic.transform(prog(t, 340f, 470f))
                    val dimUp = EaseInOutCubic.transform(prog(t, 640f, 770f))
                    val baseSmileAlpha = lerpf(1.0f, 0.48f, dimDown * (1f - dimUp))

                    val sRetract = EaseInSmooth.transform(prog(t, 870f, 995f))
                    val smileFadeOut = 1f - EaseInSmooth.transform(prog(t, 945f, 1010f))
                    val smileAlpha = if (t < 80f) {
                        0f
                    } else if (t < 140f) {
                        prog(t, 80f, 140f)
                    } else {
                        baseSmileAlpha * smileFadeOut
                    } * exitAlpha

                    val tiltIn = EaseInOutCubic.transform(prog(t, 620f, 820f))
                    val tiltOut = EaseInOutCubic.transform(prog(t, 860f, 980f))
                    val tiltDeg = -10f * tiltIn * (1f - tiltOut)

                    if (smileAlpha > 0.005f) {
                        val a = if (t < 140f) 0.48f else if (t < 870f) sStart else lerpf(0f, 0.34f, sRetract)
                        val b = if (t < 140f) 0.52f else if (t < 870f) sEnd else lerpf(1f, 0.66f, sRetract)
                        assets.smileSeg.reset()
                        assets.smileMeasure.getSegment(
                            a * assets.smileLength,
                            b * assets.smileLength,
                            assets.smileSeg,
                            true
                        )
                        rotate(degrees = if (abs(tiltDeg) > 0.05f) tiltDeg else 0f, pivot = Offset(54f, 64f)) {
                            drawPath(
                                path = assets.smileSeg,
                                color = accentColor.copy(alpha = smileAlpha),
                                style = Stroke(width = 6.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }

                    // 2) Two playful eyes: bloom -> cheeky right-eye wink -> lift & drop into loops
                    val dotPop = EaseOutBack.transform(prog(t, 30f, 210f)).coerceAtLeast(0f)
                    val baseEyeSize = 7.0f * dotPop

                    val winkIn = EaseInOutCubic.transform(prog(t, 440f, 520f))
                    val winkOut = EaseInOutCubic.transform(prog(t, 600f, 680f))
                    val winkAmt = winkIn * (1f - winkOut)

                    val lift = EaseInOutCubic.transform(prog(t, 630f, 820f))
                    val drop = EaseInSmooth.transform(prog(t, 830f, 990f))

                    // Left eye -> glides down into center loop stem
                    val lx = lerpf(42.5f, 49.0f, drop)
                    val ly = lerpf(43.5f, 45.0f, lift) + lerpf(0f, 14.0f, drop)
                    val lw = lerpf(baseEyeSize, 4.6f, drop)
                    val lh = lerpf(baseEyeSize, 4.6f + 6.5f * sin(PI.toFloat() * drop), drop)
                    val lAlpha = prog(t, 30f, 100f) * (1f - EaseInSmooth.transform(prog(t, 920f, 995f))) * exitAlpha
                    drawPill(
                        cx = lx, cy = ly, w = lw, h = lh,
                        color = accentColor.copy(alpha = lAlpha),
                        rotationDeg = lerpf(0f, 10f, drop)
                    )

                    // Right eye -> winks, lifts high, stretches vertically into the tall right loop
                    val rx = lerpf(65.5f, 67.5f, drop)
                    val ry = lerpf(43.5f, 34.5f, lift) + lerpf(0f, 18.0f, drop)
                    val rw = lerpf(lerpf(baseEyeSize, 12.2f, winkAmt), 4.8f, drop)
                    val rh = lerpf(baseEyeSize, 2.9f, winkAmt) + 9.0f * sin(PI.toFloat() * drop)
                    val rAlpha = prog(t, 45f, 115f) * (1f - EaseInSmooth.transform(prog(t, 930f, 1000f))) * exitAlpha
                    drawPill(
                        cx = rx, cy = ry, w = rw, h = rh,
                        color = accentColor.copy(alpha = rAlpha),
                        rotationDeg = lerpf(-6f * winkAmt, -8f, drop)
                    )

                    // 3) Finalized OG w bi-directional trim-path write-on (zero distortion, continuous handoff)
                    if (t >= 955f) {
                        val origin = 0.48f
                        val pBack = EaseOutQuint.transform(prog(t, 965f, 1410f))
                        val pFwd = EaseInOutCubic.transform(prog(t, 965f, 1445f))
                        val wStart = lerpf(origin - 0.04f, 0.0f, pBack).coerceIn(0f, 1f)
                        val wEnd = lerpf(origin + 0.06f, 1.0f, pFwd).coerceIn(0f, 1f)
                        val wAlpha = prog(t, 955f, 995f) * exitAlpha

                        if (wAlpha > 0.005f && wEnd > wStart) {
                            assets.ogSeg.reset()
                            assets.ogMeasure.getSegment(
                                wStart * assets.ogLength,
                                wEnd * assets.ogLength,
                                assets.ogSeg,
                                true
                            )
                            translate(left = 54f, top = 54f) {
                                scale(scaleX = 0.86f, scaleY = 0.86f, pivot = Offset.Zero) {
                                    translate(left = -53f, top = -50f) {
                                        drawPath(
                                            path = assets.ogSeg,
                                            color = accentColor.copy(alpha = wAlpha),
                                            style = Stroke(
                                                width = 6.8f,
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPill(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    color: Color,
    rotationDeg: Float = 0f
) {
    if (color.alpha <= 0.005f || w <= 0.05f || h <= 0.05f) return
    val r = min(w, h) * 0.5f
    rotate(degrees = rotationDeg, pivot = Offset(cx, cy)) {
        drawRoundRect(
            color = color,
            topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
            size = Size(w, h),
            cornerRadius = CornerRadius(r, r)
        )
    }
}

@Composable
private fun NeoCardOpeningOverlay(
    backgroundColor: Color,
    wordmarkColor: Color,
    onPrepareHome: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val assets = remember { LauncherIconAssets() }
    val timeMs = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val animScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)

        if (animScale <= 0f) {
            onPrepareHome()
            onFinished()
            return@LaunchedEffect
        }

        var preparedHome = false
        timeMs.animateTo(
            targetValue = INTRO_DURATION_MS.toFloat(),
            animationSpec = tween(durationMillis = INTRO_DURATION_MS, easing = LinearEasing)
        ) {
            if (!preparedHome && value >= HOME_PREPARE_MS) {
                preparedHome = true
                onPrepareHome()
            }
        }
        if (!preparedHome) onPrepareHome()
        delay(16L)
        onFinished()
    }

    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (timeMs.value < 1480f) {
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
    ) {
        val containerHeightPx = with(density) { maxHeight.toPx() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = timeMs.value

            val backdropAlpha = 1f - EaseInOutCubic.transform(prog(t, 1440f, 1740f))
            if (backdropAlpha > 0.005f) {
                drawRect(color = backgroundColor.copy(alpha = backdropAlpha))
            }

            val pEnter = EaseOutBack.transform(prog(t, 0f, 340f))
            val pLift = EaseOutQuint.transform(prog(t, 940f, 1240f))
            val pExit = EaseInQuart.transform(prog(t, 1380f, 1640f))

            val cardScale = lerpf(0.88f, 1.0f, pEnter) *
                lerpf(1.0f, 0.94f, pLift) *
                lerpf(1.0f, 0.80f, pExit)
            var cardRot = lerpf(-5.0f, 0.0f, EaseOutQuint.transform(prog(t, 0f, 340f)))
            if (t in 640f..1020f) {
                val tilt = if (t < 820f) {
                    EaseInOutCubic.transform(prog(t, 640f, 820f))
                } else {
                    1f - EaseInOutCubic.transform(prog(t, 820f, 1020f))
                }
                cardRot += 2.6f * tilt
            }

            val cardLiftPx = (
                lerpf(10f, 0f, EaseOutQuint.transform(prog(t, 0f, 320f))) +
                    lerpf(0f, -22f, pLift) +
                    lerpf(0f, -28f, pExit)
                ).dp.toPx()
            val cardAlpha = prog(t, 0f, 120f) * (1f - pExit)

            val cx = size.width / 2f
            val cy = size.height / 2f + cardLiftPx

            val auraIn = EaseOutQuint.transform(prog(t, 0f, 480f))
            val auraOut = 1f - EaseInOutCubic.transform(prog(t, 1360f, 1700f))
            val auraAlpha = lerpf(0.22f, 0.52f, auraIn) * auraOut
            if (auraAlpha > 0.005f) {
                val auraScale = (min(size.width, size.height) * lerpf(0.32f, 0.48f, auraIn)) / 100f
                translate(left = cx, top = cy) {
                    scale(scaleX = auraScale, scaleY = auraScale, pivot = Offset.Zero) {
                        drawCircle(
                            brush = assets.unitAuraBrush,
                            radius = 100f,
                            center = Offset.Zero,
                            alpha = auraAlpha
                        )
                    }
                }
            }

            if (cardAlpha > 0.01f) {
                val wave1Dy = lerpf(42f, 0f, EaseOutQuint.transform(prog(t, 110f, 430f)))
                val wave2Dy = lerpf(52f, 0f, EaseOutQuint.transform(prog(t, 170f, 500f)))
                val creatureDy = lerpf(92f, 0f, EaseOutBack.transform(prog(t, 230f, 580f)))

                val eyeWake = EaseOutBack.transform(prog(t, 460f, 620f))
                var eyeScaleY = lerpf(0.06f, 1.0f, eyeWake)
                if (t in 840f..960f) {
                    val bk = prog(t, 840f, 960f)
                    eyeScaleY *= if (bk < 0.5f) {
                        lerpf(1.0f, 0.08f, bk * 2f)
                    } else {
                        lerpf(0.08f, 1.0f, (bk - 0.5f) * 2f)
                    }
                }
                var eyeDx = 0f
                var eyeDy = 0f
                if (t in 640f..1020f) {
                    val look = if (t < 830f) {
                        EaseInOutCubic.transform(prog(t, 640f, 810f))
                    } else {
                        1f - EaseInOutCubic.transform(prog(t, 830f, 1020f))
                    }
                    eyeDx = 4.6f * look
                    eyeDy = -2.2f * look
                }
                val eyeAlpha = prog(t, 440f, 540f)

                val targetCardWidth = min(size.width * 0.38f, 148.dp.toPx())
                val baseScale = targetCardWidth / 136f

                translate(left = cx - 68f, top = cy - 88f) {
                    rotate(degrees = cardRot, pivot = Offset(68f, 88f)) {
                        scale(
                            scaleX = baseScale * cardScale,
                            scaleY = baseScale * cardScale,
                            pivot = Offset(68f, 88f)
                        ) {
                            drawLauncherCard(
                                assets = assets,
                                cardAlpha = cardAlpha,
                                wave1Dy = wave1Dy,
                                wave2Dy = wave2Dy,
                                creatureDy = creatureDy,
                                eyeDx = eyeDx,
                                eyeDy = eyeDy,
                                eyeScaleY = eyeScaleY,
                                eyeAlpha = eyeAlpha
                            )
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "#wallwidgy",
                fontFamily = LocalWallFontFamily.current,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraLight,
                letterSpacing = 2.5.sp,
                color = wordmarkColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        val t = timeMs.value
                        val pWordIn = EaseOutQuint.transform(prog(t, 960f, 1220f))
                        val wordFadeOut = 1f - EaseInOutCubic.transform(prog(t, 1420f, 1680f))

                        alpha = pWordIn * wordFadeOut
                        val centerY = containerHeightPx / 2f + (104f - pWordIn * 8f).dp.toPx()
                        translationY = centerY - size.height / 2f
                    }
            )
        }
    }
}

private fun DrawScope.drawLauncherCard(
    assets: LauncherIconAssets,
    cardAlpha: Float,
    wave1Dy: Float,
    wave2Dy: Float,
    creatureDy: Float,
    eyeDx: Float,
    eyeDy: Float,
    eyeScaleY: Float,
    eyeAlpha: Float
) {
    drawPath(path = assets.rim, color = Color(0xFF48546D), alpha = cardAlpha)
    drawPath(path = assets.body, brush = assets.bezelBrush, alpha = cardAlpha)

    clipPath(path = assets.screenClip) {
        drawPath(path = assets.sky, brush = assets.skyBrush, alpha = cardAlpha)

        translate(top = wave1Dy) {
            drawPath(path = assets.wave1, brush = assets.wave1Brush, alpha = cardAlpha)
        }
        translate(top = wave2Dy) {
            drawPath(path = assets.wave2, brush = assets.wave2Brush, alpha = cardAlpha)
        }
        translate(top = creatureDy) {
            drawPath(path = assets.creature, brush = assets.creatureBrush, alpha = cardAlpha)
        }

        val combinedEyeAlpha = cardAlpha * eyeAlpha
        if (combinedEyeAlpha > 0.01f) {
            translate(left = eyeDx, top = eyeDy + creatureDy) {
                scale(scaleX = 1f, scaleY = eyeScaleY, pivot = Offset(29.5f, 110.0f)) {
                    drawPath(path = assets.eyeL, color = Color(0xFF0F172A), alpha = combinedEyeAlpha)
                    drawPath(path = assets.glintL, color = Color.White, alpha = combinedEyeAlpha)
                }
                scale(scaleX = 1f, scaleY = eyeScaleY, pivot = Offset(51.2f, 111.5f)) {
                    drawPath(path = assets.eyeR, color = Color(0xFF0F172A), alpha = combinedEyeAlpha)
                    drawPath(path = assets.glintR, color = Color.White, alpha = combinedEyeAlpha)
                }
            }
        }
    }
}
