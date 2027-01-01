package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withApp
import com.jwlei.nebula.data.withHome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OneLockTest {

    private val drawerLocked = DrawerExtras.with(LauncherPrefs()) { copy(locked = true) }

    @Test
    fun locksThatDifferBothLockWhenMadeOne() {
        assertEquals(true, OneLock.joined(home = true, drawer = false))
        assertEquals(true, OneLock.joined(home = false, drawer = true))
        assertNull(OneLock.joined(home = false, drawer = false))
        assertNull(OneLock.joined(home = true, drawer = true))
    }

    // The two are saved one after the other: an action that asks both is not
    // let go on in between, to be refused by the second.
    @Test
    fun withOneLockAnActionWaitsForBoth() {
        assertFalse(OneLock.refuses(drawerLocked, asked = false))
        val one = drawerLocked.withApp { copy(oneLock = true) }
        assertTrue(OneLock.refuses(one, asked = false))
        assertFalse(OneLock.refuses(LauncherPrefs().withApp { copy(oneLock = true) }, asked = false))
        assertTrue(OneLock.refuses(LauncherPrefs().withHome { copy(desktopLocked = true) }, asked = true))
    }
}
