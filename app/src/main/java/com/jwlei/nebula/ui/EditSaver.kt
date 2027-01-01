package com.jwlei.nebula.ui

import androidx.activity.ComponentDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Nebula: stores what an Edit page (AppEditSheet, FolderEditSheet) holds as it
// changes, in place of a Save: a pick at once, a name once the typing rests, or
// when the page closes. `opened` is what it held as it opened, so a page only
// looked at writes nothing.
internal class EditSaver<T>(
    opened: T,
    private val scope: CoroutineScope,
    // Whether two states differ by what is typed alone.
    private val typing: (from: T, to: T) -> Boolean,
    // From what is stored now.
    private val write: (was: T, now: T) -> Unit
) {
    private var stored = opened
    private var held = opened
    private var waiting: Job? = null

    fun changed(now: T) {
        held = now
        waiting?.cancel()
        if (now == stored) return
        if (typing(stored, now)) {
            waiting = scope.launch {
                delay(REST_MS)
                flush()
            }
        } else {
            flush()
        }
    }

    // What is still waiting, now: the page closes.
    fun flush() {
        waiting?.cancel()
        if (held == stored) return
        val was = stored
        stored = held
        write(was, held)
    }

    // And whatever way it closes: Back, a Home press, the screen made anew.
    fun flushWith(page: ComponentDialog) = page.lifecycle.addObserver(
        LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_DESTROY) flush() }
    )

    companion object {
        const val REST_MS = 600L
    }
}
