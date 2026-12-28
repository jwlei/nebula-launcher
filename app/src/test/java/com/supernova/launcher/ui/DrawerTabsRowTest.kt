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
    fun centredTabsAndTheirButtonsAreInTheMiddleTogether() {
        assertEquals(at(100), places(tabs = 200))
        assertEquals(at(80, after = listOf(280)), places(tabs = 200, after = one))
        assertEquals(at(120, before = listOf(80)), places(tabs = 200, before = one))
        assertEquals(at(100, before = listOf(60), after = listOf(300)), places(tabs = 200, one, one))
        assertEquals(at(65, after = listOf(265, 305)), places(tabs = 200, after = two))
        assertEquals(at(135, before = listOf(65, 105)), places(tabs = 200, before = two))
    }

    // Issue 35, as measured on a Pixel 10 Pro XL: All, five tabs and the Sort
    // button had 134 px free before them and 2 px after.
    @Test
    fun sixTabsAndTheSortButtonHaveAsMuchRoomOnBothSides() {
        val right = Places.of(room = 1344, tabs = 1076, before = emptyList(), after = listOf(132), centered = true)
        assertEquals(at(68, after = listOf(1144)), right)
        assertEquals(68, 1344 - (1144 + 132))
        val left = Places.of(room = 1344, tabs = 1076, before = listOf(132), after = emptyList(), centered = true)
        assertEquals(at(200, before = listOf(68)), left)
    }

    // Tabs that don't fit are as wide as what the buttons leave, and scroll.
    @Test
    fun tabsThatFillTheRowBeginAtItsStart() {
        for (centered in listOf(true, false)) {
            assertEquals(at(0, after = listOf(360)), places(tabs = 360, after = one, centered = centered))
            assertEquals(at(40, before = listOf(0)), places(tabs = 360, before = one, centered = centered))
            assertEquals(at(0, after = listOf(330, 370)), places(tabs = 330, after = two, centered = centered))
            assertEquals(at(40, listOf(0), listOf(360)), places(tabs = 320, one, one, centered = centered))
        }
    }

    @Test
    fun aRightToLeftRowIsItsMirror() {
        fun left(start: Int, width: Int) = Places.fromLeft(start, width, room = 400, rtl = true)
        val row = places(tabs = 200, after = one)
        assertEquals(120, left(row.tabs, 200))
        assertEquals(80, left(row.after.single(), 40))
        assertEquals(200, left(places(tabs = 200, after = one, centered = false).tabs, 200))
        assertEquals(80, Places.fromLeft(row.tabs, 200, room = 400, rtl = false))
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
