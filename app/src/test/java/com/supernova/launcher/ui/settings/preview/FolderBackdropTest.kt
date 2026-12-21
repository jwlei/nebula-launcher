package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.Pref
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderBackdropTest {

    // Unset, the window's top two rows; never more than the apps fill.
    @Test
    fun rowsAreTwoOrTheFoldersOwnAndNoMoreThanItsApps() {
        assertEquals(2, FolderBackdrop.rows(null, apps = 9, columns = 3))
        assertEquals(1, FolderBackdrop.rows(1, apps = 9, columns = 3))
        assertEquals(3, FolderBackdrop.rows(5, apps = 9, columns = 3))
        assertEquals(1, FolderBackdrop.rows(null, apps = 2, columns = 3))
        assertEquals(1, FolderBackdrop.rows(null, apps = 0, columns = 3))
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
