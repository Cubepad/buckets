package com.cubepad.buckets.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * "Buckets" colour theme, built only from the colours in the logo (material-color-utilities, Fidelity variant):
 * - primary   = the logo's vivid blue ring (#2F6BF5)
 * - secondary = a muted version of the logo's royal blue (hue 278)
 * - tertiary  = the logo's deep navy segments (#08088F, hue 283); its container is that navy (#0E10A0)
 * - neutrals  = not grey: dark surfaces are a deep navy ladder taken from the logo's navy, light surfaces are tinted
 *   with the logo blue, and text is a deep navy instead of near-black
 * Team A uses the blue, Team B the navy, mirroring the logo's own contrast. The other option is "Wallpaper"
 * (Material You dynamic colour).
 */

val BucketsLightColors = lightColorScheme(
    primary = Color(0xFF0051D6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2F6BF5),
    onPrimaryContainer = Color(0xFFFFFCFF),
    inversePrimary = Color(0xFFB4C5FF),
    secondary = Color(0xFF545C88),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3D9FF),
    onSecondaryContainer = Color(0xFF1B2266),
    tertiary = Color(0xFF474ECD),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF0E10A0),
    onTertiaryContainer = Color(0xFFE0E0FF),
    background = Color(0xFFF7F8FF),
    onBackground = Color(0xFF0B0F33),
    surface = Color(0xFFF7F8FF),
    onSurface = Color(0xFF0B0F33),
    surfaceVariant = Color(0xFFDDE1FA),
    onSurfaceVariant = Color(0xFF3F4570),
    surfaceTint = Color(0xFF0053DB),
    inverseSurface = Color(0xFF151A45),
    inverseOnSurface = Color(0xFFEEF0FF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    outline = Color(0xFF6E749E),
    outlineVariant = Color(0xFFC0C6EC),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF7F8FF),
    surfaceDim = Color(0xFFD5DAF5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F2FF),
    surfaceContainer = Color(0xFFE9ECFF),
    surfaceContainerHigh = Color(0xFFE2E6FD),
    surfaceContainerHighest = Color(0xFFDBE0FA),
)

val BucketsDarkColors = darkColorScheme(
    primary = Color(0xFFB4C5FF),
    onPrimary = Color(0xFF002A78),
    primaryContainer = Color(0xFF2F6BF5),
    onPrimaryContainer = Color(0xFFFFFCFF),
    inversePrimary = Color(0xFF0053DB),
    secondary = Color(0xFFBCC4F6),
    onSecondary = Color(0xFF262D56),
    secondaryContainer = Color(0xFF2A3172),
    onSecondaryContainer = Color(0xFFD5DAFF),
    tertiary = Color(0xFFBFC2FF),
    onTertiary = Color(0xFF0E10A0),
    tertiaryContainer = Color(0xFF2328B4),
    onTertiaryContainer = Color(0xFFE6E6FF),
    background = Color(0xFF080B26),
    onBackground = Color(0xFFE4E6FF),
    surface = Color(0xFF080B26),
    onSurface = Color(0xFFE4E6FF),
    surfaceVariant = Color(0xFF262C58),
    onSurfaceVariant = Color(0xFFC1C6EC),
    surfaceTint = Color(0xFFB4C5FF),
    inverseSurface = Color(0xFFE4E6FF),
    inverseOnSurface = Color(0xFF151A45),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8A90BF),
    outlineVariant = Color(0xFF353B6B),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2B3163),
    surfaceDim = Color(0xFF080B26),
    surfaceContainerLowest = Color(0xFF04061A),
    surfaceContainerLow = Color(0xFF0D1131),
    surfaceContainer = Color(0xFF121739),
    surfaceContainerHigh = Color(0xFF191E45),
    surfaceContainerHighest = Color(0xFF20264F),
)

/** Swatch colours for the colour-theme picker: logo blue / logo navy / light blue. */
val BucketsSwatch = listOf(Color(0xFF2F6BF5), Color(0xFF0E10A0), Color(0xFFB4C5FF))
