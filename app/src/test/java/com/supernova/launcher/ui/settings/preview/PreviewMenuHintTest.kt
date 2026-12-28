package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.MenuAnimation
import com.supernova.launcher.ui.MenuHintLook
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
        preview.follow(bar.copy(popupActionIcons = true))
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
        assertFalse(animates(rows.copy(badges = !rows.badges)))
        assertFalse(animates(rows.copy(badges = !rows.badges, popupActionIcons = true)))
        assertFalse(animates(null))
    }

    @Test
    fun aRowThatChangesTheMenusLookIsToldOnce() {
        val preview = PreviewMenuHint()
        fun changedBy(next: LauncherPrefs?) = preview.also { it.follow(next) }.changedRow
        assertEquals(0, changedBy(prefs))
        assertEquals(R.string.menu_hint_look, changedBy(bar))
        assertEquals(0, changedBy(bar))
        assertEquals(R.string.popup_action_icons, changedBy(bar.copy(popupActionIcons = true)))
        // What the menu does, not how it looks.
        assertEquals(0, changedBy(bar.copy(popupActionIcons = true, badges = !bar.badges)))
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
