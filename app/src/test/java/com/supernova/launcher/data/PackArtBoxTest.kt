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

    // A plate drawn at the icon shape's full width comes down to the pack's
    // middle icon as drawn.
    @Test
    fun aPlateIsDrawnDownToThePacksIcons() {
        assertEquals(0.8f, PackArtBox.plateFraction(0.8f, 1f), 0.001f)
        assertEquals(0.8f, PackArtBox.plateFraction(0.72f, 0.9f), 0.001f)
    }

    // It never grows past an adaptive icon, nor shrinks to a misread pack.
    @Test
    fun aPlateKeepsWithinItsBounds() {
        assertEquals(1f, PackArtBox.plateFraction(1.07f, 1f), 0.001f)
        assertEquals(0.5f, PackArtBox.plateFraction(0.2f, 1f), 0.001f)
    }

    // With no pack, or one that can't be measured, it is drawn as before.
    @Test
    fun noPackLeavesThePlateAsItIs() {
        assertEquals(1f, PackArtBox.plateFraction(null, 1f), 0.001f)
        assertEquals(1f, PackArtBox.plateFraction(0.8f, 0f), 0.001f)
    }

    @Test
    fun samplesSpreadOverTheWholeList() {
        val names = List(100) { "icon$it" }
        val sample = PackArtBox.spread(names, 4)
        assertEquals(listOf("icon0", "icon25", "icon50", "icon75"), sample)
        assertEquals(names.take(3), PackArtBox.spread(names.take(3), 4))
    }
}
