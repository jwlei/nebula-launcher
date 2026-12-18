package com.supernova.launcher.ui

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

    @Test
    fun anAppThatIsNotHiddenIsNot() {
        assertFalse(HiddenMark.marks(shown = true, hiddenApps = hidden, key = "0/org.mail/Main"))
    }

    // The same app in another profile is another app.
    @Test
    fun theSameAppInAnotherProfileIsNot() {
        assertFalse(HiddenMark.marks(shown = true, hiddenApps = hidden, key = "10/org.games/Main"))
    }

    @Test
    fun nothingIsMarkedWhileHiddenAppsAreNotShown() {
        assertFalse(HiddenMark.marks(shown = false, hiddenApps = hidden, key = "0/org.games/Main"))
    }
}
