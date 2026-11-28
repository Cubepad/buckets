package com.cubepad.buckets.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * "Buckets" brand scheme (the default colour theme). Generated with material-color-utilities' Fidelity scheme from
 * the logo's blue (#2F6BF5), so the primary colour stays as vivid as the logo instead of being muted. The generated
 * tertiary is a basketball orange, which Team B uses. The other option is "Wallpaper" (Material You dynamic colour).
 */

val BucketsLightColors = lightColorScheme(
    primary = Color(0xFF0051D6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2F6BF5),
    onPrimaryContainer = Color(0xFFFFFCFF),
    inversePrimary = Color(0xFFB4C5FF),
    secondary = Color(0xFF495C96),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFA9BCFD),
    onSecondaryContainer = Color(0xFF374A83),
    tertiary = Color(0xFF9F3E00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC74F00),
    onTertiaryContainer = Color(0xFFFFFCFF),
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF191B23),
    surface = Color(0xFFFAF8FF),
    onSurface = Color(0xFF191B23),
    surfaceVariant = Color(0xFFDFE1F4),
    onSurfaceVariant = Color(0xFF434655),
    surfaceTint = Color(0xFF0053DB),
    inverseSurface = Color(0xFF2E3039),
    inverseOnSurface = Color(0xFFF0F0FC),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    outline = Color(0xFF737686),
    outlineVariant = Color(0xFFC3C6D7),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFAF8FF),
    surfaceDim = Color(0xFFD9D9E5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3FF),
    surfaceContainer = Color(0xFFEDEDF9),
    surfaceContainerHigh = Color(0xFFE7E7F3),
    surfaceContainerHighest = Color(0xFFE1E2ED),
)

val BucketsDarkColors = darkColorScheme(
    primary = Color(0xFFB4C5FF),
    onPrimary = Color(0xFF002A78),
    primaryContainer = Color(0xFF2F6BF5),
    onPrimaryContainer = Color(0xFFFFFCFF),
    inversePrimary = Color(0xFF0053DB),
    secondary = Color(0xFFB4C5FF),
    onSecondary = Color(0xFF172D65),
    secondaryContainer = Color(0xFF30447D),
    onSecondaryContainer = Color(0xFFA0B3F3),
    tertiary = Color(0xFFFFB595),
    onTertiary = Color(0xFF571E00),
    tertiaryContainer = Color(0xFFC74F00),
    onTertiaryContainer = Color(0xFFFFFCFF),
    background = Color(0xFF11131B),
    onBackground = Color(0xFFE1E2ED),
    surface = Color(0xFF11131B),
    onSurface = Color(0xFFE1E2ED),
    surfaceVariant = Color(0xFF434655),
    onSurfaceVariant = Color(0xFFC3C6D7),
    surfaceTint = Color(0xFFB4C5FF),
    inverseSurface = Color(0xFFE1E2ED),
    inverseOnSurface = Color(0xFF2E3039),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8D90A1),
    outlineVariant = Color(0xFF434655),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF373942),
    surfaceDim = Color(0xFF11131B),
    surfaceContainerLowest = Color(0xFF0C0E16),
    surfaceContainerLow = Color(0xFF191B23),
    surfaceContainer = Color(0xFF1D1F28),
    surfaceContainerHigh = Color(0xFF282A32),
    surfaceContainerHighest = Color(0xFF32343D),
)

/** Swatch colours for the colour-theme picker (logo blue / navy / basketball orange). */
val BucketsSwatch = listOf(Color(0xFF2F6BF5), Color(0xFF11131B), Color(0xFFC74F00))
