package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.ui.settings.Measure

// Nebula: where the marks of a bar's Width and Height and of the drawer's
// spacing go (Measure), from where things are drawn in a preview, in its px,
// and nothing else, apart from any view so it can be tested. The home
// screen's own are MeasureBands'.
internal object BarBands {

    // A bar's own edges: the two at its sides for its width, its upper and
    // lower one for its height. None where the bar itself is seen to end there.
    fun bar(measure: Measure, bar: Band, seen: Boolean = false): List<Band>? = when (measure) {
        Measure.BAR_WIDTH, Measure.BAR_HEIGHT -> if (seen) emptyList() else edges(measure, bar)
        else -> null
    }

    private fun edges(measure: Measure, bar: Band): List<Band>? = when (measure) {
        Measure.BAR_WIDTH -> listOf(bar.copy(right = bar.left), bar.copy(left = bar.right))
        Measure.BAR_HEIGHT -> listOf(bar)
        else -> null
    }

    // What the drawer's apps stand in. apps: the rows as they are drawn, from
    // the first one's left edge to the last one's right. tabs: the tab bar,
    // null with none; tabsBelow: at which end of them.
    class Drawer(val apps: Band, val tabs: Band?, val tabsBelow: Boolean, val room: Room)

    // side, over, under: round the apps. outside: the tab bar's.
    class Room(val side: Float, val over: Float, val under: Float, val outside: Float)

    fun drawer(measure: Measure, d: Drawer): List<Band>? = when (measure) {
        Measure.DRAWER_SIDES ->
            with(d.apps) { BandPlace.sides(left - d.room.side, right + d.room.side, d.room.side, top, bottom) }
        Measure.DRAWER_TOP ->
            listOf(BandPlace.across(d.apps.left, d.apps.right, d.apps.top - d.room.over, d.apps.top))
        Measure.DRAWER_BOTTOM ->
            listOf(BandPlace.across(d.apps.left, d.apps.right, d.apps.bottom, d.apps.bottom + d.room.under))
        Measure.DRAWER_TABS -> d.tabs?.let {
            val top = if (d.tabsBelow) it.bottom else it.top - d.room.outside
            listOf(BandPlace.across(d.apps.left, d.apps.right, top, top + d.room.outside))
        }
        else -> null
    }

    // Under the drawer's dock, down to the bar or the edge after it.
    fun underDock(dock: Band, gap: Float): List<Band> =
        listOf(BandPlace.across(dock.left, dock.right, dock.bottom, dock.bottom + gap))

    // From the end of the screen the drawer's search bar is at to the bar.
    // row: the whole row it is in, its distances included. seen: whether the
    // bar's own edge shows.
    fun drawerBar(row: Band, bar: Band, atTop: Boolean, seen: Boolean = false): List<Band> = listOf(
        if (atTop) {
            BandPlace.across(row.left, row.right, row.top, bar.top).copy(far = !seen)
        } else {
            BandPlace.across(row.left, row.right, bar.bottom, row.bottom).copy(near = !seen)
        }
    )
}
