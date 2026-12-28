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

    // The same app in another profile is another app.
    @Test
    fun noOtherAppIsAndNoneWhileHiddenAppsAreNotShown() {
        fun marks(shown: Boolean, key: String) = HiddenMark.marks(shown, hidden, key)
        assertFalse("an app that is not hidden", marks(shown = true, key = "0/org.mail/Main"))
        assertFalse("the same app in another profile", marks(shown = true, key = "10/org.games/Main"))
        assertFalse("while hidden apps are not shown", marks(shown = false, key = "0/org.games/Main"))
    }
}
