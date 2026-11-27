package com.cubepad.buckets.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.cubepad.buckets.R

/** Space Grotesk, bundled from the RN app's @expo-google-fonts package (OFL). */
val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)

private val base = Typography()

private fun TextStyle.grotesk(weight: FontWeight) = copy(fontFamily = SpaceGrotesk, fontWeight = weight)

/**
 * Same type scale as the RN app's `typography` object: M3 baseline sizes, Space Grotesk, weight 400
 * everywhere except titleMedium/titleSmall and labels (500).
 */
val BucketsTypography = Typography(
    displayLarge = base.displayLarge.grotesk(FontWeight.Normal),
    displayMedium = base.displayMedium.grotesk(FontWeight.Normal),
    displaySmall = base.displaySmall.grotesk(FontWeight.Normal),
    headlineLarge = base.headlineLarge.grotesk(FontWeight.Normal),
    headlineMedium = base.headlineMedium.grotesk(FontWeight.Normal),
    headlineSmall = base.headlineSmall.grotesk(FontWeight.Normal),
    titleLarge = base.titleLarge.grotesk(FontWeight.Normal),
    titleMedium = base.titleMedium.grotesk(FontWeight.Medium),
    titleSmall = base.titleSmall.grotesk(FontWeight.Medium),
    bodyLarge = base.bodyLarge.grotesk(FontWeight.Normal),
    bodyMedium = base.bodyMedium.grotesk(FontWeight.Normal),
    bodySmall = base.bodySmall.grotesk(FontWeight.Normal),
    labelLarge = base.labelLarge.grotesk(FontWeight.Medium),
    labelMedium = base.labelMedium.grotesk(FontWeight.Medium),
    labelSmall = base.labelSmall.grotesk(FontWeight.Medium),
)
