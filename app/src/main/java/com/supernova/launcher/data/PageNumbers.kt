package com.supernova.launcher.data

// Nebula: a home page's number once the pages around it have changed, for its
// stored items and for the pager to stay on it. Pure, for tests.
object PageNumbers {

    // One page taken out at `from` and put in at `to`: those between close up.
    fun afterMove(page: Int, from: Int, to: Int): Int = when {
        page == from -> to
        from < to && page in (from + 1)..to -> page - 1
        to < from && page in to until from -> page + 1
        else -> page
    }

    // Pages `gone` taken away: those after each move down. One of them has the
    // number of the page that comes after it now.
    fun without(page: Int, gone: List<Int>): Int = page - gone.count { it < page }

    // Page `removed` gone. The page before it stands in for itself, for the
    // first page the one after, as edit mode's Remove page lands.
    fun afterRemoval(page: Int, removed: Int): Int =
        if (page >= removed) (page - 1).coerceAtLeast(0) else page
}
