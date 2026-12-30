package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.onboarding.HomeStands
import com.jwlei.nebula.ui.settings.Measure

// Nebula: where each Measure's stretch lies on the whole home screen in small
// (ScreenSample), from where things stand there and nothing else, apart from
// any view so it can be tested. The ends of it a page's preview shows have
// theirs in MeasureBands.
internal object HomeBands {

    // The distances a stretch isn't read off the picture for, in px: the
    // grid's lower one, which the page indicator can hold it further off than,
    // and the one between the dock and the bar, counted from a clear dock's
    // icons.
    class Rooms(val under: Int, val dockToBar: Int)

    // seen: whether the dock and the bar have edges of their own to see, which
    // need no line (SeenEdges). None where the screen as set has no such
    // stretch.
    fun of(measure: Measure, at: HomeStands, rooms: Rooms, seenDock: Boolean, seenBar: Boolean): List<Band> {
        val width = at.width.toFloat()
        if (measure == Measure.GRID_SIDES) {
            return BandPlace.sides(0f, width, at.sides.toFloat(), at.grid.first.toFloat(), at.grid.second.toFloat())
        }
        val borders = at.dock?.takeIf { seenDock }?.toList().orEmpty() + at.bar?.takeIf { seenBar }?.toList().orEmpty()
        return listOfNotNull(stretch(measure, at, rooms)).map { (from, to) ->
            BandPlace.across(0f, width, from.toFloat(), to.toFloat())
                .copy(near = !SeenEdges.isOn(from, borders), far = !SeenEdges.isOn(to, borders))
        }
    }

    private fun stretch(measure: Measure, at: HomeStands, rooms: Rooms): Pair<Int, Int>? = when (measure) {
        Measure.GRID_TOP -> at.gridFrom to at.grid.first
        Measure.GRID_BOTTOM -> at.grid.second to at.grid.second + rooms.under
        Measure.BAR_TOP -> at.bar?.let { at.status to it.first }
        Measure.DOCK_TO_BAR -> dockToBar(at, rooms.dockToBar)
        Measure.BOTTOM_EDGE -> listOfNotNull(at.dock?.second, at.bar?.second).maxOrNull()?.let { it to at.nav }
        else -> null
    }

    // From the bar, on whichever side of it the dock is.
    private fun dockToBar(at: HomeStands, room: Int): Pair<Int, Int>? {
        val bar = at.bar
        return when {
            bar == null || at.dock == null -> null
            bar.first < at.dock.first -> bar.second to bar.second + room
            else -> bar.first - room to bar.first
        }
    }
}
