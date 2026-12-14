package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class MenuArrowTest {

    private val menu = 560
    private val inset = 100f
    private val room = 20..500

    private fun tipOnScreen(anchorLeft: Int, anchorWidth: Int, touchX: Float): Float {
        val target = MenuArrow.target(anchorLeft, anchorWidth, menu, touchX)
        val left = MenuArrow.left(touchX.toInt(), target, inset, room)
        return left + MenuArrow.tip(target, left, menu, inset)
    }

    @Test
    fun itPointsAtTheMiddleOfTheIconWhereverTheFingerIs() {
        listOf(310f, 400f, 490f).forEach { assertEquals(400f, tipOnScreen(300, 200, it)) }
    }

    @Test
    fun itReachesAnIconInTheLastColumn() {
        assertEquals(940f, tipOnScreen(850, 180, 1000f))
        // Nearer the screen's edge than the menu's round corner lets it.
        assertEquals(960f, tipOnScreen(900, 180, 990f))
    }

    @Test
    fun onAWideRowItPointsAtTheFinger() {
        assertEquals(700f, tipOnScreen(0, 1080, 700f))
    }

    @Test
    fun withoutATouchItPointsAtTheAnchorsMiddle() {
        assertEquals(540f, MenuArrow.target(0, 1080, menu, null))
    }

    @Test
    fun theMenuStaysOnTheScreen() {
        assertEquals(20, MenuArrow.left(60, 80f, inset, room))
        assertEquals(500, MenuArrow.left(900, 1000f, inset, room))
    }

    @Test
    fun aMenuNarrowerThanItsCornersPointsFromItsMiddle() {
        assertEquals(75f, MenuArrow.tip(500f, 0, 150, inset))
    }
}
