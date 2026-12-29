package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LabelPrefs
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

    // On a light wallpaper too, unless the shadow is turned on.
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

    // Nebula: the drawer's own colour, the home screen's strength under it.
    @Test
    fun aPlaceHasItsOwnShadowAndTakesTheRestFromTheHomeScreen() {
        val prefs = com.jwlei.nebula.data.LauncherPrefs(
            labels = LabelPrefs(labelShadowColor = "#FF112233", labelShadowStrength = 80)
        )
        val own = shadowLook(prefs, LabelOverride(shadowColor = "#FF445566"))
        assertEquals(0xFF445566.toInt(), own.color)
        assertEquals(80, own.strength)
        assertEquals(null, shadowLook(prefs, LabelOverride(shadowColor = "")).color)
    }

    @Test
    fun theWallpaperIsNotReadWhenItCannotMatter() {
        var reads = 0
        LabelShadow.shows(null, pref = true, onWallpaper = true, lightText = true) { reads++; true }
        LabelShadow.shows(null, pref = false, onWallpaper = false, lightText = true) { reads++; true }
        assertEquals(0, reads)
    }

    // Nebula: the strength picked scales each place's own shadow, 50 as it
    // always was and 0 none; a colour picked replaces the place's own.
    @Test
    fun theStrengthScalesAPlacesOwnShadowAndAColourReplacesIts() {
        assertEquals(3f, LabelShadow.radius(3f, 50))
        assertEquals(6f, LabelShadow.radius(3f, 100))
        assertEquals(0f, LabelShadow.radius(3f, 0))
        assertEquals(null, LabelShadow.lookOf("", 50).color)
        assertEquals(0xFF112233.toInt(), LabelShadow.lookOf("#FF112233", 50).color)
        assertEquals(100, LabelShadow.lookOf("", 400).strength)
    }

    // Nebula: a shadow fades with a see-through text (a Clock at low
    // opacity), its colour kept; past the ends it is held in.
    @Test
    fun aShadowFadesWithItsText() {
        assertEquals(0x4C112233, LabelShadow.faded(0x99112233.toInt(), 0.5f))
        assertEquals(0x99112233.toInt(), LabelShadow.faded(0x99112233.toInt(), 2f))
        assertEquals(0x00112233, LabelShadow.faded(0x99112233.toInt(), 0f))
    }
}
