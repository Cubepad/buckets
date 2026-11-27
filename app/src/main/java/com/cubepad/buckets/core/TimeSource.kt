package com.cubepad.buckets.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Wall-clock time, injectable for tests. */
fun interface TimeSource {
    fun nowEpochMs(): Long

    companion object {
        val Wall = TimeSource { System.currentTimeMillis() }
    }
}

/** Date text stored on newly saved games. Uses the device locale (the RN app hard-coded en-US). */
fun interface DateLabelFormatter {
    fun format(epochMs: Long): String

    companion object {
        val DeviceLocale = DateLabelFormatter { epochMs ->
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(Locale.getDefault())
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochMilli(epochMs))
        }
    }
}
