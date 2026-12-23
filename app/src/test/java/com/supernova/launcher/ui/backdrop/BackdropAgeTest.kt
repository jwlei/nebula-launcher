package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackdropAgeTest {

    @Test
    fun aPictureOfAnotherWallpaperIsNotOfThisOne() {
        assertTrue(BackdropAge.sameWallpaper(taken = 7, now = 7))
        assertFalse(BackdropAge.sameWallpaper(taken = 7, now = 8))
    }

    @Test
    fun whereThePhoneDoesNotSayItIsTakenToBe() {
        assertTrue(BackdropAge.sameWallpaper(taken = BackdropStore.NO_ID, now = 8))
        assertTrue(BackdropAge.sameWallpaper(taken = 7, now = BackdropStore.NO_ID))
    }
}
