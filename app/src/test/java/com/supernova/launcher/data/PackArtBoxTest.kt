package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// A pack's typical icon width (#458): the middle of its square icons, so a
// few circles, a tile with a hand sticking out or a wide glyph don't move it.
class PackArtBoxTest {

    private fun square(box: Float) = IconNormalizer.Footprint(box, round = false)
    private fun round(box: Float) = IconNormalizer.Footprint(box, round = true)

    @Test
    fun middleOfTheSquareIcons() {
        val pack = listOf(
            square(0.84f), square(0.85f), square(0.84f), round(0.87f), square(0.95f), round(0.88f), square(0.83f)
        )
        assertEquals(0.84f, PackArtBox.typical(pack)!!, 0.001f)
    }

    @Test
    fun oddIconsDoNotMoveIt() {
        val tiles = List(20) { square(0.84f) }
        val odd = listOf(square(0.99f), square(0.99f), square(0.99f), round(0.9f), round(0.9f))
        assertEquals(0.84f, PackArtBox.typical(tiles + odd)!!, 0.001f)
    }

    @Test
    fun aRoundPackCountsItsCirclesAsSquares() {
        val pack = listOf(round(0.9f), round(0.9f), round(0.9f), square(0.8f))
        assertEquals(0.9f / IconNormalizer.roundAllowance, PackArtBox.typical(pack)!!, 0.001f)
    }

    @Test
    fun nothingToMeasure() {
        assertNull(PackArtBox.typical(emptyList()))
    }

    // Nebula: the extent is the middle icon as it is drawn, circles at their
    // own width, so a themed plate stands as wide as a pack of circles.
    @Test
    fun theExtentCountsCirclesAtTheirOwnWidth() {
        val circles = listOf(round(0.9f), round(0.9f), round(0.9f), square(0.8f))
        val measure = PackArtBox.measured(circles)!!
        assertEquals(0.9f / IconNormalizer.roundAllowance, measure.box, 0.001f)
        assertEquals(0.9f, measure.extent, 0.001f)
    }

    @Test
    fun theExtentIsTheMiddleIconOfLineGlyphs() {
        val glyphs = listOf(square(0.7f), round(0.74f), square(0.72f), round(0.9f), square(0.6f))
        assertEquals(0.72f, PackArtBox.extent(glyphs)!!, 0.001f)
        assertNull(PackArtBox.extent(emptyList()))
        assertNull(PackArtBox.measured(emptyList()))
    }

    // It comes down to the pack's middle icon as drawn, never past an adaptive
    // icon nor to the size of a misread pack; with no pack it is as before.
    @Test
    fun aPlateIsDrawnDownToThePacksIcons() {
        fun check(case: String, fraction: Float, packShare: Float?, plateBox: Float) =
            assertEquals(case, fraction, PackArtBox.plateFraction(packShare, plateBox), 0.001f)
        check("at the shape's full width", 0.8f, packShare = 0.8f, plateBox = 1f)
        check("a narrower shape", 0.8f, packShare = 0.72f, plateBox = 0.9f)
        check("a pack wider than an adaptive icon", 1f, packShare = 1.07f, plateBox = 1f)
        check("a misread pack", 0.5f, packShare = 0.2f, plateBox = 1f)
        check("no pack", 1f, packShare = null, plateBox = 1f)
        check("a plate that can't be measured", 1f, packShare = 0.8f, plateBox = 0f)
    }

    @Test
    fun samplesSpreadOverTheWholeList() {
        val names = List(100) { "icon$it" }
        val sample = PackArtBox.spread(names, 4)
        assertEquals(listOf("icon0", "icon25", "icon50", "icon75"), sample)
        assertEquals(names.take(3), PackArtBox.spread(names.take(3), 4))
    }
}
