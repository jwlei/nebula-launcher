package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Which of the ids Android's restore gave out the layout takes over. One left
// out is deleted by the orphan sweep, and the widget's settings with it.
class RestoredWidgetsTest {

    // 70 is live; 80 is held for an app that isn't installed yet, so Android
    // names no provider for it; 90 is some other widget's.
    private val providers = mapOf(70 to "a/.Live", 90 to "a/.Other")
    private val takenOver = RestoredWidgets.takenOver(setOf(70, 80, 90), providers::get)

    private fun widget(id: Int, provider: String) =
        LauncherItem(id = "w$id", itemType = ItemType.WIDGET, appWidgetId = id, widgetProvider = provider)

    @Test
    fun aWidgetWhoseAppIsStillToComeTakesItsNewId() {
        val model = LauncherModel(items = listOf(widget(7, "a/.Live"), widget(8, "b/.Coming")))
        val moved = RestoredWidgets.withRemappedIds(model, mapOf(7 to 70, 8 to 80), takenOver)
        assertEquals(listOf(70, 80), moved.items.map { it.appWidgetId })
        // So the sweep leaves both.
        assertEquals(setOf(70, 80), WidgetIdSources.referenced(moved, LauncherPrefs()))
    }

    // Its old id is the other's new one: both move at once, neither is lost.
    @Test
    fun aWaitingWidgetKeepsApartFromTheOneThatGotItsOldId() {
        val model = LauncherModel(items = listOf(widget(7, "a/.Live"), widget(70, "b/.Coming")))
        val moved = RestoredWidgets.withRemappedIds(model, mapOf(7 to 70, 70 to 80), takenOver)
        assertEquals(listOf(70, 80), moved.items.map { it.appWidgetId })
    }

    @Test
    fun anIdThatIsAnothersOrNotHeldHereIsLeft() {
        assertTrue(takenOver(70, "a/.Live"))
        assertFalse(takenOver(90, "a/.Live"))
        assertFalse(takenOver(100, "a/.Live"))
        assertFalse(takenOver(80, null))
    }
}
