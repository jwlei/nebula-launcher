package com.supernova.launcher.ui

import android.os.SystemClock

// Nebula: the moves in Desktop previews. An arrow here is a screen reader's
// Move earlier or Move later on the picture in one place. A move puts another page under
// the arrow that was tapped, so a second tap on it moved that page, and the
// two were back where they started. The same arrow tapped again at once moves
// the same page on instead; after a pause it is the arrow of the page above
// it. A page dragged to its place, or moved by its own menu, is that page,
// never the arrow's.
// Nothing moves while the last move is not on screen yet.
class PageMoveTaps(private val clock: () -> Long = SystemClock::uptimeMillis) {

    // An arrow, and the page count it was tapped under: with another count
    // its numbers stand for other pages.
    private data class Arrow(val from: Int, val to: Int, val pageCount: Int)

    private var last: Arrow? = null
    private var tappedAt = 0L
    // Where the page the last arrow moved is now.
    private var place = 0

    var underWay = false
        private set

    // The page to move and where to, for a tap on the arrow from -> to. Null
    // when nothing moves: a move is under way, or the page is at the end.
    fun moveFor(from: Int, to: Int, pageCount: Int, dragged: Boolean = false): Pair<Int, Int>? {
        if (underWay) return null
        val arrow = Arrow(from, to, pageCount)
        val again = !dragged && arrow == last && clock() - tappedAt < AGAIN_MS
        val page = if (again) place else from
        last = arrow.takeUnless { dragged }
        tappedAt = clock()
        place = (page + to - from).coerceIn(0, pageCount - 1)
        underWay = place != page
        return (page to place).takeIf { underWay }
    }

    // The previews show the move, or it came to nothing (moved = false) and
    // the arrow still stands for its own page.
    fun done(moved: Boolean) {
        underWay = false
        if (!moved) last = null
    }

    companion object {
        const val AGAIN_MS = 1_000L
    }
}
