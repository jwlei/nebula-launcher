package com.supernova.launcher.widget

import java.util.concurrent.ConcurrentHashMap

// Nebula: the ids of widgets other apps asked to pin (PinRequestActivity),
// from when Android gives them out. The launcher's orphan sweep leaves them
// alone: it can run while the allow or setup screen is up, or read the layout
// just before the widget is on it. In memory only, so an add that never ended
// is swept at the next start.
object PinnedWidgetIds {
    private val held: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    fun hold(id: Int) {
        held += id
    }

    fun release(id: Int) {
        held -= id
    }

    operator fun contains(id: Int): Boolean = id in held
}
