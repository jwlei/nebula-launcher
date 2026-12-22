package com.supernova.launcher.ui

import android.os.SystemClock

// A page removal goes through the stored layout, so for a moment the pager and
// the previews still show the old pages: a second Remove, a preview's X or a
// move arrow in that moment acts on the page that slid into the removed one's
// number, and its Undo bar pushes the first one's away with its widgets. Page
// edits wait until the page count changes, and at least as long as the
// previews take to show the new pages. A removal that changed nothing frees
// them after a second.
class PageRemovalGuard(private val clock: () -> Long = SystemClock::uptimeMillis) {
    private var fromCount = NONE
    private var startedAt = 0L

    fun busy(pageCount: Int): Boolean {
        val elapsed = clock() - startedAt
        return fromCount != NONE &&
            (elapsed < MIN_HOLD_MS || (pageCount == fromCount && elapsed < MAX_WAIT_MS))
    }

    // False, starting nothing, while an earlier removal is still under way.
    fun tryStart(pageCount: Int): Boolean {
        if (busy(pageCount)) return false
        fromCount = pageCount
        startedAt = clock()
        return true
    }

    companion object {
        private const val NONE = -1
        // For edit mode's pager to show the new pages. The previews hold their
        // own controls until they do (DesktopPreviewsOverlay.behind).
        const val MIN_HOLD_MS = 300L
        const val MAX_WAIT_MS = 1_000L
    }
}
