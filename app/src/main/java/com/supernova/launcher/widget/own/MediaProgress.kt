package com.supernova.launcher.widget.own

// Nebula: how far into its track a player is, as its session last said
// (MediaWatch). Between reports the position moves at the session's speed,
// so each drawing of the Media player widget works out where it is now: the
// bar is as fresh as the widget's last redraw, with no ticker of its own.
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
