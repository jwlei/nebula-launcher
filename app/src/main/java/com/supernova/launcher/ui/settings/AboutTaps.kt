package com.supernova.launcher.ui.settings

// Nebula: taps on the icon at the top of Settings > About. Five in a row,
// none more than GAP_MS after the one before, show a word of thanks; from the
// third on, each says how many are left, as Android's build number does.
class AboutTaps {
    private var count = 0
    private var last = 0L

    // A tap at `now` (uptime, ms): how many more it takes. 0 on the fifth of
    // a row, which starts the count anew.
    fun tap(now: Long): Int {
        count = if (count > 0 && now - last <= GAP_MS) count + 1 else 1
        last = now
        return (TAPS - count).also { if (it == 0) count = 0 }
    }

    companion object {
        const val TAPS = 5
        const val GAP_MS = 1500L

        // Said from the third tap on: two left, then one.
        fun says(left: Int): Boolean = left in 1..TAPS - SILENT
        private const val SILENT = 3
    }
}
