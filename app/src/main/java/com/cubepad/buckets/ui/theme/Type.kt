package com.cubepad.buckets.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.cubepad.buckets.R

/** Space Grotesk, the brand typeface carried over from the RN app (OFL). Used for display, headline and title roles. */
val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)

/**
 * DM Sans (OFL, variable font with weight and optical-size axes), the neutral partner to Space Grotesk for body text,
 * small titles and labels. Optical size 14 is the font's text setting.
 */
private fun dmSans(weight: FontWeight) = Font(
    R.font.dm_sans,
    weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", 14f),
    ),
)

val DmSans = FontFamily(
    dmSans(FontWeight.Normal),
    dmSans(FontWeight.Medium),
    dmSans(FontWeight.SemiBold),
    dmSans(FontWeight.Bold),
)

private val base = Typography()

private fun TextStyle.grotesk(weight: FontWeight) = copy(fontFamily = SpaceGrotesk, fontWeight = weight)
private fun TextStyle.sans(weight: FontWeight) = copy(fontFamily = DmSans, fontWeight = weight)

/**
 * The full M3 Expressive type scale with two typefaces:
 * - Space Grotesk (character) for display, headline, and large/medium titles: scores, the clock, screen and card titles.
 * - DM Sans (calm, very readable) for small titles, body text and labels: descriptions, buttons, chips, captions.
 * Weight hierarchy: display regular (emphasized bold); headline medium (bold); title semibold (bold); body regular
 * (medium); label medium (semibold). Screens use these roles only, never one-off font sizes or weights.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val BucketsTypography = Typography(
    displayLarge = base.displayLarge.grotesk(FontWeight.Normal),
    displayMedium = base.displayMedium.grotesk(FontWeight.Normal),
    displaySmall = base.displaySmall.grotesk(FontWeight.Normal),
    headlineLarge = base.headlineLarge.grotesk(FontWeight.Medium),
    headlineMedium = base.headlineMedium.grotesk(FontWeight.Medium),
    headlineSmall = base.headlineSmall.grotesk(FontWeight.Medium),
    titleLarge = base.titleLarge.grotesk(FontWeight.SemiBold),
    titleMedium = base.titleMedium.grotesk(FontWeight.SemiBold),
    titleSmall = base.titleSmall.sans(FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.sans(FontWeight.Normal),
    bodyMedium = base.bodyMedium.sans(FontWeight.Normal),
    bodySmall = base.bodySmall.sans(FontWeight.Normal),
    labelLarge = base.labelLarge.sans(FontWeight.Medium),
    labelMedium = base.labelMedium.sans(FontWeight.Medium),
    labelSmall = base.labelSmall.sans(FontWeight.Medium),
    displayLargeEmphasized = base.displayLargeEmphasized.grotesk(FontWeight.Bold),
    displayMediumEmphasized = base.displayMediumEmphasized.grotesk(FontWeight.Bold),
    displaySmallEmphasized = base.displaySmallEmphasized.grotesk(FontWeight.Bold),
    headlineLargeEmphasized = base.headlineLargeEmphasized.grotesk(FontWeight.Bold),
    headlineMediumEmphasized = base.headlineMediumEmphasized.grotesk(FontWeight.Bold),
    headlineSmallEmphasized = base.headlineSmallEmphasized.grotesk(FontWeight.Bold),
    titleLargeEmphasized = base.titleLargeEmphasized.grotesk(FontWeight.Bold),
    titleMediumEmphasized = base.titleMediumEmphasized.grotesk(FontWeight.Bold),
    titleSmallEmphasized = base.titleSmallEmphasized.sans(FontWeight.Bold),
    bodyLargeEmphasized = base.bodyLargeEmphasized.sans(FontWeight.Medium),
    bodyMediumEmphasized = base.bodyMediumEmphasized.sans(FontWeight.Medium),
    bodySmallEmphasized = base.bodySmallEmphasized.sans(FontWeight.Medium),
    labelLargeEmphasized = base.labelLargeEmphasized.sans(FontWeight.SemiBold),
    labelMediumEmphasized = base.labelMediumEmphasized.sans(FontWeight.SemiBold),
    labelSmallEmphasized = base.labelSmallEmphasized.sans(FontWeight.Bold),
)
