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
    // the first one's left edge to the last one's right. ends: the same with
    // the tab bar where it is at one of their ends, whose room is outside it.
    class Drawer(val apps: Band, val ends: Band, val side: Float, val over: Float, val under: Float)

    fun drawer(measure: Measure, d: Drawer): List<Band>? = when (measure) {
        Measure.DRAWER_SIDES ->
            BandPlace.sides(d.apps.left - d.side, d.apps.right + d.side, d.side, d.apps.top, d.apps.bottom)
        Measure.DRAWER_TOP ->
            listOf(BandPlace.across(d.ends.left, d.ends.right, d.ends.top - d.over, d.ends.top))
        Measure.DRAWER_BOTTOM ->
            listOf(BandPlace.across(d.ends.left, d.ends.right, d.ends.bottom, d.ends.bottom + d.under))
        else -> null
    }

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
