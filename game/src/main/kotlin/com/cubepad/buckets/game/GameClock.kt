package com.cubepad.buckets.game

import kotlinx.serialization.Serializable

/**
 * Count-up game clock.
 *
 * The RN app incremented a counter with `setInterval`, which could drift or stall while the app was in the
 * background (B13). This clock is derived from wall-clock timestamps, so it keeps counting in the background and
 * can be persisted and restored after process death. Displayed seconds = floor(elapsed), same as the RN counter.
 */
@Serializable
data class GameClock(
    val accumulatedMs: Long = 0,
    val runningSinceEpochMs: Long? = null,
) {
    val isRunning: Boolean get() = runningSinceEpochMs != null

    fun elapsedMs(nowEpochMs: Long): Long {
        val running = runningSinceEpochMs?.let { (nowEpochMs - it).coerceAtLeast(0) } ?: 0
        return accumulatedMs + running
    }

    fun elapsedSeconds(nowEpochMs: Long): Int = (elapsedMs(nowEpochMs) / 1000).toInt()

    fun start(nowEpochMs: Long): GameClock = if (isRunning) this else copy(runningSinceEpochMs = nowEpochMs)

    fun pause(nowEpochMs: Long): GameClock =
        if (!isRunning) this else GameClock(accumulatedMs = elapsedMs(nowEpochMs), runningSinceEpochMs = null)

    fun toggle(nowEpochMs: Long): GameClock = if (isRunning) pause(nowEpochMs) else start(nowEpochMs)

    /**
     * Restoring a game after the app was closed (its process ended): a running clock is paused at the last moment
     * the app was known to be running ([lastAliveEpochMs]), so time while the app was closed isn't counted. Without
     * a heartbeat (e.g. first launch after updating) it pauses at [nowEpochMs], keeping the time counted so far.
     */
    fun pausedAfterAppClosed(lastAliveEpochMs: Long?, nowEpochMs: Long): GameClock =
        if (!isRunning) this else pause(minOf(lastAliveEpochMs ?: nowEpochMs, nowEpochMs))

    companion object {
        val Reset = GameClock()
    }
}
