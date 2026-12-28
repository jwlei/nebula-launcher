package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Returning home: the choice as it is stored, and when each icon comes in.
class ReturningHomeTest {

    @Test
    fun `nothing plays until one is picked, and an unknown name reads as none`() {
        assertEquals(ReturningHome.NONE, ReturningHome.of(LauncherPrefs()))
        assertEquals(ReturningHome.NONE, DrawerExtras.decode("""{"locked":true}""").returningHome)
        val newer = DrawerExtras.decode("""{"locked":true,"returningHome":"CONFETTI"}""")
        assertEquals(ReturningHome.NONE, newer.returningHome)
        assertTrue(newer.locked)
    }

    @Test
    fun `each is stored by its name`() {
        for (kind in ReturningHome.entries) {
            val prefs = DrawerExtras.with(LauncherPrefs()) { copy(returningHome = kind) }
            assertEquals(kind, ReturningHome.of(prefs))
        }
        val stored = DrawerExtras(returningHome = ReturningHome.ROWS_RISE).encode()
        assertEquals("""{"returningHome":"ROWS_RISE"}""", stored)
    }

    @Test
    fun `icons settle from the middle, the corners 90 ms later`() {
        assertEquals(0f, SettleTimes.lateMs(away = 0f, reach = 1000f), 0f)
        assertEquals(45f, SettleTimes.lateMs(away = 460f, reach = 1000f), 0.01f)
        assertEquals(90f, SettleTimes.lateMs(away = 920f, reach = 1000f), 0.01f)
        assertEquals(90f, SettleTimes.lateMs(away = 5000f, reach = 1000f), 0f)
        assertEquals(0f, SettleTimes.lateMs(away = 0f, reach = 0f), 0f)
    }

    @Test
    fun `they come down from 112 percent`() {
        assertEquals(1.12f, SettleTimes.scale(0f), 0.001f)
        assertEquals(1f, SettleTimes.scale(1f), 0.001f)
    }

    @Test
    fun `rows rise from the bottom one, 25 ms apart`() {
        val late = (0 until 5).map { RiseTimes.lateMs(it, rows = 5) }

        assertEquals(listOf(10f, 35f, 60f, 85f, 110f), late)
        assertEquals(10f, RiseTimes.lateMs(0, rows = 1), 0f)
    }

    @Test
    fun `a tall grid's top row waits no longer than 200 ms after the first`() {
        assertEquals(210f, RiseTimes.lateMs(19, rows = 20), 0.01f)
    }

    @Test
    fun `a row is what stands on the same line, a tall widget with the row at its foot`() {
        val feet = listOf(400, 400, 1200, 805, 798, 1200)

        assertEquals(listOf(2, 2, 0, 1, 1, 0), RiseTimes.rowsOf(feet, same = 20))
        assertEquals(emptyList<Int>(), RiseTimes.rowsOf(emptyList(), same = 20))
    }
}
