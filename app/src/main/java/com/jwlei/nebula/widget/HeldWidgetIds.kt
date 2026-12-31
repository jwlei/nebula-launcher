package com.jwlei.nebula.widget

import java.util.concurrent.ConcurrentHashMap

// Nebula: the ids of widgets on their way into the layout, from when Android
// gives them out: those other apps asked to pin (PinRequestActivity), and those
// a home screen adds or binds again (WidgetController). The launcher's orphan
// sweep leaves them alone: it can run while the allow or setup screen is up, or
// read the layout just before the widget is on it. Of the process, not of one
// home screen: a restore can make that one again, and the new one's sweep took
// the ids the old one had just bound. In memory only, so an add that never
// ended is swept at the next start.
object HeldWidgetIds {
    private val held: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    fun hold(id: Int) {
        held += id
    }

    fun release(id: Int) {
        held -= id
    }

    operator fun contains(id: Int): Boolean = id in held
}
