package com.supernova.launcher.ui

// Nebula: the search window that stands on the keyboard lays its rows out
// from the bottom up, the first nearest the field. A header is then placed
// after the rows it names, so it still stands over them.
internal object SearchGrowUp {

    // header: a row that names those after it. named: a row a header names.
    // A header with none after it stays where it is.
    fun <T> headersLast(rows: List<T>, header: (T) -> Boolean, named: (T) -> Boolean): List<T> {
        val out = ArrayList<T>(rows.size)
        var waiting: T? = null
        for (row in rows) {
            val held = waiting
            if (held != null && !named(row)) {
                out.add(held)
                waiting = null
            }
            if (header(row)) waiting = row else out.add(row)
        }
        waiting?.let(out::add)
        return out
    }
}
