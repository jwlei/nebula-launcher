package com.supernova.launcher.ui.settings.preview

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// When the long-press menu's preview has the Your speed | Normal speed pill,
// and how fast its menu opens.
class PreviewMenuSpeedTest {

    private val menu = PreviewMenuSpeed()
    private fun follow(last: Boolean = true, plays: Boolean = true, set: Float = 1f, system: Float = 0.5f) =
        menu.follow(last, plays, PreviewSpeed(set, system))

    @Test
    fun onlyWhileMenuAnimationIsTheRowChangedLast() {
        follow(last = false)
        assertFalse(menu.offersNormal)
        follow()
        assertTrue(menu.offersNormal)
        follow(last = false)
        assertFalse(menu.offersNormal)
    }

    @Test
    fun onlyWhereItPlaysAndNotAtNormalSpeed() {
        follow(system = 1f)
        assertFalse(menu.offersNormal)
        follow(plays = false)
        assertFalse(menu.offersNormal)
        follow(set = 0.5f, system = 1f)
        assertTrue(menu.offersNormal)
    }

    // The system's scale is on top of what the animators are given.
    @Test
    fun aTapPlaysItAgainAtTheOtherSpeed() {
        val played = mutableListOf<Float>()
        follow(set = 0.5f, system = 0.5f)
        assertEquals(0.5f, menu.factor)
        menu.play = { played += it }
        menu.atNormal = true
        menu.atNormal = false
        assertEquals(listOf(2f, 0.5f), played)
    }

    @Test
    fun theSpeedPickedStaysUntilAnotherRowIsChanged() {
        follow()
        menu.atNormal = true
        follow()
        assertTrue(menu.atNormal)
        assertEquals(2f, menu.factor)
        follow(last = false)
        follow()
        assertFalse(menu.atNormal)
    }
}
