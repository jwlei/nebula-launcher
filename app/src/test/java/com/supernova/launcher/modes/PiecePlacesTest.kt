package com.supernova.launcher.modes

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The home screen's pieces as items: what is stored for each.
class PiecePlacesTest {

    @Test
    fun aStylesPieceGoesByItsFixedIdOnTheFirstPage() {
        val room = PieceRoom(cols = 5, rows = 6, label = { "Name of ${it.name}" })

        assertEquals(
            listOf(
                LauncherItem(
                    id = "piece-LIST", itemType = ItemType.WIDGET, page = 0, cellX = 0, cellY = 2,
                    spanX = 5, spanY = 4, widgetProvider = "nebula.piece/LIST", label = "Name of LIST"
                )
            ),
            PiecePlaces.first(LauncherMode.LIST, room)
        )
    }

    @Test
    fun aListLauncherPlacedByHandGetsAnIdOfItsOwn() {
        fun placed() = PiecePlaces.listLauncher(page = 2, cell = 1 to 3, spans = 4 to 0, label = "Apps")

        assertEquals(
            LauncherItem(
                id = "", itemType = ItemType.WIDGET, page = 2, cellX = 1, cellY = 3,
                spanX = 4, spanY = 1, widgetProvider = "nebula.piece/LIST", label = "Apps"
            ),
            placed().copy(id = "")
        )
        assertNotEquals(placed().id, placed().id)
        assertNotEquals("piece-LIST", placed().id)
    }

    @Test
    fun theSearchBarIsARowOfThePageFromEdgeToEdge() {
        val bar = LauncherItem(
            id = "piece-BAR", itemType = ItemType.WIDGET, page = 1, cellX = 0, cellY = 5,
            spanX = 5, spanY = 1, widgetProvider = "nebula.piece/BAR", label = "Search"
        )

        assertEquals(bar, PiecePlaces.bar(page = 1, row = 5, cols = 5, label = "Search"))
        // Never above the page, nor without a width.
        assertEquals(bar.copy(cellY = 0, spanX = 1), PiecePlaces.bar(page = 1, row = -1, cols = 0, label = "Search"))
    }
}
