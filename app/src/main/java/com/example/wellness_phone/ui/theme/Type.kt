package com.example.wellness_phone.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.example.wellness_phone.R

private val defaults = Typography()

// Nunito (SIL OFL, licence in docs/fonts) is a soft rounded face, used for headings only; body text stays the system font.
// It is a variable font, so the weight is set as a variation; without it Android draws the file's default weight.
@OptIn(ExperimentalTextApi::class)
private val HeadingFamily = FontFamily(
    Font(
        R.font.nunito,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.SemiBold.weight)),
    ),
)

private fun TextStyle.asHeading(): TextStyle = copy(fontFamily = HeadingFamily, fontWeight = FontWeight.SemiBold)

val Typography = Typography(
    displaySmall = defaults.displaySmall.asHeading(),
    headlineLarge = defaults.headlineLarge.asHeading(),
    headlineMedium = defaults.headlineMedium.asHeading(),
    headlineSmall = defaults.headlineSmall.asHeading(),
    titleLarge = defaults.titleLarge.asHeading(),
)
