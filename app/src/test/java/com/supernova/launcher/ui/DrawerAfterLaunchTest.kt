package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerAfterLaunchTest {

    private val checks = mutableListOf<() -> Unit>()
    // How each close was made: true for an instant one.
    private val closes = mutableListOf<Boolean>()
    private var inFront = true
    private val drawer = DrawerAfterLaunch(
        later = { _, check -> checks += check },
        inFront = { inFront },
        close = { closes += it }
    )

    @Test
    fun theDrawerStaysUntilTheAppCoversItThenClosesAtOnce() {
        drawer.launched()
        assertFalse(drawer.staysOpen(visible = true))
        assertEquals(emptyList<Boolean>(), closes)

        drawer.covered()
        assertEquals(listOf(true), closes)
        assertTrue(drawer.staysOpen(visible = true))
        assertFalse(drawer.staysOpen(visible = false))

        // Coming back, or the late check, has nothing left to close.
        drawer.resumed()
        checks.single()()
        assertEquals(listOf(true), closes)
    }

    @Test
    fun aLaunchThatPutsNothingInFrontClosesItWithItsAnimation() {
        drawer.launched()
        checks.single()()
        assertEquals(listOf(false), closes)
    }

    @Test
    fun behindADialogItStaysUntilTheLauncherIsBack() {
        drawer.launched()
        inFront = false
        checks.single()()
        assertEquals(emptyList<Boolean>(), closes)

        drawer.resumed()
        assertEquals(listOf(false), closes)
    }

    @Test
    fun anEarlierLaunchsCheckLeavesALaterLaunchAlone() {
        drawer.launched()
        drawer.launched()
        checks.first()()
        assertEquals(emptyList<Boolean>(), closes)
        checks.last()()
        assertEquals(listOf(false), closes)
    }

    @Test
    fun aDrawerClosedOrOpenedByHandIsNotClosedAgain() {
        drawer.launched()
        drawer.forget()
        checks.single()()
        drawer.resumed()
        drawer.covered()
        assertEquals(emptyList<Boolean>(), closes)
    }

    @Test
    fun withNoLaunchFromTheDrawerNothingCloses() {
        drawer.resumed()
        drawer.covered()
        assertEquals(emptyList<Boolean>(), closes)
    }
}
