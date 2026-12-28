package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// When the best app match becomes the search window's top hit.
class SearchTopHitTest {

    @Test
    fun aFewLettersTheNameStartsWith() {
        assertTrue(SearchTopHit.takes("Calendar", "cal"))
        assertTrue(SearchTopHit.takes("Música", "musi"))
    }

    @Test
    fun notForAShorterQuery() = assertFalse(SearchTopHit.takes("Calendar", "ca"))

    @Test
    fun notForANameThatOnlyHoldsIt() = assertFalse(SearchTopHit.takes("Google Calendar", "cal"))

    @Test
    fun itsCardHasShortcutsUnlessEitherSwitchIsOff() {
        val prefs = LauncherPrefs(searchShortcuts = true)
        val cardOff = SearchBarConfig(finds = SearchFinds(topShortcuts = false)).encode()

        assertTrue(SearchTopHit.showsShortcuts(prefs))
        assertFalse(SearchTopHit.showsShortcuts(prefs.copy(searchBarConfig = cardOff)))
        assertFalse(SearchTopHit.showsShortcuts(prefs.copy(searchShortcuts = false)))
    }

    // A setup saved before the switch was there keeps the shortcuts.
    @Test
    fun aSetupThatDoesNotNameTheSwitchHasThemShown() {
        val older = LauncherPrefs(searchShortcuts = true, searchBarConfig = """{"finds":{"actions":false}}""")

        assertTrue(SearchTopHit.showsShortcuts(older))
    }

    @Test
    fun theCardShowsUntilItsSwitchIsOff() {
        val off = SearchBarConfig(finds = SearchFinds(topCard = false)).encode()
        assertTrue(SearchTopHit.showsCard(LauncherPrefs()))
        assertFalse(SearchTopHit.showsCard(LauncherPrefs(searchBarConfig = off)))
    }
}
