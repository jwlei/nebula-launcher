package com.supernova.launcher.widget

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Whether a restore gives the widgets here another look.
class LookChangesTest {

    private fun widget(id: String, number: Int?) =
        LauncherItem(id = id, itemType = ItemType.WIDGET, appWidgetId = number, widgetProvider = "com.a/.W")

    private val big = KeptLook(clock = ClockStyle(size = 140))
    private val here = listOf(widget("clock", 7))

    private fun changes(then: List<LauncherItem>, kept: KeptLook, now: KeptLook?) =
        LookChanges.any(
            then, then.associate { "${it.id}#0" to kept }, here, listOfNotNull(now).associateBy { "clock#0" }
        )

    @Test
    fun aWidgetThatIsHereGetsTheKeptLook() {
        assertTrue(changes(here, big, null))
        assertFalse(changes(here, big, big))
        // Placed again since: the same one by its id, under another item.
        assertTrue(changes(listOf(widget("old", 7)), big, null))
        // To be bound again, in its place.
        assertTrue(changes(listOf(widget("clock", null)), big, null))
    }

    @Test
    fun whatTheKeptLookLeavesOutIsNoChange() {
        assertFalse(changes(here, big, big.copy(settings = "{}")))
    }

    @Test
    fun aWidgetThatComesWithTheBackupIsToldAsAdded() {
        assertFalse(changes(listOf(widget("news", 9)), big, null))
    }
}
