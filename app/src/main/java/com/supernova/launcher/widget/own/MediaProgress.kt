package com.supernova.launcher.widget.own

// Nebula: how far into its track a player is, as its session last said
// (MediaWatch). Between reports the position moves at the session's speed,
// so each drawing of the Media player widget works out where it is now, and
// so does each step the bar takes between drawings (MediaTicker).
class MediaProgress(
    val durationMs: Long,
    val positionMs: Long,
    // On the elapsedRealtime clock, as PlaybackState gives it.
    val updatedAtMs: Long,
    val speed: Float
) {

    // Played, out of MAX, at nowMs (elapsedRealtime).
    fun at(nowMs: Long, playing: Boolean): Int {
        val moved = if (playing) ((nowMs - updatedAtMs).coerceAtLeast(0) * speed).toLong() else 0L
        val position = (positionMs + moved).coerceIn(0, durationMs)
        return (position * MAX / durationMs).toInt()
    }

    // Whether the bar of a player that plays has further to go after nowMs:
    // not at the track's end, nor at a speed of none (it is buffering).
    fun moves(nowMs: Long): Boolean = speed != 0f && at(nowMs, playing = true) < MAX

    // What changes with a seek or a new track but not with each report while
    // it plays: when the track would have started, to the second (paused,
    // where it stands). The watch redraws the widgets when this moves.
    fun anchor(playing: Boolean): Long {
        val start = if (playing && speed > 0f) updatedAtMs - (positionMs / speed).toLong() else positionMs
        return start / ANCHOR_STEP_MS
    }

    companion object {
        const val MAX = 1000
        private const val ANCHOR_STEP_MS = 1000L

        // Null when the session knows no length or no position.
        fun of(durationMs: Long, positionMs: Long, updatedAtMs: Long, speed: Float): MediaProgress? =
            MediaProgress(durationMs, positionMs, updatedAtMs, speed).takeIf { durationMs > 0 && positionMs >= 0 }
    }
}
