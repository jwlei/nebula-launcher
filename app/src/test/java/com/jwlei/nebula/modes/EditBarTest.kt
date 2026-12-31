package com.jwlei.nebula.modes

import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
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
        assertEquals("", EditBar.edited(LauncherPrefs()) { withOrder(EditAction.entries) }.home.homeScreens)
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

    // #14: a screen reader keeps Done, the labelled way out.
    @Test
    fun theTitleAndDoneCanBeHiddenButNotDoneFromAScreenReader() {
        assertEquals(true, EditBar().title)
        assertEquals(true, EditBar().showsDone(exploring = false))
        val hidden = EditBar.of(EditBar.edited(LauncherPrefs()) { copy(title = false) })
        assertEquals(false, hidden.title)
        assertEquals(false, hidden.showsDone(exploring = false))
        assertEquals(true, hidden.showsDone(exploring = true))
    }

    // Some builds kept a switch for the grid's cells here (edit_cells): a setup
    // saved by one keeps its names and order, and loses that at the next change.
    @Test
    fun aStoredSwitchForTheCellsIsPassedOver() {
        for (cells in listOf(true, false)) {
            val stored = LauncherPrefs(
                home = HomePrefs(
                    homeScreens = """{"editBar":{"labels":false,"order":["PAGES","LOCK"],"cells":$cells}}"""
                )
            )
            assertEquals(EditBar(labels = false, order = listOf("PAGES", "LOCK")), EditBar.of(stored))
            assertEquals(
                """{"editBar":{"order":["PAGES","LOCK"]}}""",
                EditBar.edited(stored) { copy(labels = true) }.home.homeScreens
            )
        }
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
