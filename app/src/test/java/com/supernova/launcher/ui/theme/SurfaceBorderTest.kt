package com.supernova.launcher.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceBorderTest {

    private val text = 0xFF112233.toInt()

    @Test
    fun widthOnlyOnTheSurfacesThatOfferOne() {
        val style = SurfaceStyle(borderWidth = 2)
        assertEquals(2, SurfaceBorder.widthDp(SurfaceId.DOCK, style))
        assertEquals(2, SurfaceBorder.widthDp(SurfaceId.FOLDER, style))
        assertEquals(2, SurfaceBorder.widthDp(SurfaceId.POPUP, style))
        assertEquals(2, SurfaceBorder.widthDp(SurfaceId.DRAWER, style))
        assertEquals(2, SurfaceBorder.widthDp(SurfaceId.CARDS, style))
        // Nebula: the bars take their kind's (Bars) on a filled bar.
        assertEquals(2, SurfaceBorder.widthDp(SurfaceId.SEARCH_BAR, style))
        // One stored for another surface goes unread: the home screen is the
        // wallpaper, and Settings is no surface of the launcher's.
        assertEquals(0, SurfaceBorder.widthDp(SurfaceId.HOME, style))
        assertEquals(0, SurfaceBorder.widthDp(SurfaceId.SETTINGS, style))
    }

    @Test
    fun widthIsHeldToTheSlidersRange() {
        assertEquals(0, SurfaceBorder.widthDp(SurfaceId.DOCK, SurfaceStyle()))
        assertEquals(SurfaceBorder.MAX_DP, SurfaceBorder.widthDp(SurfaceId.DOCK, SurfaceStyle(borderWidth = 99)))
        assertEquals(0, SurfaceBorder.widthDp(SurfaceId.DOCK, SurfaceStyle(borderWidth = -3)))
    }

    @Test
    fun aWiderOneFromBeforeIsExtraThick() {
        assertEquals(SurfaceBorder.MAX_DP, SurfaceBorder.widthDp(SurfaceId.DOCK, SurfaceStyle(borderWidth = 6)))
        assertEquals(3, SurfaceBorder.MAX_DP)
    }

    @Test
    fun eachThicknessFadesWiderThanTheOneBefore() {
        val fades = (0..SurfaceBorder.MAX_DP).map(SurfaceBorder::fadeDp)
        assertEquals(0, fades.first())
        assertTrue(fades.zipWithNext().all { (thinner, wider) -> thinner < wider })
    }

    @Test
    fun theDockFoldersAndDrawerChooseTheirSides() {
        val style = SurfaceStyle(borderWidth = 1, borderSides = "TOP")
        assertEquals(BorderSides.TOP, SurfaceBorder.sides(SurfaceId.DOCK, style))
        assertEquals(BorderSides.TOP, SurfaceBorder.sides(SurfaceId.FOLDER, style))
        assertEquals(BorderSides.TOP, SurfaceBorder.sides(SurfaceId.DRAWER, style))
        // The popup and the cards are drawn round, on every side.
        assertEquals(BorderSides.ALL, SurfaceBorder.sides(SurfaceId.POPUP, style))
        assertEquals(BorderSides.ALL, SurfaceBorder.sides(SurfaceId.CARDS, style))
    }

    @Test
    fun sidesReadLeniently() {
        assertEquals(BorderSides.ALL, BorderSides.of(null))
        assertEquals(BorderSides.ALL, BorderSides.of("SIDEWAYS"))
        assertEquals(BorderSides.TOP_BOTTOM, BorderSides.of("TOP_BOTTOM"))
    }

    @Test
    fun sidesAloneMakeTheStyleNonEmpty() {
        assertTrue(!SurfaceStyle(borderSides = "TOP").isEmpty())
    }

    @Test
    fun withoutAColourItIsTheTextFaint() {
        val expected = (SurfaceBorder.DEFAULT_ALPHA shl 24) or 0x112233
        assertEquals(expected, SurfaceBorder.color(SurfaceStyle(), text))
        // An unreadable one falls back the same way.
        assertEquals(expected, SurfaceBorder.color(SurfaceStyle(borderColor = "red"), text))
    }

    @Test
    fun aPickedColourIsUsedAsWritten() {
        assertEquals(0x80FF0000.toInt(), SurfaceBorder.color(SurfaceStyle(borderColor = "#80FF0000"), text))
        // Six digits are solid.
        assertEquals(0xFF00FF00.toInt(), SurfaceBorder.color(SurfaceStyle(borderColor = "#00FF00"), text))
    }

    @Test
    fun aBorderMakesTheStyleNonEmptyAndSurvivesARoundTrip() {
        val style = SurfaceStyle(borderWidth = 3, borderColor = "#FF123456")
        assertTrue(!style.isEmpty())
        val config = StyleConfig.EMPTY.with(SurfaceId.DOCK, style)
        assertEquals(style, StyleConfig.decode(config.encode()).styleFor(SurfaceId.DOCK))
    }

    @Test
    fun aFadeIsKeptWhereThereIsAnEdgeToFade() {
        val style = SurfaceStyle(borderWidth = 1, borderType = "FADE")
        assertTrue(SurfaceBorder.outline(SurfaceId.DOCK, style, text).fades)
        assertTrue(SurfaceBorder.outline(SurfaceId.POPUP, style, text).fades)
        // The drawer fills the screen: following a faded style, it has no border.
        assertEquals(SurfaceBorder.Outline.NONE, SurfaceBorder.outline(SurfaceId.DRAWER, style, text))
    }

    @Test
    fun aFadeNeedsTheBorderOn() {
        assertTrue(!SurfaceBorder.fades(SurfaceId.DOCK, SurfaceStyle(borderType = "FADE")))
        assertTrue(!SurfaceStyle(borderType = "FADE").isEmpty())
    }

    @Test
    fun anUnknownTypeIsALine() {
        assertEquals(BorderType.LINE, BorderType.of(null))
        assertEquals(BorderType.LINE, BorderType.of("DOTTED"))
    }
}
