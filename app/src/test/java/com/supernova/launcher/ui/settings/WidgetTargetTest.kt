package com.supernova.launcher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// A widget's page is opened, and kept through a recreate, by its key; a
// folder's key is no widget's.
class WidgetTargetTest {

    @Test
    fun aKeyNamesTheWidgetAndItsItem() {
        val back = WidgetTarget.fromKey(WidgetTarget("item:with:colons", 42).key())!!
        assertEquals(42, back.widgetId)
        assertEquals("item:with:colons", back.itemId)
    }

    @Test
    fun otherKeysAreNoWidgets() {
        assertNull(WidgetTarget.fromKey(null))
        assertNull(WidgetTarget.fromKey("item:abc"))
        assertNull(WidgetTarget.fromKey("widget:x:abc"))
        assertNull(WidgetTarget.fromKey("widget:5:"))
    }
}
