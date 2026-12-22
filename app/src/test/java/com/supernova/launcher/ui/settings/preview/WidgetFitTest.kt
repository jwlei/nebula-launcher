package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.theme.WidgetRoom
import com.supernova.launcher.ui.settings.preview.WidgetFit.Box
import com.supernova.launcher.ui.settings.preview.WidgetFit.Room
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetFitTest {

    // The size told to a widget is the room inside its padding at its zoom:
    // the view is that, enlarged by the zoom, with its padding round it.
    @Test
    fun theToldSizeGivesTheViewAtItsZoomAndPadding() {
        val view = WidgetFit.reported(200, 100, density = 2f, scale = 1.5f, padding = Box(16, 8))
        assertEquals(Box(616, 308), view)
    }

    @Test
    fun noToldSizeGivesNone() {
        assertNull(WidgetFit.reported(0, 100, 2f, 1f, Box(0, 0)))
        assertNull(WidgetFit.reported(200, 0, 2f, 1f, Box(0, 0)))
    }

    // The cell is the view and its margins; a new margin takes its room
    // out of the same cell, as on the home screen.
    @Test
    fun marginsComeOutOfTheSameCell() {
        val cell = WidgetFit.cell(Box(400, 200), Room(side = 10, top = 4, bottom = 6))
        assertEquals(Box(420, 210), cell)
        assertEquals(Box(380, 190), WidgetFit.inside(cell, Room(side = 20, top = 10, bottom = 10)))
        assertEquals(Box(400, 200), WidgetFit.inside(cell, Room(10, 4, 6)))
    }

    // In a stack the view has the stack's padding round it, inside the margins.
    @Test
    fun aStacksPaddingIsPartOfTheCell() {
        val stack = WidgetFit.stack(Box(400, 200), inset = 8)
        assertEquals(Box(416, 216), stack)
        assertEquals(Box(400, 200), WidgetFit.stack(Box(400, 200), inset = 0))
        val cell = WidgetFit.cell(stack, Room(side = 10, top = 4, bottom = 6))
        assertEquals(stack, WidgetFit.inside(cell, Room(10, 4, 6)))
    }

    @Test
    fun marginsLeaveTheViewAPixelAtLeast() {
        assertEquals(Box(1, 1), WidgetFit.inside(Box(40, 40), Room(30, 30, 30)))
    }

    @Test
    fun marginsInDpAreMadePixels() {
        assertEquals(Room(5, 8, 3), Room.of(WidgetRoom(side = 2, top = 3, bottom = 1), density = 2.625f))
    }

    // Shrunk by the tighter side to fit; never enlarged.
    @Test
    fun theCellIsShrunkToFitAndNeverEnlarged() {
        assertEquals(0.5f, WidgetFit.scale(Box(1000, 200), 500, 400), 0.0001f)
        assertEquals(0.25f, WidgetFit.scale(Box(400, 1600), 500, 400), 0.0001f)
        assertEquals(1f, WidgetFit.scale(Box(100, 50), 500, 400), 0.0001f)
    }

    @Test
    fun noRoomOrNoCellLeavesItsSize() {
        assertEquals(1f, WidgetFit.scale(Box(0, 50), 500, 400), 0.0001f)
        assertEquals(1f, WidgetFit.scale(Box(100, 50), 0, 400), 0.0001f)
    }
}
