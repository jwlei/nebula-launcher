package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.data.withSearch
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
        val prefs = LauncherPrefs(search = SearchPrefs(searchShortcuts = true))
        val cardOff = SearchBarConfig(finds = SearchFinds(topShortcuts = false)).encode()

        assertTrue(SearchTopHit.showsShortcuts(prefs))
        assertFalse(SearchTopHit.showsShortcuts(prefs.withSearch { copy(searchBarConfig = cardOff) }))
        assertFalse(SearchTopHit.showsShortcuts(prefs.withSearch { copy(searchShortcuts = false) }))
    }

    // A setup saved before the switch was there keeps the shortcuts.
    @Test
    fun aSetupThatDoesNotNameTheSwitchHasThemShown() {
        val older = LauncherPrefs(
            search = SearchPrefs(searchShortcuts = true, searchBarConfig = """{"finds":{"actions":false}}""")
        )

        assertTrue(SearchTopHit.showsShortcuts(older))
    }

    @Test
    fun theCardShowsUntilItsSwitchIsOff() {
        val off = SearchBarConfig(finds = SearchFinds(topCard = false)).encode()
        assertTrue(SearchTopHit.showsCard(LauncherPrefs()))
        assertFalse(SearchTopHit.showsCard(LauncherPrefs(search = SearchPrefs(searchBarConfig = off))))
    }
}
