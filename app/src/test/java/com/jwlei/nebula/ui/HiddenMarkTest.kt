package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: with Show hidden apps on, a hidden app in the drawer's list is
// marked as one (HiddenMark).
class HiddenMarkTest {

    private val hidden = setOf("0/org.games/Main")

    @Test
    fun aHiddenAppShownAmongTheRestIsMarked() {
        assertTrue(HiddenMark.marks(shown = true, hiddenApps = hidden, key = "0/org.games/Main"))
    }

    // The same app in another profile is another app.
    @Test
    fun noOtherAppIsAndNoneWhileHiddenAppsAreNotShown() {
        fun marks(shown: Boolean, key: String) = HiddenMark.marks(shown, hidden, key)
        assertFalse("an app that is not hidden", marks(shown = true, key = "0/org.mail/Main"))
        assertFalse("the same app in another profile", marks(shown = true, key = "10/org.games/Main"))
        assertFalse("while hidden apps are not shown", marks(shown = false, key = "0/org.games/Main"))
    }

    // The All tab's Show hidden apps: nothing but them, in the list's order.
    @Test
    fun theHiddenAppsAloneAreListedInTheOrderGiven() {
        val apps = listOf("0/org.zoo/Main", "0/org.mail/Main", "10/org.games/Main", "0/org.games/Main")
        fun only(hiddenApps: Set<String>) = HiddenMark.only(apps, hiddenApps) { it }
        assertEquals(listOf("0/org.zoo/Main", "0/org.games/Main"), only(hidden + "0/org.zoo/Main"))
        assertEquals("one since uninstalled", emptyList<String>(), only(setOf("0/org.gone/Main")))
        assertEquals("none hidden", emptyList<String>(), only(emptySet()))
    }
}
