package com.supernova.launcher.ui

// Nebula: how many rows of apps the drawer's Horizontal pages hold: the first
// one, which has the favorites row, and the others.
internal data class PageRows(val first: Int, val rest: Int) {

    fun <T> cut(items: List<T>, columns: Int): List<List<T>> {
        if (items.isEmpty()) return emptyList()
        val lead = first * columns
        return listOf(items.take(lead)) + items.drop(lead).chunked(rest * columns)
    }

    companion object {
        // How much of a row may be missing for one more to fit: all of the
        // page's rows are that little lower then.
        private const val NEARLY = 1f / 3

        // rows: a whole page's, pagePx tall; favoritesPx: what the favorites
        // row takes of the first, 0 for none. The others keep the height they
        // have on every page, or close to it, rather than all being pressed
        // into what it leaves.
        fun of(rows: Int, pagePx: Int, favoritesPx: Int): PageRows {
            if (favoritesPx <= 0 || pagePx <= 0) return PageRows(rows, rows)
            val left = (rows * (pagePx - favoritesPx).toFloat() / pagePx + NEARLY).toInt()
            return PageRows(left.coerceIn(1, rows), rows)
        }
    }
}

// Nebula: how tall the rows of those pages are, and what the tiles in them were
// measured at (AppDrawerAdapter.measureTile); 0 for not measured. For the pages
// showing and for the one a tab swipe brings in.
internal data class PageTileSizes(
    val firstPx: Int = 0,
    val restPx: Int = 0,
    val contentPx: Int = 0,
    val compactPx: Int = 0
) {
    companion object {
        // Each page's rows share its height out, the first page's what its
        // favorites row (favoritesPx) leaves of it. measured: a tile's height
        // whole, and with its name on one line.
        fun of(measured: IntArray?, rows: PageRows, pagePx: Int, favoritesPx: Int): PageTileSizes {
            val (content, compact) = measured ?: return PageTileSizes()
            // The rows are held to the ones that fit already, turned too.
            fun share(px: Int, among: Int) = DrawerTileFit.rowHeight(px, among, compact, false)
            return PageTileSizes(share(pagePx - favoritesPx, rows.first), share(pagePx, rows.rest), content, compact)
        }
    }
}
