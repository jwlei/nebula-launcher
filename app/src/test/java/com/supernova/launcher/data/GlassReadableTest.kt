package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassReadableTest {

    private val white = 0xFFFFFFFF.toInt()
    private val green = 0xFF1E8E3E.toInt()
    private val darkGrey = 0xFF3C4043.toInt()
    private val red = 0xFFE8453C.toInt()
    private val blue = 0xFF2F6FE0.toInt()
    private val pale = 0xFFF1F3F4.toInt()
    private val clear = 0

    // Clear glass: white at 6% (PanePainter's VEIL_CLEAR).
    private val clearPane = 0x0FFFFFFF

    // A layer of four pixels: art where given, clear elsewhere.
    private fun layer(vararg pixels: Int): IntArray = pixels

    private fun alphaOf(plate: Int?): Int = (plate ?: 0) ushr 24

    @Test
    fun aWhiteGlyphKeepsSomeOfItsGreenPlate() {
        // Phone: a white handset on green, the green cleared away.
        val plate = GlassReadable.plate(layer(white, white, clear, clear), null, green, clearPane)
        assertNotNull(plate)
        assertEquals(green and 0xFFFFFF, plate!! and 0xFFFFFF)
        assertTrue("some glass is left", alphaOf(plate) < 255)
    }

    @Test
    fun aDarkBodyKeepsSomeOfItsPalePlate() {
        // Camera: a dark grey body on a pale tile.
        val plate = GlassReadable.plate(layer(darkGrey, darkGrey, darkGrey, clear), null, pale, clearPane)
        assertTrue(alphaOf(plate) > 0)
    }

    @Test
    fun colouredArtThatReadsOnBlackAndWhiteStaysClearGlass() {
        // A logo of mid tones stands out on any wallpaper by itself.
        assertNull(GlassReadable.plate(layer(red, blue, red, blue), null, white, clearPane))
    }

    @Test
    fun theFrontIsReadOverTheBack() {
        // The back's leftover detail under a white front counts for nothing.
        val front = layer(white, white, white, white)
        val back = layer(darkGrey, darkGrey, darkGrey, darkGrey)
        val withBack = GlassReadable.plate(front, back, green, clearPane)
        assertEquals(GlassReadable.plate(front, null, green, clearPane), withBack)
    }

    @Test
    fun artTheFullPlateCannotLiftGetsTheFullPlate() {
        // White on a pale plate: nothing short of the whole plate helps.
        val plate = GlassReadable.plate(layer(white, clear, clear, clear), null, pale, clearPane)
        assertEquals(255, alphaOf(plate))
    }

    @Test
    fun aLegacyIconsWhiteArtKeepsSomeOfItsBlueDisc() {
        // Wallpapers (one picture, LegacyGlass): a white mountain and a pale
        // blue cloud, the blue disc cleared away; read as a front alone.
        val cloud = 0xFFAECBFA.toInt()
        val disc = 0xFF4285F4.toInt()
        val plate = GlassReadable.plate(layer(white, white, cloud, clear), null, disc, clearPane)
        assertEquals(disc and 0xFFFFFF, plate!! and 0xFFFFFF)
        assertTrue(alphaOf(plate) in 1..254)
    }

    @Test
    fun noArtNoPlate() {
        assertNull(GlassReadable.plate(layer(clear, clear, clear, clear), null, green, clearPane))
        assertNull(GlassReadable.plate(null, null, green, clearPane))
    }
}
