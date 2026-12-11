package com.supernova.launcher.data

import com.supernova.launcher.widget.BlurPanels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A Blur panel lies under other items: it never blocks them, and a panel
// being moved fits over them (WorkspaceGeometry.isAreaFree, solveReorder).
class BlurPanelLayoutTest {

    private val cols = 5
    private val rows = 6

    private fun widget(id: String, cellX: Int, cellY: Int, provider: String) = LauncherItem(
        id = id, itemType = ItemType.WIDGET, cellX = cellX, cellY = cellY, spanX = 2, spanY = 2,
        appWidgetId = id.hashCode(), widgetProvider = provider
    )

    private val panel = widget("panel", 0, 0, "com.jwlei.nebula/${BlurPanels.PROVIDER_CLASS}")
    private val clock = widget("clock", 2, 0, "com.example/com.example.Clock")
    private val model = LauncherModel(version = CURRENT_MODEL_VERSION, items = listOf(panel, clock))

    @Test
    fun onlyThePanelProviderIsAPanel() {
        assertTrue(panel.isBlurPanel)
        assertFalse(clock.isBlurPanel)
    }

    @Test
    fun aPanelDoesNotBlockAWidgetOverIt() {
        val overPanel = WorkspaceGeometry.cellRect(0, 0, 2, 2)
        assertTrue(WorkspaceGeometry.isAreaFree(model, 0, overPanel, cols, rows, excludeIds = setOf("clock")))
        assertEquals(
            emptyList<WorkspaceGeometry.ReorderMove>(),
            WorkspaceGeometry.solveReorder(model, 0, overPanel, cols, rows, setOf("clock"))
        )
    }

    @Test
    fun aMovedPanelFitsOverAWidget() {
        val overClock = WorkspaceGeometry.cellRect(2, 0, 2, 2)
        assertTrue(WorkspaceGeometry.isAreaFree(model, 0, overClock, cols, rows, excludeIds = setOf("panel")))
        assertEquals(
            emptyList<WorkspaceGeometry.ReorderMove>(),
            WorkspaceGeometry.solveReorder(model, 0, overClock, cols, rows, setOf("panel"))
        )
    }

    @Test
    fun anOrdinaryWidgetIsStillBlocked() {
        val other = LauncherModel(version = CURRENT_MODEL_VERSION, items = listOf(clock))
        assertFalse(WorkspaceGeometry.isAreaFree(other, 0, WorkspaceGeometry.cellRect(2, 0, 1, 1), cols, rows))
    }
}
