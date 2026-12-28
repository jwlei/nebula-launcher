package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs

// Nebula: the search window that stands on the keyboard lays its rows out
// from the bottom up, the first nearest the field, and so does the app drawer
// where its search bar is at the bottom and Results grow from says so. A header is then placed
// after the rows it names, so it still stands over them.
internal object SearchGrowUp {

    fun inDrawer(prefs: LauncherPrefs): Boolean =
        DrawerSearchRow.fieldPlacement(prefs) == DrawerBarPlacement.BOTTOM &&
            SearchBarConfig.decode(prefs.searchBarConfig).drawer.resultsUp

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
