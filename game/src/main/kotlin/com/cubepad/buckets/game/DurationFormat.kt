package com.cubepad.buckets.game

/** `formatTime` / `formatElapsedTime` from the RN app: zero-padded "MM:SS", minutes never roll over into hours. */
object DurationFormat {
    fun format(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }

    /** The log sheet shows "00:00" when a legacy entry has no elapsed time. */
    fun formatOrZero(totalSeconds: Int?): String = format(totalSeconds ?: 0)
}
