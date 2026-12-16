package com.supernova.launcher.ui

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class LabelShadowTest {

    private fun shows(
        override: Boolean? = null,
        pref: Boolean = false,
        onWallpaper: Boolean = true,
        lightText: Boolean = true,
        lightWallpaper: Boolean = true
    ) = LabelShadow.shows(override, pref, onWallpaper, lightText) { lightWallpaper }

    @Test
    fun lightLabelsOnALightWallpaperGetTheShadowWhileThePrefIsOff() {
        assertTrue(shows())
    }

    @Test
    fun aDarkWallpaperNeedsNoAutomaticShadow() {
        assertFalse(shows(lightWallpaper = false))
    }

    @Test
    fun darkLabelsAreLeftPlain() {
        assertFalse(shows(lightText = false))
    }

    @Test
    fun labelsOnAnAppSurfaceAreLeftPlain() {
        assertFalse(shows(onWallpaper = false))
    }

    @Test
    fun theOnPrefAlwaysDrawsIt() {
        assertTrue(shows(pref = true, onWallpaper = false, lightText = false, lightWallpaper = false))
    }

    @Test
    fun aSurfaceOverrideWinsEitherWay() {
        assertFalse(shows(override = false, pref = true))
        assertTrue(shows(override = true, onWallpaper = false, lightWallpaper = false))
    }

    @Test
    fun theWallpaperIsNotReadWhenItCannotMatter() {
        var reads = 0
        LabelShadow.shows(null, pref = true, onWallpaper = true, lightText = true) { reads++; true }
        LabelShadow.shows(null, pref = false, onWallpaper = false, lightText = true) { reads++; true }
        assertEquals(0, reads)
    }
}
