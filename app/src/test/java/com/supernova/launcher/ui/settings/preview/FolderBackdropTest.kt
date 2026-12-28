package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.Pref
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderBackdropTest {

    // The strip shows the screen beside a narrow card, no more than spare,
    // and never less than the card.
    @Test
    fun theStripIsWiderThanTheCardWhereTheScreenIs() {
        assertEquals(364, FolderBackdrop.stripWidth(card = 300, screen = 400, spare = 64))
        assertEquals(400, FolderBackdrop.stripWidth(card = 380, screen = 400, spare = 64))
        assertEquals(420, FolderBackdrop.stripWidth(card = 420, screen = 400, spare = 64))
    }

    @Test
    fun aFolderStandsAtTheEdgeItIsAnchoredTo() {
        assertEquals(0 to 49, FolderBackdrop.roomAround(FolderGrow.TOP, 49))
        assertEquals(24 to 25, FolderBackdrop.roomAround(FolderGrow.CENTER, 49))
        assertEquals(49 to 0, FolderBackdrop.roomAround(FolderGrow.BOTTOM, 49))
    }

    // The window blur's 0 to 100% is the picture's 0 to its full strength,
    // both reaching Pref.BG_BLUR_MAX_DP.
    @Test
    fun blurBehindMapsOntoThePicturesScale() {
        assertEquals(0, FolderBackdrop.strength(0))
        assertEquals(Pref.BG_BLUR_MAX / 2, FolderBackdrop.strength(50))
        assertEquals(Pref.BG_BLUR_MAX, FolderBackdrop.strength(100))
        assertEquals(Pref.BG_BLUR_MAX, FolderBackdrop.strength(250))
    }
}
