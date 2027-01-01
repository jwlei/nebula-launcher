package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withBadge
import com.jwlei.nebula.data.withMenu
import com.jwlei.nebula.ui.MenuAnimation
import com.jwlei.nebula.ui.LockedLook
import com.jwlei.nebula.ui.MenuHintLook
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PreviewMenuHintTest {

    private val prefs = LauncherPrefs()
    private val off = DrawerExtras.with(prefs) { copy(menuScrollHint = false) }
    private val bar = DrawerExtras.with(prefs) { copy(menuHintLook = MenuHintLook.SCROLLBAR) }

    @Test
    fun allTheRowsShowUntilTheHintIsChanged() {
        val preview = PreviewMenuHint()
        preview.follow(prefs)
        assertFalse(preview.shown)
        preview.follow(bar)
        assertTrue(preview.shown)
        // Drawn again as it is, and turned off, it stays the short menu.
        preview.follow(bar)
        assertTrue(preview.shown)
        preview.follow(off)
        assertTrue(preview.shown)
    }

    @Test
    fun anotherChangeOrAnotherPageBringsTheRowsBack() {
        val preview = PreviewMenuHint()
        preview.follow(prefs)
        preview.follow(bar)
        preview.follow(bar.withMenu { copy(popupActionIcons = true) })
        assertFalse(preview.shown)
        preview.follow(prefs)
        preview.follow(null)
        assertFalse(preview.shown)
        preview.follow(bar)
        assertFalse(preview.shown)
    }

    @Test
    fun menuAnimationIsTheLastRowUntilAnotherIsChangedOrThePageIsLeft() {
        val rows = DrawerExtras.with(prefs) { copy(menuAnimation = MenuAnimation.ROWS) }
        val preview = PreviewMenuHint()
        fun animates(next: LauncherPrefs?) = preview.also { it.follow(next) }.animates
        assertFalse(animates(prefs))
        assertTrue(animates(rows))
        // Drawn again as it is.
        assertTrue(animates(rows))
        assertFalse(animates(rows.withBadge { copy(badges = !rows.badge.badges) }))
        assertFalse(animates(rows
            .withBadge { copy(badges = !rows.badge.badges) }
            .withMenu { copy(popupActionIcons = true) }))
        assertFalse(animates(null))
    }

    @Test
    fun theLockedRowsShowFromTheirSettingsChangeUntilTheySettle() {
        val dimmed = prefs.withMenu { copy(lockedLook = LockedLook.DIM) }
        val preview = PreviewMenuHint()
        fun locked(next: LauncherPrefs?) = preview.also { it.follow(next) }.locked
        assertFalse(locked(prefs))
        assertTrue(locked(dimmed))
        // Drawn again as it is, and then after the wait.
        assertTrue(locked(dimmed))
        preview.settle()
        assertFalse(locked(dimmed))
        // Another row's change ends it too.
        assertTrue(locked(prefs))
        assertFalse(locked(prefs.withMenu { copy(popupActionIcons = true) }))
    }

    @Test
    fun hiddenLeavesTheLockedRowsOutAndTheOthersHaveOneToShow() {
        val (remove, edit) = PreviewMenuRows.Row.REMOVE to PreviewMenuRows.Row.EDIT
        fun shown(vararg rows: PreviewMenuRows.Row) = PreviewMenuRows.Shown(false, rows.toList(), shortcut = false)
        assertEquals(shown(edit), PreviewMenuRows.locked(shown(remove, edit), hidden = true))
        assertEquals(shown(remove, edit), PreviewMenuRows.locked(shown(remove, edit), hidden = false))
        assertEquals(shown(remove, edit), PreviewMenuRows.locked(shown(edit), hidden = false))
    }

    @Test
    fun aRowThatChangesTheMenusLookIsToldOnce() {
        val preview = PreviewMenuHint()
        fun changedBy(next: LauncherPrefs?) = preview.also { it.follow(next) }.changedRow
        assertEquals(0, changedBy(prefs))
        assertEquals(R.string.menu_hint_look, changedBy(bar))
        assertEquals(0, changedBy(bar))
        assertEquals(R.string.popup_action_icons, changedBy(bar.withMenu { copy(popupActionIcons = true) }))
        // What the menu does, not how it looks.
        assertEquals(0, changedBy(bar
            .withMenu { copy(popupActionIcons = true) }
            .withBadge { copy(badges = !bar.badge.badges) }))
        val rows = DrawerExtras.with(prefs) { copy(menuAnimation = MenuAnimation.ROWS) }
        assertEquals(0, changedBy(null))
        assertEquals(0, changedBy(prefs))
        assertEquals(R.string.menu_animation, changedBy(rows))
        assertFalse(preview.shown)
        assertEquals(0, changedBy(null))
        assertEquals(0, changedBy(prefs))
        assertEquals(R.string.menu_hint, changedBy(off))
    }
}
