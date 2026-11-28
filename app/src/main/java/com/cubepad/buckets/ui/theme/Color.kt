package com.cubepad.buckets.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * "Buckets" colour theme, built only from the colours in the logo (material-color-utilities, Fidelity variant):
 * - primary   = the logo's vivid blue ring (#2F6BF5)
 * - secondary = a muted version of the logo's royal blue (hue 278)
 * - tertiary  = the logo's deep navy segments (#08088F, hue 283); its container is that navy (#0E10A0)
 * - neutrals  = tinted with the logo blue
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
    secondaryContainer = Color(0xFFC5CCFF),
    onSecondaryContainer = Color(0xFF4E5581),
    tertiary = Color(0xFF474ECD),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF0E10A0),
    onTertiaryContainer = Color(0xFFE0E0FF),
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF191B23),
    surface = Color(0xFFFAF8FF),
    onSurface = Color(0xFF191B23),
    surfaceVariant = Color(0xFFDEE1F6),
    onSurfaceVariant = Color(0xFF424656),
    surfaceTint = Color(0xFF0053DB),
    inverseSurface = Color(0xFF2E3038),
    inverseOnSurface = Color(0xFFF0F0FA),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    outline = Color(0xFF727688),
    outlineVariant = Color(0xFFC2C6D9),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFAF8FF),
    surfaceDim = Color(0xFFD9D9E3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3FD),
    surfaceContainer = Color(0xFFEDEDF7),
    surfaceContainerHigh = Color(0xFFE7E7F2),
    surfaceContainerHighest = Color(0xFFE2E2EC),
)

val BucketsDarkColors = darkColorScheme(
    primary = Color(0xFFB4C5FF),
    onPrimary = Color(0xFF002A78),
    primaryContainer = Color(0xFF2F6BF5),
    onPrimaryContainer = Color(0xFFFFFCFF),
    inversePrimary = Color(0xFF0053DB),
    secondary = Color(0xFFBCC4F6),
    onSecondary = Color(0xFF262D56),
    secondaryContainer = Color(0xFF3F4671),
    onSecondaryContainer = Color(0xFFAEB6E7),
    tertiary = Color(0xFFBFC2FF),
    onTertiary = Color(0xFF0E10A0),
    tertiaryContainer = Color(0xFF1F24A9),
    onTertiaryContainer = Color(0xFFE0E0FF),
    background = Color(0xFF11131A),
    onBackground = Color(0xFFE2E2EC),
    surface = Color(0xFF11131A),
    onSurface = Color(0xFFE2E2EC),
    surfaceVariant = Color(0xFF424656),
    onSurfaceVariant = Color(0xFFC2C6D9),
    surfaceTint = Color(0xFFB4C5FF),
    inverseSurface = Color(0xFFE2E2EC),
    inverseOnSurface = Color(0xFF2E3038),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8C90A2),
    outlineVariant = Color(0xFF424656),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF373941),
    surfaceDim = Color(0xFF11131A),
    surfaceContainerLowest = Color(0xFF0C0E15),
    surfaceContainerLow = Color(0xFF191B23),
    surfaceContainer = Color(0xFF1D1F27),
    surfaceContainerHigh = Color(0xFF282A31),
    surfaceContainerHighest = Color(0xFF33343C),
)

/** Swatch colours for the colour-theme picker: logo blue / logo navy / light blue. */
val BucketsSwatch = listOf(Color(0xFF2F6BF5), Color(0xFF0E10A0), Color(0xFFB4C5FF))
