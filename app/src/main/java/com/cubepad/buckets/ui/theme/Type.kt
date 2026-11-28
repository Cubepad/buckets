package com.cubepad.buckets.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.cubepad.buckets.R

/** Space Grotesk, the brand typeface carried over from the RN app (OFL). */
val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)

private val base = Typography()

private fun TextStyle.grotesk(weight: FontWeight) = copy(fontFamily = SpaceGrotesk, fontWeight = weight)

/**
 * The full M3 Expressive type scale in Space Grotesk, with a deliberate weight hierarchy:
 * - Display: regular (large numbers read best light); emphasized = bold (scores, the game clock).
 * - Headline: medium; emphasized = bold (screen and hero titles).
 * - Title: semibold for list/card titles, medium for the small title; emphasized = bold.
 * - Body: regular; emphasized = medium.
 * - Label: medium (buttons, chips, captions); emphasized = semibold/bold (section headers, highlights).
 * Screens use these roles only, never one-off font sizes or weights.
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
    titleSmall = base.titleSmall.grotesk(FontWeight.Medium),
    bodyLarge = base.bodyLarge.grotesk(FontWeight.Normal),
    bodyMedium = base.bodyMedium.grotesk(FontWeight.Normal),
    bodySmall = base.bodySmall.grotesk(FontWeight.Normal),
    labelLarge = base.labelLarge.grotesk(FontWeight.Medium),
    labelMedium = base.labelMedium.grotesk(FontWeight.Medium),
    labelSmall = base.labelSmall.grotesk(FontWeight.Medium),
    displayLargeEmphasized = base.displayLargeEmphasized.grotesk(FontWeight.Bold),
    displayMediumEmphasized = base.displayMediumEmphasized.grotesk(FontWeight.Bold),
    displaySmallEmphasized = base.displaySmallEmphasized.grotesk(FontWeight.Bold),
    headlineLargeEmphasized = base.headlineLargeEmphasized.grotesk(FontWeight.Bold),
    headlineMediumEmphasized = base.headlineMediumEmphasized.grotesk(FontWeight.Bold),
    headlineSmallEmphasized = base.headlineSmallEmphasized.grotesk(FontWeight.Bold),
    titleLargeEmphasized = base.titleLargeEmphasized.grotesk(FontWeight.Bold),
    titleMediumEmphasized = base.titleMediumEmphasized.grotesk(FontWeight.Bold),
    titleSmallEmphasized = base.titleSmallEmphasized.grotesk(FontWeight.SemiBold),
    bodyLargeEmphasized = base.bodyLargeEmphasized.grotesk(FontWeight.Medium),
    bodyMediumEmphasized = base.bodyMediumEmphasized.grotesk(FontWeight.Medium),
    bodySmallEmphasized = base.bodySmallEmphasized.grotesk(FontWeight.Medium),
    labelLargeEmphasized = base.labelLargeEmphasized.grotesk(FontWeight.SemiBold),
    labelMediumEmphasized = base.labelMediumEmphasized.grotesk(FontWeight.SemiBold),
    labelSmallEmphasized = base.labelSmallEmphasized.grotesk(FontWeight.Bold),
)
