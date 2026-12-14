package com.supernova.launcher.modes

// Where the favorites go in their grid: each, in order, at the first place it
// fits, so the apps after a widget fill the room beside it.
object TilePacking {

    // In cells. A wider one than the grid takes its whole width.
    class Span(val cols: Int, val rows: Int)
    data class Cell(val x: Int, val y: Int, val cols: Int, val rows: Int)

    fun pack(spans: List<Span>, columns: Int): List<Cell> {
        val taken = HashSet<Pair<Int, Int>>()
        return spans.map { span ->
            val cols = span.cols.coerceIn(1, columns)
            val rows = span.rows.coerceAtLeast(1)
            fun cells(x: Int, y: Int) = (x until x + cols).flatMap { cx -> (y until y + rows).map { cx to it } }
            val (x, y) = generateSequence(0) { it + 1 }
                .flatMap { y -> (0..columns - cols).asSequence().map { it to y } }
                .first { (x, y) -> cells(x, y).none(taken::contains) }
            taken += cells(x, y)
            Cell(x, y, cols, rows)
        }
    }

    fun rows(cells: List<Cell>): Int = cells.maxOfOrNull { it.y + it.rows } ?: 0
}
