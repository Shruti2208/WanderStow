package com.shruti.wanderstow.ui.theme

import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.shruti.wanderstow.R

private val LibreBaskerville = FontFamily(
    variableFont(R.font.libre_baskerville, FontWeight.Normal),
    variableFont(R.font.libre_baskerville, FontWeight.Bold),
)

private val Manrope = FontFamily(
    variableFont(R.font.manrope, FontWeight.Normal),
    variableFont(R.font.manrope, FontWeight.Medium),
    variableFont(R.font.manrope, FontWeight.SemiBold),
)

private val MaterialTypography = Typography()

internal val WanderStowTypography = Typography(
    displayLarge = MaterialTypography.displayLarge.copy(fontFamily = LibreBaskerville),
    displayMedium = MaterialTypography.displayMedium.copy(fontFamily = LibreBaskerville),
    displaySmall = MaterialTypography.displaySmall.copy(fontFamily = LibreBaskerville),
    headlineLarge = MaterialTypography.headlineLarge.copy(fontFamily = LibreBaskerville),
    headlineMedium = MaterialTypography.headlineMedium.copy(fontFamily = LibreBaskerville),
    headlineSmall = MaterialTypography.headlineSmall.copy(fontFamily = LibreBaskerville),
    titleLarge = MaterialTypography.titleLarge.copy(
        fontFamily = LibreBaskerville,
        fontWeight = FontWeight.Bold,
    ),
    titleMedium = MaterialTypography.titleMedium.copy(fontFamily = Manrope),
    titleSmall = MaterialTypography.titleSmall.copy(fontFamily = Manrope),
    bodyLarge = MaterialTypography.bodyLarge.copy(fontFamily = Manrope),
    bodyMedium = MaterialTypography.bodyMedium.copy(fontFamily = Manrope),
    bodySmall = MaterialTypography.bodySmall.copy(fontFamily = Manrope),
    labelLarge = MaterialTypography.labelLarge.copy(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = MaterialTypography.labelMedium.copy(fontFamily = Manrope),
    labelSmall = MaterialTypography.labelSmall.copy(fontFamily = Manrope),
)

@OptIn(ExperimentalTextApi::class)
private fun variableFont(@FontRes id: Int, weight: FontWeight): Font = Font(
    resId = id,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)
