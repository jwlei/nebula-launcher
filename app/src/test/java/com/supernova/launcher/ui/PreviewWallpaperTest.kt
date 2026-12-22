package com.supernova.launcher.ui

import com.supernova.launcher.ui.backdrop.BackdropStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewWallpaperTest {

    @Test
    fun aPictureOfAnotherWallpaperIsNotShown() {
        assertTrue(PreviewWallpaper.isOf(taken = 7, now = 7))
        assertFalse(PreviewWallpaper.isOf(taken = 7, now = 8))
    }

    @Test
    fun whereThePhoneDoesNotSayItIsShown() {
        assertTrue(PreviewWallpaper.isOf(taken = BackdropStore.NO_ID, now = 8))
        assertTrue(PreviewWallpaper.isOf(taken = 7, now = BackdropStore.NO_ID))
    }

    @Test
    fun theBlurIsTheSameOnEveryScreenDensity() {
        assertEquals(5, PreviewWallpaper.softRadius(3f))
        assertEquals(1, PreviewWallpaper.softRadius(0.5f))
    }
}
