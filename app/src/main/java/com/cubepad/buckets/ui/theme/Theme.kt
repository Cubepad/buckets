package com.cubepad.buckets.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.cubepad.buckets.data.settings.ThemeMode

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

/**
 * Material 3 Expressive theme: the Buckets scheme generated from the logo, or Material You colours from the
 * wallpaper ([dynamicColor]); the expressive spring motion scheme; Space Grotesk. Switching light/dark or colour
 * theme cross-fades every colour role instead of snapping.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BucketsTheme(
    themeMode: ThemeMode = ThemeMode.System,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = themeMode.isDark()
    val target = if (dynamicColor) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (darkTheme) BucketsDarkColors else BucketsLightColors
    }
    MaterialExpressiveTheme(
        colorScheme = animateColorScheme(target),
        motionScheme = MotionScheme.expressive(),
        typography = BucketsTypography,
        content = content,
    )
}

private val ThemeFade: AnimationSpec<Color> = tween(durationMillis = 450)

@Composable
private fun Color.animated(label: String): Color = animateColorAsState(this, ThemeFade, label = label).value

/** Every colour role animated, so theme switches are a smooth cross-fade. */
@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = target.primary.animated("primary"),
    onPrimary = target.onPrimary.animated("onPrimary"),
    primaryContainer = target.primaryContainer.animated("primaryContainer"),
    onPrimaryContainer = target.onPrimaryContainer.animated("onPrimaryContainer"),
    inversePrimary = target.inversePrimary.animated("inversePrimary"),
    secondary = target.secondary.animated("secondary"),
    onSecondary = target.onSecondary.animated("onSecondary"),
    secondaryContainer = target.secondaryContainer.animated("secondaryContainer"),
    onSecondaryContainer = target.onSecondaryContainer.animated("onSecondaryContainer"),
    tertiary = target.tertiary.animated("tertiary"),
    onTertiary = target.onTertiary.animated("onTertiary"),
    tertiaryContainer = target.tertiaryContainer.animated("tertiaryContainer"),
    onTertiaryContainer = target.onTertiaryContainer.animated("onTertiaryContainer"),
    background = target.background.animated("background"),
    onBackground = target.onBackground.animated("onBackground"),
    surface = target.surface.animated("surface"),
    onSurface = target.onSurface.animated("onSurface"),
    surfaceVariant = target.surfaceVariant.animated("surfaceVariant"),
    onSurfaceVariant = target.onSurfaceVariant.animated("onSurfaceVariant"),
    surfaceTint = target.surfaceTint.animated("surfaceTint"),
    inverseSurface = target.inverseSurface.animated("inverseSurface"),
    inverseOnSurface = target.inverseOnSurface.animated("inverseOnSurface"),
    error = target.error.animated("error"),
    onError = target.onError.animated("onError"),
    errorContainer = target.errorContainer.animated("errorContainer"),
    onErrorContainer = target.onErrorContainer.animated("onErrorContainer"),
    outline = target.outline.animated("outline"),
    outlineVariant = target.outlineVariant.animated("outlineVariant"),
    scrim = target.scrim.animated("scrim"),
    surfaceBright = target.surfaceBright.animated("surfaceBright"),
    surfaceDim = target.surfaceDim.animated("surfaceDim"),
    surfaceContainerLowest = target.surfaceContainerLowest.animated("surfaceContainerLowest"),
    surfaceContainerLow = target.surfaceContainerLow.animated("surfaceContainerLow"),
    surfaceContainer = target.surfaceContainer.animated("surfaceContainer"),
    surfaceContainerHigh = target.surfaceContainerHigh.animated("surfaceContainerHigh"),
    surfaceContainerHighest = target.surfaceContainerHighest.animated("surfaceContainerHighest"),
)
