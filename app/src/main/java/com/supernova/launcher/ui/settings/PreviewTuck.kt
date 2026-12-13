package com.supernova.launcher.ui.settings

import android.view.View
import androidx.core.view.isVisible
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL

// Nebula: the preview over a page's rows scrolls away with them, as the
// list screens' title does, and is back at the page's top, when a bar is
// moved (U3), or from the toolbar's preview button (onChanged shows it). The
// app bar moves the two together under the finger; folding the preview's
// height once the finger was off pulled the rows up a second time. A scroll
// up on the way leaves it away: it would cover the rows being read.
class PreviewTuck(
    private val bar: AppBarLayout,
    private val frame: View,
    private val animates: () -> Boolean
) {
    // Scrolled out of sight.
    var tucked = false
        private set(value) {
            if (field == value) return
            field = value
            onChanged?.invoke()
        }

    var onChanged: (() -> Unit)? = null

    // The preview stays out however the list scrolls.
    var pinned = false
        set(value) {
            field = value
            if (value) show()
            hold()
        }

    init {
        bar.addOnOffsetChangedListener { _, offset ->
            tucked = frame.isVisible && frame.height > 0 && -offset >= frame.height
            // Posted: this can come from the middle of a layout.
            if (pinned && offset == 0) frame.post(::hold)
        }
    }

    fun show() {
        if (bar.top != 0) bar.setExpanded(true, animates())
    }

    // Held only once it is all the way out: held before, it would jump there.
    private fun hold() {
        val params = frame.layoutParams as AppBarLayout.LayoutParams
        val flags = if (pinned && bar.top == 0) SCROLL_FLAG_NO_SCROLL else SCROLL_FLAG_SCROLL
        if (params.scrollFlags == flags) return
        params.scrollFlags = flags
        frame.layoutParams = params
    }
}
