package com.supernova.launcher.widget

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.StackedWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: a widget's look and a Clock's style through a backup, and through
// Android's own restore (KeptLooks).
class KeptLooksTest {

    private val glass = BlurPanelConfig(blur = 40)
    private val tinted = BlurPanelConfig(blur = 0, contentColor = "#FF112233")
    private val big = ClockStyle(size = 150)

    private fun widget(id: String, widgetId: Int?, vararg stacked: Int?) = LauncherItem(
        id = id, itemType = ItemType.WIDGET, container = ContainerType.WORKSPACE,
        appWidgetId = widgetId, widgetProvider = "org.clock/.Provider",
        stacked = stacked.map { StackedWidget(it, "org.other/.Provider") }
    )

    @Test
    fun aBackupKeepsEachWidgetsLookByItsPlace() {
        val items = listOf(widget("clock", 7), widget("stack", 8, 9), widget("plain", 10))
        val kept = KeptLooks.collect(items, mapOf(7 to glass, 9 to tinted)::get, mapOf(7 to big)::get)
        assertEquals(
            mapOf("clock#0" to KeptLook(glass, big), "stack#1" to KeptLook(tinted)),
            kept
        )
    }

    @Test
    fun aWidgetWithNoIdHasNothingToKeep() {
        assertTrue(KeptLooks.collect(listOf(widget("gone", null)), { glass }, { big }).isEmpty())
    }

    @Test
    fun aRestoredLookGoesToTheBoundWidgetOrWaitsForItsBind() {
        val kept = mapOf(
            "clock#0" to KeptLook(glass, big), "stack#1" to KeptLook(tinted), "removed#0" to KeptLook(glass)
        )
        // The clock is still bound here; the stack's second widget is not.
        val sorted = KeptLooks.sorted(listOf(widget("clock", 21), widget("stack", 22, null)), kept)
        assertEquals(mapOf(21 to KeptLook(glass, big)), sorted.bound)
        assertEquals(mapOf("stack#1" to KeptLook(tinted)), sorted.waiting)
    }

    @Test
    fun aLookFollowsItsWidgetToItsNewId() {
        assertEquals(mapOf(12 to "a", 30 to "c"), KeptLooks.moved(mapOf(3 to "a", 30 to "c"), mapOf(3 to 12)))
    }

    @Test
    fun newIdsThatWereOtherWidgetsOldIdsMoveTogether() {
        // 1 -> 2 and 2 -> 3: moved one after the other, 1's look would land on 3.
        assertEquals(
            mapOf(2 to "first", 3 to "second"),
            KeptLooks.moved(mapOf(1 to "first", 2 to "second"), mapOf(1 to 2, 2 to 3))
        )
    }

    @Test
    fun aLookLeftUnderAnotherWidgetsNewIdGoes() {
        // Widget 5 didn't come over; 5 is now the id of what was widget 1.
        assertEquals(emptyMap<Int, String>(), KeptLooks.moved(mapOf(5 to "stale"), mapOf(1 to 5)))
    }
}
