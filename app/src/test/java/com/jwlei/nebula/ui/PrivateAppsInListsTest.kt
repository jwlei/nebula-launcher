package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrivacyPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Private apps show only in their own card: the Hidden apps and Badged apps
// pickers, in Settings and the drawer's menu, list the others (AppLock).
class PrivateAppsInListsTest {

    private val maps = LaunchableApp("a", "a.A", "Maps")
    private val bank = LaunchableApp("b", "b.B", "Bank")
    private val space = LaunchableApp("c", "c.C", "Notes", privateSpace = true)
    private val key = { app: LaunchableApp -> "${app.userSerial}/${app.packageName}/${app.className}" }

    @Test
    fun aPickerListsNeitherPrivateAppsNorThePrivateSpace() {
        val prefs = LauncherPrefs(privacy = PrivacyPrefs(lockedApps = setOf("0/b/b.B")))
        assertEquals(listOf(maps), AppLock.pickable(listOf(maps, bank, space), prefs, key))
    }

    @Test
    fun badgedAppsKeepsAPrivateAppAsItWas() {
        // Nothing stored badges every app; unticking Maps leaves the private
        // one badged, though the picker never showed it.
        val every = setOf("0/a/a.A", "0/b/b.B")
        assertEquals(setOf("0/b/b.B"), BadgedApps.stored(every - "0/a/a.A", every))
        assertEquals(emptySet(), BadgedApps.stored(every, every))
    }

    @Test
    fun anAppBadgesWhilePickedOrWhileNothingIsStored() {
        assertTrue(BadgedApps.shows(emptySet(), "0/a/a.A"))
        assertTrue(BadgedApps.shows(setOf("0/a/a.A"), "0/a/a.A"))
        assertFalse(BadgedApps.shows(setOf("0/b/b.B"), "0/a/a.A"))
    }
}
