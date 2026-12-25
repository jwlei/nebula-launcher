package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.settings.preview.PreviewMenuRows.Row
import com.supernova.launcher.ui.settings.preview.PreviewMenuRows.Shown
import kotlin.test.Test
import kotlin.test.assertEquals

// The few rows the long-press menu's preview has at rest.
class PreviewMenuPickTest {

    private val always = listOf(Row.REMOVE, Row.NEW_FOLDER, Row.APP_INFO, Row.EDIT)
    private val pick = PreviewMenuPick()

    @Test
    fun fiveInAll() {
        val all = Shown(notification = false, always + Row.STORE + Row.UNINSTALL, shortcut = false)
        assertEquals(always + Row.STORE, pick.few(all).rows)
        assertEquals(always, pick.few(all.copy(shortcut = true)).rows)
        val both = pick.few(all.copy(notification = true, shortcut = true))
        assertEquals(always.take(3), both.rows)
        assertEquals(true to true, both.notification to both.shortcut)
    }

    @Test
    fun aRowJustTickedIsAmongThemInItsPlace() {
        pick.few(Shown(notification = false, always, shortcut = true))
        val ticked = Shown(notification = false, always + Row.SAVE_APK, shortcut = true)
        val shown = always.take(3) + Row.SAVE_APK
        assertEquals(shown, pick.few(ticked).rows)
        // Drawn again as it is.
        assertEquals(shown, pick.few(ticked).rows)
        pick.leave()
        assertEquals(always, pick.few(ticked).rows)
    }
}
