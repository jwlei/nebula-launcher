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
