package com.supernova.launcher.data

// Nebula: a home page's number once the pages around it have changed. The
// stored layout gives its items the new number, and the pager goes to it to
// stay on the page in view. Pure, for tests.
object PageNumbers {

    // One page taken out at `from` and put in at `to`: those between close up.
    fun afterMove(page: Int, from: Int, to: Int): Int = when {
        page == from -> to
        from < to && page in (from + 1)..to -> page - 1
        to < from && page in to until from -> page + 1
        else -> page
    }

    // Page `removed` gone. The page before it stands in for itself, for the
    // first page the one after, as edit mode's Remove page lands.
    fun afterRemoval(page: Int, removed: Int): Int =
        if (page >= removed) (page - 1).coerceAtLeast(0) else page
}
