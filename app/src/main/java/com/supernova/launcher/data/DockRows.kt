package com.supernova.launcher.data

import com.supernova.launcher.modes.layout
import com.supernova.launcher.modes.showing

// Nebula: a dock of up to three rows (pref dockRows). A dock page holds
// dockCount x dockRows slots, stored as ranks page * perPage + row * dockCount
// + column, so with one row a rank means what it always has. Row 0 is the
// bottom row, the one a single-row dock has; the rows added go above it
// (ui/DockGridLayout).
object DockRows {

    const val MAX = 3

    fun rows(prefs: LauncherPrefs): Int = prefs.dockRows.coerceIn(1, MAX)

    // Slots on one dock page.
    fun perPage(prefs: LauncherPrefs): Int = perPage(prefs.dockCount, rows(prefs))

    fun perPage(count: Int, rows: Int): Int = count.coerceAtLeast(1) * rows.coerceIn(1, MAX)

    // Slots over every dock page.
    fun slots(prefs: LauncherPrefs): Int = perPage(prefs) * prefs.dockPages.coerceAtLeast(1)

    // The dock's items past its last slot: stored, not drawn, until the dock
    // has room for them again.
    fun leftOut(model: LauncherModel, prefs: LauncherPrefs): Int {
        val slots = slots(prefs)
        return model.items.count { it.container == ContainerType.DOCK && it.rank >= slots }
    }

    // Every home screen's dock regridded: the shown one, its other styles'
    // (the list's dock), and the screens that wait, each with its own
    // columns (countOf a screen's key, ScreenLayouts.onScreen). The rows are
    // one pref for all of them, so all of them change.
    fun regridEvery(model: LauncherModel, countOf: (String) -> Int, from: Int, to: Int, pages: Int): LauncherModel {
        fun on(screen: String, layout: HomeLayout): HomeLayout =
            regrid(model.showing(layout), countOf(screen), from, to, pages).layout()
        fun onAll(screen: String, layouts: Map<String, HomeLayout>) =
            layouts.mapValues { (_, layout) -> on(screen, layout) }
        return regrid(model, countOf(model.screen), from, to, pages).copy(
            layouts = onAll(model.screen, model.layouts),
            screens = model.screens.mapValues { (key, screen) ->
                screen.copy(home = on(key, screen.home), layouts = onAll(key, screen.layouts))
            }
        )
    }

    // The dock's icons once its rows go from `from` to `to`: each keeps its
    // page, row and column. One on a row that is gone takes the first free
    // slot on any page, else waits past the last one, as an icon does when
    // the dock loses columns or pages.
    fun regrid(model: LauncherModel, count: Int, from: Int, to: Int, pages: Int): LauncherModel {
        val columns = count.coerceAtLeast(1)
        val before = perPage(columns, from)
        val after = perPage(columns, to)
        if (before == after) return model
        val dock = model.items.filter { it.container == ContainerType.DOCK }.sortedBy { it.rank }
        val placed = mutableMapOf<String, Int>()
        val homeless = mutableListOf<LauncherItem>()
        dock.forEach { item ->
            val page = item.rank / before
            val slot = item.rank % before
            if (slot / columns < to.coerceIn(1, MAX)) placed[item.id] = page * after + slot else homeless += item
        }
        val capacity = after * pages.coerceAtLeast(1)
        val taken = placed.values.toMutableSet()
        var past = maxOf(capacity, (taken.maxOrNull() ?: -1) + 1)
        homeless.forEach { item ->
            val free = (0 until capacity).firstOrNull { it !in taken } ?: past++
            taken += free
            placed[item.id] = free
        }
        return model.copy(items = model.items.map { item -> placed[item.id]?.let { item.copy(rank = it) } ?: item })
    }
}
