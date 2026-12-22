package com.supernova.launcher.data

// Nebula: the drawer dock's widgets after a restore. The dock keeps a widget
// by its id alone, and an id belongs to the install that gave it out.
object DockWidgetRestore {

    // Each widget under the id `to` gives for it and its provider (as a
    // backup wrote it, else null), its width and gestures with it; null
    // takes the widget out, its cell left empty.
    fun applied(dock: DrawerDock, to: (appWidgetId: Int, provider: String?) -> Int?): DrawerDock =
        dock.widgetIds().fold(dock) { now, id ->
            val key = DrawerDock.widgetKey(id)
            when (val next = to(id, dock.providers[key])) {
                id -> now
                null -> now.withoutEverywhere(key)
                else -> rekeyed(now, key, DrawerDock.widgetKey(next))
            }
        }

    private fun rekeyed(dock: DrawerDock, from: String, to: String): DrawerDock = dock.copy(
        entries = dock.entries.mapValues { (_, keys) -> keys.map { if (it == from) to else it } },
        names = dock.names.moved(from, to),
        spans = dock.spans.moved(from, to),
        gestures = dock.gestures.moved(from, to),
        providers = dock.providers.moved(from, to)
    )

    private fun <V> Map<String, V>.moved(from: String, to: String): Map<String, V> =
        this[from]?.let { this - from + (to to it) } ?: this
}
