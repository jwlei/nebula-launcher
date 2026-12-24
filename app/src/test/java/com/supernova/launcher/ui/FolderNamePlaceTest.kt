package com.supernova.launcher.ui

import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.widget.FolderWidgetSettings.HeaderAt
import com.supernova.launcher.widget.FolderWidgetSettings.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Where an open folder's name is on its card, and the room before a name in
// the middle of its row.
class FolderNamePlaceTest {

    private val foot = FolderNamePlace(top = false, side = Side.START, large = false)

    private fun place(at: HeaderAt?, open: FolderOpen? = null, largeTitle: Boolean = false, shown: Boolean = true) =
        FolderNamePlace.of(FolderLook(open = open, nameAt = at), largeTitle, shown)

    // The private space's and the locked apps' cards.
    @Test
    fun aCardThatSaysNoPlaceHasItsNameAtTheFoot() {
        assertEquals(foot, place(null))
        assertEquals(foot, place(HeaderAt.BOTTOM_START))
    }

    @Test
    fun theNameGoesWhereItIsSetHoweverTheFolderOpens() {
        for (open in FolderOpen.entries) {
            for (at in HeaderAt.entries) {
                assertEquals(FolderNamePlace(at.top, at.side, large = false), place(at, open))
            }
        }
    }

    // Large title is the name above the apps: it goes there from the foot,
    // on the side it had.
    @Test
    fun largeTitleTakesTheNameToTheTopAndKeepsItsSide() {
        for (at in HeaderAt.entries) {
            val large = place(at, FolderOpen.IMMERSIVE, largeTitle = true)
            assertEquals(FolderNamePlace(top = true, side = at.side, large = true), large)
        }
        assertTrue(place(null, FolderOpen.IMMERSIVE, largeTitle = true).top)
    }

    // Left on from when folders filled the screen, it does nothing.
    @Test
    fun largeTitleIsForAFolderThatFillsTheScreen() {
        for (open in FolderOpen.entries - FolderOpen.IMMERSIVE) {
            assertEquals(foot, place(HeaderAt.BOTTOM_START, open, largeTitle = true))
        }
    }

    @Test
    fun aNameThatIsNotShownTakesNoRoomAtTheTop() {
        assertEquals(foot, place(HeaderAt.TOP_CENTER, shown = false))
        assertFalse(place(HeaderAt.TOP_END, FolderOpen.IMMERSIVE, largeTitle = true, shown = false).top)
    }

    // A row 300 wide with 60 of count and buttons: the field has 240.
    @Test
    fun aNameInTheMiddleIsInTheCardsMiddle() {
        val lead = FolderTitleRow.lead(field = 240, after = 60, name = 100)
        assertEquals(60, lead)
        assertEquals(300 / 2, lead + (240 - lead) / 2)
    }

    @Test
    fun aLongNameHasTheWholeFieldBeforeItIsCutShort() {
        // Not all of the 60: what the name leaves of its field.
        assertEquals(20, FolderTitleRow.lead(field = 240, after = 60, name = 220))
        assertEquals(0, FolderTitleRow.lead(field = 240, after = 60, name = 240))
        assertEquals(0, FolderTitleRow.lead(field = 240, after = 60, name = 900))
        // Nothing after it: the field's middle is the card's.
        assertEquals(0, FolderTitleRow.lead(field = 300, after = 0, name = 100))
    }
}
