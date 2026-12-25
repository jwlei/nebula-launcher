package com.supernova.launcher.ui.settings

// Nebula: what a page's scrolling asks of its preview (PreviewFold): fold on
// a scroll down, and open again when a later scroll comes to rest at the top.
// Folding moves the list under a finger that is still down, which the list
// reads as a drag the other way; answering that opened and folded the preview
// in turn, the page shaking for as long as the finger stayed. So a fold is
// asked for once and the rest of that touch is left alone.
internal class FoldOnScroll {
    enum class Ask { NONE, FOLD, OPEN }

    // The list is being dragged or is still coasting.
    private var moving = false

    // The touch that folded it, until the list rests.
    private var spent = false

    // The scroll since the list began to move went down last.
    private var wentDown = false

    // dy: down positive. canFold: open, not pinned, set to fold, and with
    // more rows to scroll than folding makes room for.
    // busy: the preview is still folding or opening.
    fun scrolled(dy: Int, canFold: Boolean, busy: Boolean): Ask {
        if (spent || busy || dy == 0) return Ask.NONE
        wentDown = dy > 0
        val folds = dy > 0 && canFold
        // A jump the page made itself (to a row) has no touch to wait out.
        if (folds) spent = moving
        return if (folds) Ask.FOLD else Ask.NONE
    }

    // The list began to move, or came to rest: atTop at its first row.
    // canOpen: folded, and by a scroll. It opens at rest at the top after a
    // scroll up, or a pull there that moved nothing: the way back where the
    // rows have nowhere further up to go.
    fun moved(resting: Boolean, atTop: Boolean, canOpen: Boolean): Ask {
        if (!resting) {
            if (!moving) wentDown = false
            moving = true
            return Ask.NONE
        }
        moving = false
        val open = !spent && !wentDown && atTop && canOpen
        spent = false
        wentDown = false
        return if (open) Ask.OPEN else Ask.NONE
    }

    companion object {
        // How far the list must scroll for a row the opening preview pushed
        // down to show again, in pixels down the list. shown: what is in
        // sight of it. The row's top never goes over the start of that.
        fun pushedOut(row: IntRange, shown: IntRange): Int =
            minOf(row.last - shown.last, row.first - shown.first).coerceAtLeast(0)

        // The same for a row that is to stay where it is on the screen, which
        // the preview over the list moved by so much (down positive), as far
        // as the preview leaves it in sight.
        fun kept(moved: Int, row: IntRange, shown: IntRange): Int =
            minOf(maxOf(moved, row.last - shown.last), row.first - shown.first)

        // Whether a row so high is still in sight with a preview that opens
        // and takes growth more of the list.
        fun roomFor(row: Int, shown: IntRange, growth: Int): Boolean = shown.last - shown.first - growth >= row
    }
}
