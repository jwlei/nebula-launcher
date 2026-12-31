package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.R
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.PopupRows
import com.jwlei.nebula.ui.settings.preview.PreviewMenuRows.Row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The long-press menu's preview shows the rows a home app's menu has, as
// Menu rows sets them: Uninstall only once it is ticked for home.
class PreviewMenuRowsTest {

    private val always = listOf(Row.ADD_TO, Row.EDIT)
    private val untouched = listOf(Row.ADD_TO, Row.RESIZE, Row.EDIT, Row.APP_INFO, Row.REMOVE)

    @Test
    fun addToHoldsTheFoldersAsAHomeAppsDoes() {
        assertEquals(listOf(R.string.existing_folder, R.string.new_folder_group), PreviewMenuRows.addTo)
    }

    @Test
    fun untouchedShowsTheHomeMenuWithItsShortcut() {
        val shown = PreviewMenuRows.of("", notifications = false)
        assertEquals(untouched, shown.rows)
        assertTrue(shown.shortcut)
        assertFalse(shown.notification)
    }

    @Test
    fun nothingTickedShowsNoShortcutAndNoExtras() {
        val shown = PreviewMenuRows.of(PopupRows.encode(emptySet()), notifications = true)
        assertEquals(always, shown.rows)
        assertFalse(shown.shortcut)
        assertTrue(shown.notification)
    }

    // Saved before shortcuts could be set off: they stay, as in the menu.
    @Test
    fun anOldNothingStillShowsTheShortcut() {
        assertTrue(PreviewMenuRows.of(PopupRows.NONE_TOKEN, notifications = false).shortcut)
    }

    @Test
    fun extrasComeAfterEditInTheMenusOrder() {
        val stored = PopupRows.encode(setOf(PopupExtraRow.SAVE_APK, PopupExtraRow.PLAY_STORE, PopupExtraRow.RELAUNCH))
        val shown = PreviewMenuRows.of(stored, notifications = false, sdk = 33)
        assertEquals(always + listOf(Row.STORE, Row.RELAUNCH, Row.SAVE_APK), shown.rows)
        assertFalse(shown.shortcut)
    }

    @Test
    fun closeAppAndRelaunchAreLeftOutFromAndroid14() {
        val stored = PopupRows.encode(setOf(PopupExtraRow.CLOSE_APP, PopupExtraRow.RELAUNCH, PopupExtraRow.SAVE_APK))
        assertEquals(always + Row.SAVE_APK, PreviewMenuRows.of(stored, notifications = false, sdk = 34).rows)
    }

    @Test
    fun uninstallIsOffUntilTickedThenEndsTheRows() {
        assertFalse(Row.UNINSTALL in PreviewMenuRows.of("", notifications = false).rows)
        val stored = PopupRows.encode(setOf(PopupExtraRow.UNINSTALL, PopupExtraRow.PLAY_STORE))
        assertEquals(always + listOf(Row.STORE, Row.UNINSTALL), PreviewMenuRows.of(stored, notifications = false).rows)
    }

    @Test
    fun aRowThatWasAlwaysThereCanBeLeftOut() {
        val stored = PopupRows.encode(PopupRows.homeDefaults - PopupExtraRow.REMOVE)
        assertEquals(untouched - Row.REMOVE, PreviewMenuRows.of(stored, notifications = false).rows)
    }

    @Test
    fun everyHomeChoiceIsShownWhenTicked() {
        val shown = PreviewMenuRows.of(PopupRows.encode(PopupRows.homeChoices.toSet()), notifications = false, sdk = 33)
        assertEquals(always.size + PopupRows.homeChoices.size - 2, shown.rows.size)
        assertTrue(shown.shortcut)
    }
}
