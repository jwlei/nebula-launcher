package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

// A bar's row: where its value goes, and what its note keeps room for.
class BarRowTest {

    @Test
    fun theValueGoesUnderATitleItDoesntFitBeside() {
        assertEquals(false, BarHeader.isUnder(room = 328, title = 200, value = 128, wasUnder = false))
        assertEquals(true, BarHeader.isUnder(room = 328, title = 200, value = 129, wasUnder = false))
    }

    // "Same as Folders · 100%", dragged to 101%.
    @Test
    fun aShorterValueStaysUnderItWhileTheBarIsHeld() {
        assertEquals(true, BarHeader.isUnder(room = 328, title = 200, value = 90, wasUnder = true))
    }

    private fun bar(at: ((LauncherPrefs, Int) -> CharSequence?)?) = SettingItem.Slider(
        R.string.folder_app_size, min = 70, max = 150, get = { 100 }, set = {}, display = { "$it" }, note = { "now" }
    ).apply { noteAt = at }

    @Test
    fun aNoteKeepsRoomForWhatItSaysAtEitherEnd() {
        val both = bar { _, size -> if (size > 134) "Shown at 134%" else "Above 100%" }
        assertEquals(listOf<CharSequence>("Above 100%", "Shown at 134%"), BarNote.texts(both, LauncherPrefs()))
        // No background: only the largest sizes have something to say.
        val one = bar { _, size -> "Shown at 134%".takeIf { size > 134 } }
        assertEquals(listOf<CharSequence>("Shown at 134%"), BarNote.texts(one, LauncherPrefs()))
        assertEquals(emptyList(), BarNote.texts(bar { _, _ -> null }, LauncherPrefs()))
        assertEquals(emptyList(), BarNote.texts(bar(null), LauncherPrefs()))
    }

    // So its line is the same before and after a drag.
    @Test
    fun theValueGoesByTheWidestItCanSay() {
        val page = bar(null)
        assertEquals(listOf<CharSequence>("70", "150"), BarHeader.texts(page, LauncherPrefs()))
        page.following = { "Same as Folders · 100%" }
        assertEquals("Same as Folders · 100%", BarHeader.texts(page, LauncherPrefs()).last())
    }
}
