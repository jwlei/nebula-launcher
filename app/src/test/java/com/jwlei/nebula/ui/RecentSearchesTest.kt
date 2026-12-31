package com.jwlei.nebula.ui

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentSearchesTest {

    private val fresh = LauncherPrefs()

    // What a setup from before stored: history and private keyboard mode.
    private fun stored(vararg pairs: Pair<String, Boolean>): LauncherPrefs = LauncherPreferences.decode(
        mutablePreferencesOf(*pairs.map { (key, on) -> booleanPreferencesKey(key) to on }.toTypedArray())
    )

    private fun backup(json: String): LauncherPrefs = Json.decodeFromString(json)

    @Test
    fun aNewInstallKeepsNothingUntilItIsTurnedOn() {
        assertFalse(RecentSearches.kept(fresh))

        val on = RecentSearches.keeping(fresh, on = true)
        assertTrue(RecentSearches.kept(on))
        // The keyboard is still asked not to learn.
        assertTrue(on.search.searchPrivateKeyboard)
        assertFalse(RecentSearches.kept(RecentSearches.keeping(on, on = false)))
    }

    @Test
    fun lettingTheKeyboardLearnStartsNoHistory() {
        val learns = RecentSearches.learning(fresh, on = true)

        assertFalse(learns.search.searchPrivateKeyboard)
        assertFalse(RecentSearches.kept(learns))
        assertFalse(RecentSearches.kept(RecentSearches.learning(learns, on = false)))
    }

    @Test
    fun aHistoryStaysAsTheKeyboardIsToldToForget() {
        val both = LauncherPrefs(search = SearchPrefs(searchHistory = true, searchPrivateKeyboard = false))
        val private = RecentSearches.learning(both, on = false)

        assertTrue(private.search.searchPrivateKeyboard)
        assertTrue(RecentSearches.kept(private))
    }

    // The update alone changes nothing: history was on by default and kept
    // nothing while the keyboard was private.
    @Test
    fun aSetupFromBeforeKeepsWhatItKept() {
        assertFalse(RecentSearches.kept(stored()))
        assertFalse(RecentSearches.kept(stored("search_history" to true)))
        assertFalse(RecentSearches.kept(stored("search_history" to true, "search_private_keyboard" to true)))
        assertFalse(RecentSearches.kept(stored("search_history" to false, "search_private_keyboard" to false)))
        assertTrue(RecentSearches.kept(stored("search_private_keyboard" to false)))
        assertTrue(RecentSearches.kept(stored("search_history" to true, "search_private_keyboard" to false)))
    }

    @Test
    fun aRestoredOlderBackupKeepsWhatItKept() {
        assertFalse(RecentSearches.kept(backup("""{"searchHistory":true,"searchPrivateKeyboard":true}""")))
        assertTrue(RecentSearches.kept(backup("""{"searchHistory":true,"searchPrivateKeyboard":false}""")))
    }

    @Test
    fun eitherSwitchIsStoredWhole() {
        val written = RecentSearches.writes(RecentSearches.keeping(fresh, on = true))

        assertTrue(RecentSearches.kept(LauncherPreferences.applied(fresh, written)))
    }
}
