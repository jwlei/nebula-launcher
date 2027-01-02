package com.jwlei.nebula.data

import com.jwlei.nebula.widget.BlurPanels
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// A place found for an item, as Add to Home finds one, is an empty one: Let
// icons and widgets overlap is for where the user puts things.
class FreeCellTest {

    private val cols = 4
    private val rows = 4

    @Before
    fun overAnything() = overlap(true)

    @After
    fun never() = overlap(false)

    private fun overlap(on: Boolean) {
        WorkspaceGeometry.allowWidgetOverlap = on
        WorkspaceGeometry.allowPlacementOverlap = on
    }

    private fun widget(top: Int, height: Int, units: Int = 1, provider: String = "clock/.Clock") = LauncherItem(
        id = "widget", itemType = ItemType.WIDGET, widgetProvider = provider, cellY = top,
        spanX = cols * units, spanY = height, unitsX = units, unitsY = units, overhangs = units > 1
    )

    private fun freeCell(vararg items: LauncherItem) =
        WorkspaceGeometry.findFreeCell(LauncherModel(items = items.toList()), 0, 1, 1, cols, rows)

    @Test
    fun itIsBelowAWidget() = assertEquals(0 to 2, freeCell(widget(top = 0, height = 2)))

    // Half a cell above the first row, and so half a cell into the third.
    @Test
    fun itIsBelowAFinePositionedOne() {
        val fine = WidgetUnits.FINE
        assertEquals(0 to 2, freeCell(widget(top = -fine / 2, height = 2 * fine, units = fine)))
        // A tenth into it is enough to be seen over an icon.
        assertEquals(0 to 3, freeCell(widget(top = fine / 10, height = 2 * fine, units = fine)))
        // A tap's nudge isn't.
        assertEquals(0 to 2, freeCell(widget(top = fine / 100, height = 2 * fine, units = fine)))
    }

    @Test
    fun aPageFullOfWidgetsHasNone() = assertNull(freeCell(widget(top = 0, height = rows)))

    @Test
    fun aBackgroundPanelIsThereToHaveIconsOnIt() {
        val panel = widget(top = 0, height = 2, provider = "com.jwlei.nebula/${BlurPanels.PROVIDER_CLASS}")
        assertEquals(0 to 0, freeCell(panel))
    }

    @Test
    fun aPlacePickedByHandMayStillBeOverOne() {
        val model = LauncherModel(items = listOf(widget(top = 0, height = 2)))
        assertTrue(WorkspaceGeometry.isAreaFree(model, 0, WorkspaceGeometry.cellRect(0, 0, 1, 1), cols, rows))
    }
}
