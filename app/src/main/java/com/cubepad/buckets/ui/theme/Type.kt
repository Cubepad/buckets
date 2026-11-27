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
 * The full M3 Expressive type scale in Space Grotesk: baseline roles plus the emphasized roles used for
 * scores, the game clock and headlines. Screens use these roles only, never one-off font sizes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    displayLargeEmphasized = base.displayLargeEmphasized.grotesk(FontWeight.Bold),
    displayMediumEmphasized = base.displayMediumEmphasized.grotesk(FontWeight.Bold),
    displaySmallEmphasized = base.displaySmallEmphasized.grotesk(FontWeight.Bold),
    headlineLargeEmphasized = base.headlineLargeEmphasized.grotesk(FontWeight.SemiBold),
    headlineMediumEmphasized = base.headlineMediumEmphasized.grotesk(FontWeight.SemiBold),
    headlineSmallEmphasized = base.headlineSmallEmphasized.grotesk(FontWeight.SemiBold),
    titleLargeEmphasized = base.titleLargeEmphasized.grotesk(FontWeight.SemiBold),
    titleMediumEmphasized = base.titleMediumEmphasized.grotesk(FontWeight.Bold),
    titleSmallEmphasized = base.titleSmallEmphasized.grotesk(FontWeight.Bold),
    bodyLargeEmphasized = base.bodyLargeEmphasized.grotesk(FontWeight.Medium),
    bodyMediumEmphasized = base.bodyMediumEmphasized.grotesk(FontWeight.Medium),
    bodySmallEmphasized = base.bodySmallEmphasized.grotesk(FontWeight.Medium),
    labelLargeEmphasized = base.labelLargeEmphasized.grotesk(FontWeight.SemiBold),
    labelMediumEmphasized = base.labelMediumEmphasized.grotesk(FontWeight.SemiBold),
    labelSmallEmphasized = base.labelSmallEmphasized.grotesk(FontWeight.SemiBold),
)
