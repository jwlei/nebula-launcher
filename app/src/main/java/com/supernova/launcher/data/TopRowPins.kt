package com.supernova.launcher.data

import kotlinx.serialization.Serializable

// Nebula: the drawer's top row as a favourites row (DrawerExtras.topRow): the
// apps pinned to it come first, in the order they were pinned, and the apps
// used lately fill the places they leave. Every key is an app's
// "serial/package/class", as a hidden app's is. Small rules, one function each.
@Suppress("TooManyFunctions")
@Serializable
data class TopRowPins(
    val pins: List<String> = emptyList(),
    // Don't suggest: never one of the apps that fill the row.
    val excluded: Set<String> = emptySet(),
    // Favorites row's Fill with recent apps. Off, the row is the pinned apps alone.
    val fill: Boolean = true,
    // Its Show on: off, the All tab alone has the row, as it always was. On,
    // each tab has its own, filled from the tab's apps: pins is the All tab's
    // and tabs the others', by the key their docks go by (DrawerDock.scopeOf).
    val perTab: Boolean = false,
    val tabs: Map<String, List<String>> = emptyMap(),
    // Its Position.
    val place: TopRowPlace = TopRowPlace.TOP,
    // Keep pinned apps in the app list too. Off, the pins a tab's row shows
    // are left out of that tab's list (leftOut).
    val keepInList: Boolean = true
) {
    // As one tab has it, null for All: pins is that tab's.
    fun forTab(tab: String?): TopRowPins =
        if (tab == null || !perTab) this else copy(pins = tabs[tab].orEmpty())

    // One tab's changed as `change` says; what isn't a pin is every tab's.
    fun edited(tab: String?, change: TopRowPins.() -> TopRowPins): TopRowPins {
        val next = forTab(tab).change()
        if (tab == null || !perTab) return next
        return next.copy(pins = pins, tabs = if (next.pins.isEmpty()) tabs - tab else tabs + (tab to next.pins))
    }

    // Deleted tabs take their pins along.
    fun withoutTabs(ids: Set<String>): TopRowPins = copy(tabs = tabs - ids)

    // A deleted tab back (Undo), with the pins it had.
    fun withTabBack(before: TopRowPins, id: String): TopRowPins =
        before.tabs[id]?.let { copy(tabs = tabs + (id to it)) } ?: this

    fun holds(key: String): Boolean = key in pins

    // At the end; already pinned, where it was. Pinned, it was asked for by
    // name: it is off the Don't suggest list, also once it is unpinned again.
    fun withPin(key: String): TopRowPins =
        if (holds(key)) this else copy(pins = pins + key, excluded = excluded - key)

    // Pinned at that place among the pins showing (shown, in order), or moved
    // there when it is one of them. A pin that doesn't show (a hidden app's,
    // or one more than the row holds) keeps its place beside its neighbours.
    fun withPinAt(key: String, index: Int, shown: List<String>): TopRowPins {
        val rest = pins - key
        val others = shown.filter { it != key && it in rest }
        val at = when {
            others.isEmpty() -> rest.size
            index >= others.size -> rest.indexOf(others.last()) + 1
            else -> rest.indexOf(others[index.coerceAtLeast(0)])
        }
        return copy(pins = rest.take(at) + key + rest.drop(at), excluded = excluded - key)
    }

    fun withoutPin(key: String): TopRowPins = copy(pins = pins - key)

    // One taken off by a drag back (Undo), where it was among those before.
    fun withPinBack(before: List<String>, key: String): TopRowPins {
        val at = before.indexOf(key)
        if (at < 0 || holds(key)) return this
        // After the nearest pin before it that is still there.
        val after = before.take(at).lastOrNull { it in pins }
        return pins.indexOf(after).let { copy(pins = pins.take(it + 1) + key + pins.drop(it + 1)) }
    }

    fun withExcluded(key: String, on: Boolean): TopRowPins =
        copy(excluded = if (on) excluded + key else excluded - key)

    // What the row is made from. visible: every app the drawer lists, so a pin
    // that is hidden or locked away keeps its pin and shows nothing. suggested:
    // the apps used lately, the first to fill with. rest: what completes the
    // last row when those run out, so it is never cut short while there are
    // apps for it; asked for only then.
    class Apps<T : Any>(val visible: List<T>, val suggested: List<T>, val rest: () -> List<T>)

    // The row's apps in order. More pins than places: the first ones show.
    fun <T : Any> row(apps: Apps<T>, columns: Int, rows: Int, keyOf: (T) -> String): List<T> {
        val slots = (columns * rows).coerceAtLeast(0)
        val byKey = apps.visible.associateBy(keyOf)
        val pinned = pins.distinct().mapNotNull(byKey::get).take(slots)
        if (!fill || slots == 0) return pinned
        val taken = pins.toHashSet().apply { addAll(excluded) }
        val shown = pinned.toMutableList()
        fun fillTo(count: Int, from: List<T>) = from.forEach { app ->
            if (shown.size < count && taken.add(keyOf(app))) shown.add(app)
        }
        fillTo(slots, apps.suggested)
        // Nothing pinned and nothing used yet: no row, as before there were pins.
        if (shown.isNotEmpty()) {
            val whole = fullRows(shown.size, columns).coerceAtMost(slots)
            if (shown.size < whole) fillTo(whole, apps.rest())
        }
        return shown
    }

    // What a tab's list leaves out: the pins its row shows, never an app that
    // fills it, nor a pin with no place in it. row: the row's apps in order,
    // as many as `places` of them showing: fewer than its rows hold on a short
    // screen, 0 where the row has no room at all.
    fun leftOut(row: List<String>, places: Int): Set<String> =
        if (keepInList) emptySet() else row.take(places).filterTo(LinkedHashSet(), ::holds)

    // An uninstalled app leaves every list (PackageRemoval).
    fun withoutPackages(gone: Collection<Pair<String, Long>>): TopRowPins {
        if (gone.isEmpty()) return this
        val prefixes = gone.map { (packageName, userSerial) -> "$userSerial/$packageName/" }
        return keeping { key -> prefixes.none(key::startsWith) }
    }

    // One entry out of every list.
    fun without(key: String): TopRowPins = keeping { it != key }

    private fun keeping(stays: (String) -> Boolean): TopRowPins = copy(
        pins = pins.filter(stays), excluded = excluded.filterTo(LinkedHashSet(), stays),
        tabs = tabs.mapValues { (_, keys) -> keys.filter(stays) }.filterValues { it.isNotEmpty() }
    )

    // The apps any of the lists names: package and user serial.
    fun packages(): Set<Pair<String, Long>> =
        (pins + tabs.values.flatten() + excluded).mapNotNullTo(LinkedHashSet()) { key ->
            key.split('/').takeIf { it.size >= 2 }?.let { (serial, name) -> serial.toLongOrNull()?.let { name to it } }
        }

    // Each app's key changed as `app` says (DrawerExtras.withKeysMoved).
    fun withKeysMoved(app: (String) -> String): TopRowPins = copy(
        pins = pins.map(app).distinct(), excluded = excluded.mapTo(LinkedHashSet(), app),
        tabs = tabs.mapValues { (_, keys) -> keys.map(app).distinct() }
    )

    companion object {
        // Where among the pinned apps showing (shownPins of them) one of them
        // let go on that cell of the row goes: a pin's place, the last at most.
        fun landing(cell: Int, shownPins: Int): Int = cell.coerceIn(0, (shownPins - 1).coerceAtLeast(0))

        fun keyOf(app: LaunchableApp): String = "${app.userSerial}/${app.packageName}/${app.className}"

        // The tabs an edit of the groups deletes. One made a folder is not
        // among them: made a tab again, it has its pins back.
        internal fun tabsGone(before: List<DrawerGroup>, after: List<DrawerGroup>): Set<String> {
            val left = after.mapTo(HashSet()) { it.id }
            return before.filter { it.type == DrawerGroupType.TAB && it.id !in left }.mapTo(HashSet()) { it.id }
        }

        // The apps a list shows of them, without the ones left out. A list
        // of those alone, with no folder either, keeps them: it would be an
        // empty tab, which says it has no apps.
        fun <T> listed(apps: List<T>, leftOut: Set<String>, folders: Boolean, keyOf: (T) -> String): List<T> {
            if (leftOut.isEmpty()) return apps
            val left = apps.filter { keyOf(it) !in leftOut }
            return if (left.isEmpty() && !folders) apps else left
        }

        // A list's new order with the apps it left out put back, each after
        // the one it stood after in the order before; else they would come
        // last once they are in the list again.
        fun orderWith(leftOut: Set<String>, order: List<String>, before: List<String>): List<String> {
            val whole = order.toMutableList()
            before.forEachIndexed { at, key ->
                if (key !in leftOut || key in whole) return@forEachIndexed
                val after = before.take(at).lastOrNull { it in whole }
                whole.add(whole.indexOf(after) + 1, key)
            }
            return whole
        }

        // The count rounded up to whole rows.
        private fun fullRows(count: Int, columns: Int): Int = (count + columns - 1) / columns * columns
    }
}
