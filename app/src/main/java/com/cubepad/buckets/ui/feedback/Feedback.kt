package com.cubepad.buckets.ui.feedback

import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * The four feedback strengths of the RN `triggerFeedback`. Haptics use system haptic constants; the
 * separate "Vibration" setting keeps the RN one-shot durations (8 / 10 / 15 / 20 ms).
 */
enum class FeedbackKind(val hapticConstant: Int, val vibrationMs: Long) {
    /** Timer toggle, Save, open rename, switches turned on, theme change, settings rows. */
    Selection(HapticFeedbackConstants.CLOCK_TICK, 8),

    /** Undo. */
    Light(HapticFeedbackConstants.KEYBOARD_TAP, 10),

    /** +1, +2, New Game. */
    Medium(HapticFeedbackConstants.VIRTUAL_KEY, 15),

    /** +3. */
    Heavy(HapticFeedbackConstants.LONG_PRESS, 20),
}

fun interface Feedback {
    fun perform(kind: FeedbackKind)

    companion object {
        val None = Feedback { }
    }
}

val LocalFeedback = staticCompositionLocalOf { Feedback.None }

/** Feedback that respects the Haptics and Vibration toggles (the RN settings list ignored them, B8). */
@Composable
fun rememberFeedback(hapticsEnabled: Boolean, vibrationEnabled: Boolean): Feedback {
    val view = LocalView.current
    val context = LocalContext.current
    val vibrator = remember(context) { context.getSystemService(VibratorManager::class.java)?.defaultVibrator }
    val haptics by rememberUpdatedState(hapticsEnabled)
    val vibration by rememberUpdatedState(vibrationEnabled)
    return remember(view, vibrator) {
        Feedback { kind ->
            if (haptics) view.performHapticFeedback(kind.hapticConstant)
            if (vibration && vibrator?.hasVibrator() == true) {
                vibrator.vibrate(VibrationEffect.createOneShot(kind.vibrationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }
}
