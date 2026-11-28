package com.cubepad.buckets.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material 3 window width classes (compact / medium / expanded / large). */
enum class WidthClass {
    Compact,
    Medium,
    Expanded,
    Large,
    ;

    companion object {
        fun of(width: Dp): WidthClass = when {
            width < 600.dp -> Compact
            width < 840.dp -> Medium
            width < 1200.dp -> Expanded
            else -> Large
        }
    }
}

/** Width class of the current window (follows split screen, freeform windows and folding). */
@Composable
fun rememberWindowWidthClass(): WidthClass {
    val widthPx = LocalWindowInfo.current.containerSize.width
    val width = with(LocalDensity.current) { widthPx.toDp() }
    return WidthClass.of(width)
}
