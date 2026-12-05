package com.igoroliveiradev.consumo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.igoroliveiradev.consumo.R

/** Inter 400/500/600/700 (`res/font`). */
val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val Base = Typography()

private fun TextStyle.inter(weight: FontWeight) =
    copy(fontFamily = InterFontFamily, fontWeight = weight)

/** Mesmo mapeamento de pesos do `fontConfig` do original. */
val ConsumoTypography = Typography(
    displayLarge = Base.displayLarge.inter(FontWeight.Bold),
    displayMedium = Base.displayMedium.inter(FontWeight.Bold),
    displaySmall = Base.displaySmall.inter(FontWeight.SemiBold),
    headlineLarge = Base.headlineLarge.inter(FontWeight.Bold),
    headlineMedium = Base.headlineMedium.inter(FontWeight.SemiBold),
    headlineSmall = Base.headlineSmall.inter(FontWeight.SemiBold),
    titleLarge = Base.titleLarge.inter(FontWeight.SemiBold),
    titleMedium = Base.titleMedium.inter(FontWeight.Medium),
    titleSmall = Base.titleSmall.inter(FontWeight.Medium),
    labelLarge = Base.labelLarge.inter(FontWeight.SemiBold),
    labelMedium = Base.labelMedium.inter(FontWeight.Medium),
    labelSmall = Base.labelSmall.inter(FontWeight.Medium),
    bodyLarge = Base.bodyLarge.inter(FontWeight.Normal),
    bodyMedium = Base.bodyMedium.inter(FontWeight.Normal),
    bodySmall = Base.bodySmall.inter(FontWeight.Normal),
)
