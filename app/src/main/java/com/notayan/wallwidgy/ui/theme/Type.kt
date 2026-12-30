package com.notayan.wallwidgy.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.notayan.wallwidgy.R

val Aspekta = FontFamily(
    Font(R.font.aspekta_vf, FontWeight.Thin),
    Font(R.font.aspekta_vf, FontWeight.Light),
    Font(R.font.aspekta_vf, FontWeight.Normal),
    Font(R.font.aspekta_vf, FontWeight.Medium),
    Font(R.font.aspekta_vf, FontWeight.SemiBold),
    Font(R.font.aspekta_vf, FontWeight.Bold),
    Font(R.font.aspekta_vf, FontWeight.ExtraBold)
)

private val defaultTypography = Typography()

val Typography = Typography(
    displayLarge = defaultTypography.displayLarge.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = defaultTypography.displayMedium.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp
    ),
    displaySmall = defaultTypography.displaySmall.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp
    ),
    headlineLarge = defaultTypography.headlineLarge.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = defaultTypography.headlineMedium.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = defaultTypography.headlineSmall.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = defaultTypography.titleLarge.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = defaultTypography.titleMedium.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = defaultTypography.titleSmall.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = defaultTypography.bodyLarge.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = defaultTypography.bodyMedium.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = defaultTypography.bodySmall.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = defaultTypography.labelLarge.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = defaultTypography.labelMedium.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = defaultTypography.labelSmall.copy(
        fontFamily = Aspekta,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private fun Typography.withFontFamily(family: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family)
)

fun wallTypography(useSystemFont: Boolean): Typography =
    if (useSystemFont) Typography.withFontFamily(FontFamily.Default) else Typography

val TextStyle.tabular: TextStyle
    get() = copy(fontFeatureSettings = "tnum")
