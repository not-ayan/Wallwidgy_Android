package com.notayan.wallwidgy.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import kotlin.math.max
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat

import com.notayan.wallwidgy.ui.components.ProvideWallFeedback

@Immutable
data class WallTokens(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val control: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val borderStrong: Color,
    val accent: Color,
    val onAccent: Color,
    val highContrastCta: Color,
    val onHighContrastCta: Color,
    val danger: Color,
    val frostedGlass: Boolean = false
)

private val DefaultDarkTokens = WallTokens(
    isDark = true,
    bg = WallBg,
    card = WallSurfaceElevated,
    control = WallSurface,
    textPrimary = WallText,
    textSecondary = WallTextSecondary,
    border = WallBorder,
    borderStrong = Color(0x26FFFFFF),
    accent = WallPrimary,
    onAccent = WallOnPrimary,
    highContrastCta = Color(0xFFF3F4EE),
    onHighContrastCta = Color(0xFF10120E),
    danger = Color(0xFFE57373)
)

private val DefaultLightTokens = WallTokens(
    isDark = false,
    bg = WallBgLight,
    card = WallSurfaceElevatedLight,
    control = WallSurfaceLight,
    textPrimary = WallTextLight,
    textSecondary = WallTextSecondaryLight,
    border = WallBorderLight,
    borderStrong = Color(0x24000000),
    accent = WallPrimaryLight,
    onAccent = WallOnPrimaryLight,
    highContrastCta = Color(0xFF141612),
    onHighContrastCta = Color(0xFFFAF9F6),
    danger = Color(0xFFC62828)
)

val LocalWallTokens = staticCompositionLocalOf { DefaultDarkTokens }

object WallTheme {
    val tokens: WallTokens
        @Composable get() = LocalWallTokens.current
}

private val DefaultDarkColorScheme = darkColorScheme(
    primary = WallPrimary,
    onPrimary = WallOnPrimary,
    primaryContainer = WallAccent,
    onPrimaryContainer = WallText,
    secondary = WallAccent,
    onSecondary = WallText,
    secondaryContainer = WallSurface,
    onSecondaryContainer = WallText,
    tertiary = WallPrimary,
    onTertiary = WallOnPrimary,
    background = WallBg,
    onBackground = WallText,
    surface = WallSurfaceElevated,
    onSurface = WallText,
    surfaceVariant = WallSurface,
    onSurfaceVariant = WallTextSecondary,
    outline = WallBorder,
    outlineVariant = WallOutlineSubtle
)

private val DefaultLightColorScheme = lightColorScheme(
    primary = WallPrimaryLight,
    onPrimary = WallOnPrimaryLight,
    primaryContainer = Color(0xFFDCE7D4),
    onPrimaryContainer = WallTextLight,
    secondary = WallAccentLight,
    onSecondary = WallOnPrimaryLight,
    secondaryContainer = WallSurfaceLight,
    onSecondaryContainer = WallTextLight,
    tertiary = WallPrimaryLight,
    onTertiary = WallOnPrimaryLight,
    background = WallBgLight,
    onBackground = WallTextLight,
    surface = WallSurfaceElevatedLight,
    onSurface = WallTextLight,
    surfaceVariant = WallSurfaceLight,
    onSurfaceVariant = WallTextSecondaryLight,
    outline = WallBorderLight,
    outlineVariant = WallOutlineSubtleLight
)

private fun customSchemeFromSeed(seedColor: Int, darkTheme: Boolean): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seedColor, hsl)
    val hue = hsl[0]
    val sat = hsl[1].coerceIn(0.18f, 0.72f)

    return if (darkTheme) {
        val primary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat, 0.74f)))
        val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF121410) else Color(0xFFF6F7F4)
        val container = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat * 0.65f, 0.22f)))
        DefaultDarkColorScheme.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = container,
            onPrimaryContainer = WallText,
            secondary = primary,
            tertiary = primary
        )
    } else {
        val primary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat, 0.36f)))
        val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF121410) else Color(0xFFFAF9F6)
        val container = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat * 0.55f, 0.88f)))
        DefaultLightColorScheme.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = container,
            onPrimaryContainer = WallTextLight,
            secondary = primary,
            tertiary = primary
        )
    }
}

val LocalWallFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

private fun boostedGlassAccent(color: Color, dark: Boolean): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    val saturation = max(hsl[1], 0.45f).coerceAtMost(0.95f)
    val lightness = if (dark) hsl[2].coerceIn(0.62f, 0.78f) else hsl[2].coerceIn(0.30f, 0.42f)
    return Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], saturation, lightness)))
}

internal fun WallTokens.asGlass(accentSource: Color): WallTokens {
    val dark = isDark
    val seed = boostedGlassAccent(accentSource, dark)
    val ink = if (dark) Color(0xFFF3F5F8) else Color(0xFF20242B)
    val baseCard = if (dark) Color(0xFF191B20) else Color(0xFFF7F8FA)
    val baseControl = if (dark) Color(0xFF282B31) else Color(0xFFF0F2F6)
    val blend = 0.14f
    return copy(
        frostedGlass = true,
        bg = lerp(if (dark) Color(0xFF111217) else Color(0xFFF1F3F7), seed, blend * 0.5f),
        card = lerp(baseCard, seed, blend),
        control = lerp(baseControl, seed, blend),
        textPrimary = ink,
        textSecondary = if (dark) Color(0xFFD0D3DA) else Color(0xFF474A50),
        border = ink.copy(alpha = 0.11f),
        borderStrong = ink.copy(alpha = 0.21f),
        accent = seed,
        onAccent = if (dark) Color(0xFF111217) else Color.White,
        highContrastCta = seed,
        onHighContrastCta = if (dark) Color(0xFF111217) else Color.White
    )
}

@Composable
fun WallwidgyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    monetEnabled: Boolean = true,
    customAccentColor: Int? = null,
    glassEnabled: Boolean = false,
    useSystemFont: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val rawColorScheme = remember(darkTheme, monetEnabled, customAccentColor, context) {
        when {
            monetEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            customAccentColor != null -> customSchemeFromSeed(customAccentColor, darkTheme)
            else -> if (darkTheme) DefaultDarkColorScheme else DefaultLightColorScheme
        }
    }

    val tokens = remember(rawColorScheme, darkTheme, glassEnabled) {
        val defaults = (if (darkTheme) DefaultDarkTokens else DefaultLightTokens).copy(
            accent = rawColorScheme.primary,
            onAccent = rawColorScheme.onPrimary
        )
        if (glassEnabled) defaults.asGlass(rawColorScheme.primary) else defaults
    }
    val typography = remember(useSystemFont) { wallTypography(useSystemFont) }
    val fontFamily = if (useSystemFont) FontFamily.Default else Aspekta
    val colorScheme = remember(rawColorScheme, tokens) {
        rawColorScheme.copy(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            background = tokens.bg,
            onBackground = tokens.textPrimary,
            surface = tokens.card,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.control,
            onSurfaceVariant = tokens.textSecondary,
            outline = if (tokens.frostedGlass) tokens.borderStrong else tokens.border,
            outlineVariant = if (tokens.frostedGlass) tokens.border else if (darkTheme) {
                WallOutlineSubtle
            } else {
                WallOutlineSubtleLight
            }
        ).let { scheme ->
            if (!tokens.frostedGlass) scheme else scheme.copy(
                secondary = tokens.accent,
                onSecondary = tokens.onAccent,
                tertiary = tokens.accent,
                onTertiary = tokens.onAccent,
                primaryContainer = tokens.control,
                onPrimaryContainer = tokens.textPrimary,
                secondaryContainer = tokens.control,
                onSecondaryContainer = tokens.textPrimary,
                tertiaryContainer = tokens.control,
                onTertiaryContainer = tokens.textPrimary,
                surfaceContainerLowest = tokens.card,
                surfaceContainerLow = tokens.card,
                surfaceContainer = tokens.card,
                surfaceContainerHigh = tokens.control,
                surfaceContainerHighest = tokens.control,
                surfaceTint = tokens.accent
            )
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(view, darkTheme) {
            val activity = view.context as? Activity
            if (activity != null) {
                val window = activity.window
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalWallTokens provides tokens,
        LocalWallFontFamily provides fontFamily
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = { ProvideWallFeedback(content) }
        )
    }
}
