package com.supernova.launcher.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.supernova.launcher.ui.DrawerIndexButton
import com.supernova.launcher.ui.DrawerSearchShow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Blur moved from whole percents to tenths, and the Search by index button
// from the tab bar into the drawer's search row: a store or backup from
// before must come out meaning what it did.
class BlurTenthsTest {

    private val dockBlur = intPreferencesKey("dock_bg_blur")
    private val converted = booleanPreferencesKey("blur_in_tenths")

    @Test
    fun `a store in percents is converted once`() = runBlocking {
        val old = mutablePreferencesOf(dockBlur to 25)
        assertTrue(BlurTenths.Migration.shouldMigrate(old))

        val new = BlurTenths.Migration.migrate(old)

        assertEquals(250, new[dockBlur])
        assertEquals(true, new[converted])
        assertFalse(BlurTenths.Migration.shouldMigrate(new))
    }

    @Test
    fun `a backup in percents reads as tenths, capped at the maximum`() {
        val prefs = BlurTenths.fromPercent(LauncherPrefs(popupBgBlur = 7, feedBgBlur = 400))

        assertEquals(70, prefs.popupBgBlur)
        assertEquals(Pref.BG_BLUR_MAX, prefs.feedBgBlur)
    }

    @Test
    fun `an index button that was on keeps showing beside the field`() = runBlocking {
        val button = stringPreferencesKey("drawer_index_button")
        val show = stringPreferencesKey("drawer_search_show")

        val had = mutablePreferencesOf(button to DrawerIndexButton.START.name)
        assertTrue(IndexButtonMove.shouldMigrate(had))
        assertEquals(DrawerSearchShow.BOTH.name, IndexButtonMove.migrate(had)[show])

        assertFalse(IndexButtonMove.shouldMigrate(mutablePreferencesOf(button to DrawerIndexButton.OFF.name)))
        assertFalse(IndexButtonMove.shouldMigrate(mutablePreferencesOf()))
    }
}
