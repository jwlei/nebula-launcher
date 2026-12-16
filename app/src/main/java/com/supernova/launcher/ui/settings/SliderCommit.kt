package com.supernova.launcher.ui.settings

import android.widget.SeekBar
import com.supernova.launcher.R

// Nebula: a settings slider writes on release, so a drag writes once. A
// change with no touch in it, TalkBack's adjust gesture or the arrow keys,
// has no release: it is written once the bar has rested for a moment, the
// last value only. Kept on the bar, so a rebind or a new item in a recycled
// row still writes what was set before it.
internal object SliderCommit {

    private const val REST_MS = 400L

    fun later(bar: SeekBar, write: () -> Unit) {
        (bar.getTag(R.id.tag_slider_commit) as? Runnable)?.let(bar::removeCallbacks)
        val next = Runnable {
            bar.setTag(R.id.tag_slider_commit, null)
            write()
        }
        bar.setTag(R.id.tag_slider_commit, next)
        bar.postDelayed(next, REST_MS)
    }
}
