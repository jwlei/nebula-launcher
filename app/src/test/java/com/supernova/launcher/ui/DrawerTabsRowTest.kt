package com.supernova.launcher.ui

import com.supernova.launcher.ui.DrawerTabsRow.Places
import kotlin.test.Test
import kotlin.test.assertEquals

// A row of 400 with a button of 40.
class DrawerTabsRowTest {

    private fun places(tabs: Int, before: Boolean = false, centered: Boolean = true, button: Int = 40) =
        Places.of(room = 400, tabs = tabs, button = button, before = before, centered = centered)

    @Test
    fun centredTabsAreInTheMiddleWithOrWithoutTheButton() {
        assertEquals(100, places(tabs = 200, button = 0).tabs)
        assertEquals(Places(tabs = 100, button = 300), places(tabs = 200))
        assertEquals(Places(tabs = 100, button = 60), places(tabs = 200, before = true))
    }

    @Test
    fun wideTabsMoveOverJustEnoughForTheButton() {
        assertEquals(Places(tabs = 10, button = 360), places(tabs = 350))
        assertEquals(Places(tabs = 40, button = 0), places(tabs = 350, before = true))
        assertEquals(Places(tabs = 0, button = 360), places(tabs = 360))
    }

    @Test
    fun fromTheStartTheButtonIsStillBesideThem() {
        assertEquals(Places(tabs = 0, button = 200), places(tabs = 200, centered = false))
        assertEquals(Places(tabs = 40, button = 0), places(tabs = 200, before = true, centered = false))
    }

    @Test
    fun aloneTheButtonKeepsToItsEnd() {
        assertEquals(360, places(tabs = 0).button)
        assertEquals(0, places(tabs = 0, before = true).button)
    }
}
