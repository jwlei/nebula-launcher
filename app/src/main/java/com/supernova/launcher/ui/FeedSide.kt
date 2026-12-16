package com.supernova.launcher.ui

// Nebula: the side the feed page comes in from. It is the page before the
// first, and the home pager (ViewPager2) mirrors in a right-to-left
// language, so there the feed comes in from the right. FeedController keeps
// its own arithmetic on the left-to-right axis (0 open, -width parked) and
// turns it by this sign: times the sign is the screen's translation, and
// a finger's movement times the sign is movement towards opening.
object FeedSide {

    fun sign(rtl: Boolean): Float = if (rtl) -1f else 1f

    // Whether a touch at x is in the edge gutter the feed opens from.
    fun inEdge(x: Float, width: Int, gutterPx: Int, rtl: Boolean): Boolean =
        if (rtl) x >= width - gutterPx else x <= gutterPx
}
