package com.jwlei.nebula.ui

import com.jwlei.nebula.data.GesturePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.settings.HoldSteps
import com.jwlei.nebula.ui.settings.UnlockSteps
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldDelayTest {

    private fun follow(menu: Int = 0, drag: Int = 0, waits: DragWaits = DragWaits.NORMAL) {
        val gestures = GesturePrefs(holdMenuMs = menu, holdDragMs = drag, dragWaits = waits)
        HoldDelay.follow(LauncherPrefs(gestures = gestures))
    }

    @After
    fun reset() = HoldDelay.follow(LauncherPrefs())

    @Test
    fun `a fresh install leaves holds to Android`() {
        follow()
        assertFalse(HoldDelay.own)
    }

    @Test
    fun `a time out of range is held to it`() {
        follow(menu = 40)
        assertTrue(HoldDelay.own)
        assertEquals(150L, HoldDelay.menuMs)
        follow(menu = 5000)
        assertEquals(750L, HoldDelay.menuMs)
    }

    @Test
    fun `a drag starts with the menu or after it, never before`() {
        follow(menu = 300)
        assertEquals(300L, HoldDelay.dragMs)
        follow(menu = 300, drag = 200)
        assertEquals(300L, HoldDelay.dragMs)
        follow(menu = 200, drag = 600)
        assertEquals(600L, HoldDelay.dragMs)
    }

    @Test
    fun `the waits of a drag go up and down together`() {
        follow(waits = DragWaits.QUICK)
        assertEquals(270L, HoldDelay.wait(450))
        follow(waits = DragWaits.NORMAL)
        assertEquals(450L, HoldDelay.wait(450))
        follow(waits = DragWaits.SLOW)
        assertEquals(675L, HoldDelay.wait(450))
    }

    @Test
    fun `a padlock has a time of its own, which a drag's waits leave alone`() {
        follow(waits = DragWaits.SLOW)
        assertEquals(600L, HoldDelay.unlockMs)
        HoldDelay.follow(LauncherPrefs(gestures = GesturePrefs(holdUnlockMs = 900)))
        assertEquals(900L, HoldDelay.unlockMs)
        assertEquals(600L, HomeDropMark.holdMs)
        HoldDelay.follow(LauncherPrefs(gestures = GesturePrefs(holdUnlockMs = 0)))
        assertEquals(200L, HoldDelay.unlockMs)
    }

    @Test
    fun `a padlock's bar goes from 200 to 1000 by 50`() {
        assertEquals((200..1000 step 50).toList(), (0..UnlockSteps.LAST).map(UnlockSteps::ms))
        (0..UnlockSteps.LAST).forEach { assertEquals(it, UnlockSteps.of(UnlockSteps.ms(it))) }
    }

    @Test
    fun `the bar goes from no time of its own through 150 to 750`() {
        assertEquals(0, HoldSteps.ms(0))
        assertEquals(150, HoldSteps.ms(1))
        assertEquals(750, HoldSteps.ms(HoldSteps.LAST))
        (0..HoldSteps.LAST).forEach { assertEquals(it, HoldSteps.of(HoldSteps.ms(it))) }
    }
}
