package com.jwlei.nebula.data

// Nebula: the drawer dock's widgets after a restore. The dock keeps a widget
// by its id alone, and an id belongs to the install that gave it out.
object DockWidgetRestore {

    // The dock a restore brings: a widget stays while it is bound here to
    // the provider the backup names. One without a name (an older backup, or
    // the dock already here, under another launcher's import) stays while this
    // install's host holds its id. The names were for this check alone.
    fun checked(
        dock: DrawerDock,
        hostIds: Set<Int>,
        bound: (appWidgetId: Int, provider: String?) -> Boolean
    ): DrawerDock = applied(dock) { id, provider ->
        id.takeIf { if (provider == null) id in hostIds else bound(id, provider) }
    }.copy(providers = emptyMap())

    // One left with a dead id and its provider (LostWidgets) has an id again.
    fun boundAgain(dock: DrawerDock, dead: Int, id: Int): DrawerDock =
        applied(dock) { old, _ -> if (old == dead) id else old }
            .let { it.copy(providers = it.providers - DrawerDock.widgetKey(id)) }

    // Each widget under the id `to` gives for it and its provider (as a
    // backup wrote it, else null), its width and gestures with it; null
    // takes the widget out, its cell left empty. All at once: one's new id
    // can be another's old one, and moved in turn the two became one.
    fun applied(dock: DrawerDock, to: (appWidgetId: Int, provider: String?) -> Int?): DrawerDock {
        val wanted = dock.widgetIds().map(DrawerDock::widgetKey).associateWith { key ->
            DrawerDock.widgetOf(key)?.let { to(it, dock.providers[key]) }?.let(DrawerDock::widgetKey)
        }
        val taken = wanted.filter { (old, new) -> new != old }.values.toSet()
        // One left on an id another has now is no longer that widget.
        val moves = wanted.mapValues { (old, new) -> new.takeUnless { it == old && old in taken } }
        return if (moves.all { (old, new) -> old == new }) dock else moved(dock, moves)
    }

    private fun moved(dock: DrawerDock, moves: Map<String, String?>): DrawerDock {
        // Nebula: those that lie over each other with their columns, which
        // leaves such a dock done.
        val layered = dock.withLayeredKeys { if (it in moves) moves[it] else it }
        val apart = dock.entries.filterKeys { it !in dock.places }.mapValues { (_, keys) ->
            gapsNumbered(keys.map { if (it in moves) moves[it] ?: DrawerDock.gapKey(0) else it })
        }
        return layered.copy(entries = (layered.entries + apart).filterValues { it.isNotEmpty() }).tied(dock, moves)
    }

    // What the dock keeps by key, each under its widget's new one.
    private fun DrawerDock.tied(dock: DrawerDock, moves: Map<String, String?>): DrawerDock = copy(
        names = dock.names.moved(moves),
        spans = dock.spans.moved(moves),
        gestures = dock.gestures.moved(moves),
        providers = dock.providers.moved(moves)
    )

    private fun <V> Map<String, V>.moved(moves: Map<String, String?>): Map<String, V> =
        entries.mapNotNull { (key, value) -> (if (key in moves) moves[key] else key)?.let { it to value } }.toMap()
}
