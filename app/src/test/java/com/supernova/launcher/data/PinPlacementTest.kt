package com.supernova.launcher.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PinPlacementTest {

    private val cols = 4
    private val rows = 5

    private fun block(page: Int, spanX: Int = cols, spanY: Int = rows) = LauncherItem(
        id = "block$page", itemType = ItemType.WIDGET, container = ContainerType.WORKSPACE,
        page = page, cellX = 0, cellY = 0, spanX = spanX, spanY = spanY
    )

    private fun find(model: LauncherModel, spanX: Int = 2, spanY: Int = 2) =
        PinPlacement.find(model, spanX, spanY, cols, rows)

    @Test
    fun theHomePageComesFirst() {
        val model = LauncherModel(pageCount = 3, defaultPage = 1, items = listOf(block(1, spanY = 2)))
        assertEquals(PinPlacement.Spot(1, 0, 2), find(model))
    }

    @Test
    fun aHomePageWithoutRoomLeavesItToTheFirstPageWithSome() {
        val model = LauncherModel(pageCount = 3, defaultPage = 1, items = listOf(block(0), block(1, spanY = 4)))
        assertEquals(PinPlacement.Spot(2, 0, 0), find(model))
    }

    @Test
    fun withEveryPageFullItGetsANewOne() {
        val model = LauncherModel(pageCount = 2, defaultPage = 0, items = listOf(block(0), block(1)))
        assertEquals(PinPlacement.Spot(2, 0, 0), find(model))
    }

    @Test
    fun noRoomAnywhereIsSaid() {
        val most = LauncherRepository.MAX_PAGES
        val full = LauncherModel(pageCount = most, defaultPage = 0, items = (0 until most).map(::block))
        assertNull(find(full))
        assertNull(find(LauncherModel(pageCount = 1), spanX = cols + 1))
    }
}
