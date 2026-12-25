package com.supernova.launcher.modes

import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

// #11: edit mode's buttons, with or without their names and in the person's
// order.
class EditBarTest {

    @Test
    fun theBarComesWithNamesInItsOwnOrderAndStoresNothing() {
        val bar = EditBar.of(LauncherPrefs())
        assertEquals(true, bar.labels)
        assertEquals(EditAction.entries, bar.actions)
        assertEquals("", EditBar.edited(LauncherPrefs()) { withOrder(EditAction.entries) }.homeScreens)
    }

    @Test
    fun aMovedButtonLandsAtItsPlaceAndReadsBack() {
        val prefs = EditBar.edited(LauncherPrefs()) { withMoved(EditAction.PAGES, 0).copy(labels = false) }
        assertEquals(
            listOf(
                EditAction.PAGES, EditAction.WIDGETS, EditAction.WALLPAPERS, EditAction.SETTINGS, EditAction.LOCK
            ),
            EditBar.of(prefs).actions
        )
        assertEquals(false, EditBar.of(prefs).labels)
    }

    // The pages' cells show until turned off, from settings kept before the
    // switch too, and with them on nothing is stored.
    @Test
    fun theCellsShowUntilTurnedOff() {
        assertEquals(true, EditBar.of(LauncherPrefs()).cells)
        assertEquals(true, HomeScreens.decode("""{"editBar":{"labels":false}}""").editBar.cells)
        val off = EditBar.edited(LauncherPrefs()) { copy(cells = false) }
        assertEquals(false, EditBar.of(off).cells)
        assertEquals("", EditBar.edited(off) { copy(cells = true) }.homeScreens)
    }

    @Test
    fun movedBackItStoresNoOrder() {
        val moved = EditBar().withMoved(EditAction.WIDGETS, 4)
        assertEquals(EditAction.WIDGETS, moved.actions.last())
        assertEquals(EditBar(), moved.withMoved(EditAction.WIDGETS, 0))
    }

    // A backup of another version: a button it knows and this one doesn't is
    // passed over, one it lacks comes last, and none is there twice.
    @Test
    fun everyButtonIsThereOnceWhateverIsStored() {
        val stored = HomeScreens.decode(
            """{"previewsInRow":true,"editBar":{"order":["LOCK","GONE","LOCK","SETTINGS"]}}"""
        )
        assertEquals(
            listOf(
                EditAction.LOCK, EditAction.SETTINGS, EditAction.WIDGETS, EditAction.WALLPAPERS, EditAction.PAGES
            ),
            stored.editBar.actions
        )
        assertEquals(true, stored.previewsInRow)
    }
}
