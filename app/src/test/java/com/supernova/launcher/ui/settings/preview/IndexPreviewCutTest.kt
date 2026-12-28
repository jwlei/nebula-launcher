package com.supernova.launcher.ui.settings.preview

import kotlin.test.Test
import kotlin.test.assertEquals

// How much of the letters shows: whole rows, and only an edge of the next, over
// its letters.
class IndexPreviewCutTest {

    @Test
    fun theFirstRowIsWholeWithAnEdgeOfTheSecond() =
        assertEquals(65 + 13, IndexCut.shown(rows = 2, side = 50, gap = 15, room = 95))

    @Test
    fun lessOfTheEdgeShowsInLessRoom() = assertEquals(75, IndexCut.shown(rows = 2, side = 50, gap = 15, room = 75))

    @Test
    fun withNoRoomForAnEdgeTheRowShowsAlone() {
        assertEquals(50, IndexCut.shown(rows = 2, side = 50, gap = 15, room = 70))
        assertEquals(90, IndexCut.shown(rows = 2, side = 90, gap = 15, room = 80))
    }

    @Test
    fun allRowsShowWhereTheyFit() = assertEquals(115, IndexCut.shown(rows = 2, side = 50, gap = 15, room = 160))

    @Test
    fun smallTilesShowMoreWholeRows() = assertEquals(80 + 7, IndexCut.shown(rows = 4, side = 30, gap = 10, room = 100))
}
