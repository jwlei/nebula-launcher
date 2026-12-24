package com.supernova.launcher.ui.settings

// Nebula: the save of an edit still going on in a colour sheet (a drag, a hex
// being typed): put off (later), made at once for a pick that is done (now),
// and made as the sheet closes only where one is still to come (close). That
// is kept here, as View.removeCallbacks answers true with nothing queued.
internal class PendingSave(private val post: (Runnable) -> Unit, private val save: () -> Unit) {
    var isPending = false
        private set
    private val due = Runnable { close() }

    fun later() {
        isPending = true
        post(due)
    }

    fun now() {
        isPending = false
        save()
    }

    fun close() {
        if (isPending) now()
    }
}
