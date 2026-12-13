package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentSearchesTest {

    @Test
    fun searchesAreKeptOnlyWhileTheKeyboardMayLearn() {
        val learning = LauncherPrefs(searchHistory = true, searchPrivateKeyboard = false)

        assertTrue(RecentSearches.kept(learning))
        assertFalse(RecentSearches.kept(learning.copy(searchPrivateKeyboard = true)))
        assertFalse(RecentSearches.kept(learning.copy(searchHistory = false)))
    }
}
