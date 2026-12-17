package com.supernova.launcher.ui

// Nebula: Back in a search, the search window's and the drawer's alike, as
// search itself is: a typed query is cleared first, its field's watcher
// bringing back what an empty field shows, and the next Back closes it.
internal object SearchBack {

    // [clear] clears the query, false when there was none to clear.
    fun back(clear: () -> Boolean, close: () -> Unit) {
        if (!clear()) close()
    }

    // A field's typed text taken out: false when it held none.
    fun emptied(text: android.text.Editable?): Boolean {
        if (text.isNullOrEmpty()) return false
        text.clear()
        return true
    }
}
