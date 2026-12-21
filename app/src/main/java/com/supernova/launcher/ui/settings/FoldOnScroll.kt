package com.supernova.launcher.ui.settings

// Nebula: what a page's scrolling asks of its preview (PreviewFold): fold on
// a scroll down, once, and open again when a later scroll comes to rest at
// the top. Folding moves the list under a finger that is still down, which
// the list reads as a drag the other way; answering that opened the preview,
// which moved the list back and folded it again, the page shaking for as
// long as the finger stayed. So a fold is asked for once and the rest of
// that touch is left alone, and it opens only with the list at rest.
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
}
