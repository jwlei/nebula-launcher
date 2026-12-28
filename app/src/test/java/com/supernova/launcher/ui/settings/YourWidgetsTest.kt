package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.StackedWidget
import com.supernova.launcher.modes.HomePiece
import kotlin.test.Test
import kotlin.test.assertEquals

class YourWidgetsTest {

    private fun widget(id: Int?, page: Int = 0, cellY: Int = 0, container: ContainerType = ContainerType.WORKSPACE) =
        LauncherItem("w$id", ItemType.WIDGET, container, page = page, cellY = cellY, appWidgetId = id, label = "W$id")

    private fun ids(vararg items: LauncherItem) = YourWidgets.placed(items.toList()).map { it.widgetId }

    @Test
    fun theyComePageByPageFromTheTopAndTheDocksLast() {
        assertEquals(
            listOf(3, 1, 2, 4),
            ids(widget(4, container = ContainerType.DOCK), widget(2, page = 1), widget(1, cellY = 3), widget(3))
        )
    }

    @Test
    fun eachWidgetOfAStackIsOne() {
        val stack = widget(7, page = 2).copy(stacked = listOf(StackedWidget(8, label = "Clock"), StackedWidget(null)))

        assertEquals(
            listOf(
                YourWidgets.Placed("w7", 7, "W7", page = 2, nth = 0, stacked = 3),
                YourWidgets.Placed("w7", 8, "Clock", page = 2, nth = 1, stacked = 3)
            ),
            YourWidgets.placed(listOf(stack))
        )
    }

    @Test
    fun appsPiecesAndWidgetsStillToBeBoundHaveNoRow() {
        val piece = widget(5).copy(widgetProvider = HomePiece.LIST.provider)

        assertEquals(emptyList(), ids(LauncherItem("a", ItemType.APP), piece, widget(null)))
    }
}
