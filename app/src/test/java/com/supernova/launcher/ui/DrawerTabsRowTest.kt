package com.supernova.launcher.ui

import com.supernova.launcher.ui.DrawerTabsRow.Places
import kotlin.test.Test
import kotlin.test.assertEquals

// A row of 400 with buttons of 40, or of 40 and 30 where there are two.
class DrawerTabsRowTest {

    private val one = listOf(40)
    private val two = listOf(40, 30)

    private fun places(
        tabs: Int,
        before: List<Int> = emptyList(),
        after: List<Int> = emptyList(),
        centered: Boolean = true
    ) = Places.of(room = 400, tabs = tabs, before = before, after = after, centered = centered)

    private fun at(tabs: Int, before: List<Int> = emptyList(), after: List<Int> = emptyList()) =
        Places(tabs, before, after)

    @Test
    fun centredTabsAreInTheMiddleWithOrWithoutTheButtons() {
        assertEquals(at(100), places(tabs = 200))
        assertEquals(at(100, after = listOf(300)), places(tabs = 200, after = one))
        assertEquals(at(100, before = listOf(60)), places(tabs = 200, before = one))
        assertEquals(at(100, before = listOf(60), after = listOf(300)), places(tabs = 200, one, one))
        assertEquals(at(100, after = listOf(300, 340)), places(tabs = 200, after = two))
        assertEquals(at(100, before = listOf(30, 70)), places(tabs = 200, before = two))
    }

    @Test
    fun wideTabsMoveOverJustEnoughForTheButtons() {
        assertEquals(at(10, after = listOf(360)), places(tabs = 350, after = one))
        assertEquals(at(40, before = listOf(0)), places(tabs = 350, before = one))
        assertEquals(at(0, after = listOf(360)), places(tabs = 360, after = one))
        assertEquals(at(10, after = listOf(330, 370)), places(tabs = 320, after = two))
        assertEquals(at(70, before = listOf(0, 40)), places(tabs = 320, before = two))
        // One on each side leaves the tabs what is between them.
        assertEquals(at(40, before = listOf(0), after = listOf(360)), places(tabs = 320, one, one))
    }

    @Test
    fun fromTheStartTheButtonsAreStillBesideThem() {
        assertEquals(at(0, after = listOf(200)), places(tabs = 200, after = one, centered = false))
        assertEquals(at(40, before = listOf(0)), places(tabs = 200, before = one, centered = false))
        assertEquals(at(0, after = listOf(200, 240)), places(tabs = 200, after = two, centered = false))
        assertEquals(at(40, listOf(0), listOf(240)), places(tabs = 200, one, one, centered = false))
    }

    @Test
    fun aloneTheButtonsKeepToTheirEnds() {
        assertEquals(listOf(360), places(tabs = 0, after = one).after)
        assertEquals(listOf(0), places(tabs = 0, before = one).before)
        assertEquals(at(0, before = listOf(0), after = listOf(330, 370)), places(tabs = 0, one, two))
    }
}
