package com.supernova.launcher.ui.settings

// Nebula: what a touch on the preview over a page's rows asks of it.
internal enum class PreviewAsk { NONE, FOLD, OPEN, ENLARGE, SHRINK }

// Nebula: how the preview over a page's rows stands (PreviewFold), and what a
// tap, a swipe and its arrow do then. more: open, it has more to show than its
// room at rest lets it (PreviewRoom.grows).
internal data class PreviewStand(
    val folded: Boolean = false,
    val enlarged: Boolean = false,
    val more: Boolean = false
) {
    // On the preview, wherever nothing in it takes the tap; on all of the strip.
    val onTap: PreviewAsk
        get() = when {
            folded -> PreviewAsk.OPEN
            enlarged -> PreviewAsk.SHRINK
            more -> PreviewAsk.ENLARGE
            else -> PreviewAsk.NONE
        }

    // The arrow does what a tap on the preview does, and folds one with
    // nothing more to show.
    val onArrow: PreviewAsk get() = onTap.takeIf { it != PreviewAsk.NONE } ?: PreviewAsk.FOLD

    // It points down where its tap makes the preview taller, up for lower.
    val arrowDown: Boolean get() = onArrow == PreviewAsk.OPEN || onArrow == PreviewAsk.ENLARGE

    fun onSwipe(way: PreviewSwipe.Way): PreviewAsk = when {
        way == PreviewSwipe.Way.UP && !folded -> PreviewAsk.FOLD
        way == PreviewSwipe.Way.DOWN && folded -> PreviewAsk.OPEN
        else -> PreviewAsk.NONE
    }
}

// Nebula: whether a page's preview stays open however the rows scroll, for
// this visit to the page. Opening one a scroll had folded asks for that;
// folding it by hand lets go of it.
internal class PreviewKept {
    var kept = false
        private set

    // A scroll folded it: back at the top it opens again by itself.
    var byScroll = false
        private set

    fun reset(kept: Boolean) {
        this.kept = kept
        byScroll = false
    }

    fun folded(byScroll: Boolean) {
        this.byScroll = byScroll
        if (!byScroll) kept = false
    }

    // folds: Fold previews on scroll is on.
    fun opened(byUser: Boolean, folds: Boolean) {
        if (byUser && byScroll && folds) kept = true
        byScroll = false
    }
}
