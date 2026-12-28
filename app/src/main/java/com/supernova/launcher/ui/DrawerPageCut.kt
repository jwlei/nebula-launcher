package com.supernova.launcher.ui

// Nebula: the paged drawer's pages as its pager holds them: how many, and the
// position of the first. With Loop drawer pages on, that one is deep inside
// the pages repeated over and over, and which page a position shows is the
// rest of a division by their count: with a page more or less, the same
// position is another page.
internal data class DrawerPageCut(val pages: Int, val first: Int) {

    private val loops: Boolean get() = first > 0

    // Where the pager goes, at `position` until the pages were cut again as
    // these: to the page it showed, or to the last when that one is gone. It
    // stays put when neither their count nor the loop changed.
    fun positionAfter(was: DrawerPageCut, position: Int): Int {
        val unplaced = was.pages == 0 || position == 0
        return when {
            loops && unplaced -> first
            was == this || unplaced -> position
            else -> first + (position % was.pages).coerceAtMost((pages - 1).coerceAtLeast(0))
        }
    }
}

// Nebula: a cut asked for while the pager has no height, which waits for its
// next layout (DrawerController.syncPages): one wait however often it is asked
// for, and then all that was asked for.
internal class PageCutWait {
    private var waiting = false
    private var changedOnly = true

    // True for the first to ask, who sees to the wait.
    fun begin(changedOnly: Boolean): Boolean {
        this.changedOnly = this.changedOnly && changedOnly
        return !waiting.also { waiting = true }
    }

    // Laid out: whether only the pages whose apps differ are to be drawn.
    fun end(): Boolean = changedOnly.also {
        waiting = false
        changedOnly = true
    }
}
