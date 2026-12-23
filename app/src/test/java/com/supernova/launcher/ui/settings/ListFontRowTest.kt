package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.ui.LabelFont
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// What the List's Font row says, writes and goes back to.
class ListFontRowTest {

    private var prefs = LauncherPrefs()
    private var asked: Choice? = null
    private val row = ListFontRow(
        prefs = { prefs },
        pickChoice = { asked = it },
        label = { it?.name ?: "labels" },
        pick = { _, _, set -> set() },
        edit = { change -> prefs = HomeScreens.withList(prefs, change) }
    ).row() as SettingItem.Row

    private fun pick(font: LabelFont?) {
        row.onClick()
        val choice = assertNotNull(asked)
        choice.onPick(choice.labels.indexOf(font?.name ?: "labels"))
    }

    @Test
    fun theRowSaysAndWritesTheListsOwnFont() {
        assertEquals("labels", "${row.subtitle(prefs)}")
        val font = LabelFont.entries.last()

        pick(font)
        assertEquals(font.name, HomeScreens.list(prefs).font)
        assertEquals(font.name, "${row.subtitle(prefs)}")

        pick(null)
        assertEquals("", HomeScreens.list(prefs).font)
    }

    // Reset page counts the row and puts the labels' font back; its Undo
    // writes the font from before.
    @Test
    fun aResetGoesBackToTheLabelsFontAndItsUndoToTheOneBefore() {
        val fresh = LauncherPrefs()
        assertTrue(RowReset.pending(listOf(row), prefs, fresh).isEmpty())

        pick(LabelFont.entries.last())
        val before = prefs
        assertEquals(listOf<SettingItem>(row), RowReset.pending(listOf(row), prefs, fresh))

        assertNotNull(row.reset).apply(fresh)
        assertEquals("", HomeScreens.list(prefs).font)
        assertTrue(RowReset.pending(listOf(row), prefs, fresh).isEmpty())

        assertNotNull(row.reset).apply(before)
        assertEquals(LabelFont.entries.last().name, HomeScreens.list(prefs).font)
    }
}
