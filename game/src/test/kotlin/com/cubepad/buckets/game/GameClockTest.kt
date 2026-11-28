package com.cubepad.buckets.game

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GameClockTest {

    @Test
    fun `paused clock does not advance`() {
        val clock = GameClock(accumulatedMs = 3_000)
        assertThat(clock.elapsedSeconds(1_000)).isEqualTo(3)
        assertThat(clock.elapsedSeconds(999_999)).isEqualTo(3)
    }

    @Test
    fun `running clock counts whole elapsed seconds`() {
        val clock = GameClock().start(10_000)
        assertThat(clock.elapsedSeconds(10_999)).isEqualTo(0)
        assertThat(clock.elapsedSeconds(11_000)).isEqualTo(1)
        assertThat(clock.elapsedSeconds(10_000 + 125_400)).isEqualTo(125)
    }

    @Test
    fun `pause keeps accumulated time and resume continues from it`() {
        val paused = GameClock().start(0).pause(4_500)
        assertThat(paused.isRunning).isFalse()
        assertThat(paused.accumulatedMs).isEqualTo(4_500)
        val resumed = paused.start(100_000)
        assertThat(resumed.elapsedSeconds(102_000)).isEqualTo(6)
    }

    @Test
    fun `start while running and pause while paused are no-ops`() {
        val running = GameClock().start(1_000)
        assertThat(running.start(50_000)).isEqualTo(running)
        val paused = GameClock(accumulatedMs = 7)
        assertThat(paused.pause(50_000)).isEqualTo(paused)
    }

    @Test
    fun `wall clock moving backwards never yields negative time`() {
        val clock = GameClock(accumulatedMs = 2_000).start(10_000)
        assertThat(clock.elapsedSeconds(5_000)).isEqualTo(2)
    }

    @Test
    fun `closing the app pauses a running clock at the last heartbeat`() {
        // Started at 10s, app last alive at 70s, reopened at 1h: only the 60s the app was running count.
        val restored = GameClock(accumulatedMs = 5_000).start(10_000).pausedAfterAppClosed(70_000, 3_600_000)
        assertThat(restored.isRunning).isFalse()
        assertThat(restored.elapsedSeconds(9_999_999)).isEqualTo(65)
    }

    @Test
    fun `closing the app without a heartbeat pauses at now, and paused clocks are untouched`() {
        val noHeartbeat = GameClock().start(0).pausedAfterAppClosed(null, 30_000)
        assertThat(noHeartbeat.isRunning).isFalse()
        assertThat(noHeartbeat.accumulatedMs).isEqualTo(30_000)

        val paused = GameClock(accumulatedMs = 4_000)
        assertThat(paused.pausedAfterAppClosed(1_000, 99_000)).isEqualTo(paused)

        // A heartbeat in the future (device clock changed) never adds time beyond now.
        assertThat(GameClock().start(0).pausedAfterAppClosed(50_000, 20_000).accumulatedMs).isEqualTo(20_000)
    }

    @Test
    fun `duration format matches the RN formatter`() {
        assertThat(DurationFormat.format(0)).isEqualTo("00:00")
        assertThat(DurationFormat.format(9)).isEqualTo("00:09")
        assertThat(DurationFormat.format(754)).isEqualTo("12:34")
        assertThat(DurationFormat.format(6005)).isEqualTo("100:05")
        assertThat(DurationFormat.format(-5)).isEqualTo("00:00")
        assertThat(DurationFormat.formatOrZero(null)).isEqualTo("00:00")
    }
}
