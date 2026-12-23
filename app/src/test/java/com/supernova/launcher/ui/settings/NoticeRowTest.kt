package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// A row that only explains: its text in the title's place, no title for the
// settings search to find it by, and nothing at its end to tap.
class NoticeRowTest {

    @Test
    fun aNoticeSaysItsTextAndTakesNoTaps() {
        val row = noticeRow("why") as SettingItem.Row

        assertEquals(0, row.title)
        assertEquals("why", row.titleText)
        assertEquals(SettingItem.RowRole.NOTICE, row.look.role)
        assertFalse(row.look.tappable)
        assertEquals(0, row.look.end)
        assertTrue(row.shownIn(LauncherPrefs()))
    }

    @Test
    fun itShowsOnlyWhileItIsTrue() {
        val row = noticeRow("off") { !it.searchHiddenApps }

        assertTrue(row.shownIn(LauncherPrefs(searchHiddenApps = false)))
        assertFalse(row.shownIn(LauncherPrefs(searchHiddenApps = true)))
    }
}
