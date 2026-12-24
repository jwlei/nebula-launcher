package com.supernova.launcher.data

// Nebula: how Search by index lays out its letter tiles, from the Columns
// and Rows settings (0 = Auto). It always takes the rows set, so the panel
// keeps one height as apps come and go: with Columns on Auto the letters
// spread over them; with both set, rows the letters don't fill stay empty,
// and letters past them add rows. With both on Auto the width has its say
// (autoColumns).
object IndexGrid {

    // Auto's columns on a phone held upright, and the least anywhere; and
    // the width a tile and the gap beside it have on a wider screen.
    const val AUTO_COLUMNS = 5
    private const val AUTO_CELL_DP = 88
    const val COLUMNS_MAX = 10
    const val ROWS_MAX = 10
    // The tile's size, as a percent of its cell.
    const val SIZE_MIN = 40
    const val SIZE_MAX = 100

    data class Shape(val columns: Int, val rows: Int)

    // On a phone held sideways or a tablet, five to a row were huge and the
    // letters had to be scrolled. widthDp: the room the tiles have.
    fun autoColumns(widthDp: Int): Int = (widthDp / AUTO_CELL_DP).coerceAtLeast(AUTO_COLUMNS)

    // auto: the columns with neither set.
    fun shape(letters: Int, columns: Int, rows: Int, auto: Int = AUTO_COLUMNS): Shape {
        val cols = when {
            columns > 0 -> columns
            rows > 0 -> ceilDiv(letters, rows).coerceAtLeast(1)
            else -> auto
        }
        return Shape(cols, maxOf(rows, ceilDiv(letters, cols)))
    }

    fun height(rows: Int, side: Int, gap: Int): Int = (rows * (side + gap) - gap).coerceAtLeast(0)

    private fun ceilDiv(a: Int, b: Int) = (a + b - 1) / b
}
