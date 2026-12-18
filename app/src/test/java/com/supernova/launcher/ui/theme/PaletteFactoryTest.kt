package com.supernova.launcher.ui.theme

import com.google.android.material.color.utilities.Hct
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The seeded palettes (Wallpaper, One colour, System before Android 12) are
// Material's HCT ramps: a tone is how light a colour looks, whatever its hue.
class PaletteFactoryTest {

    private val yellow = 0xFFFFD000.toInt()
    private val blue = 0xFF1E40C8.toInt()

    private fun toneOf(color: Int) = Hct.fromInt(color).tone

    @Test
    fun aToneLooksAsLightWhateverTheHue() {
        listOf(yellow, blue, 0xFFB3261E.toInt(), 0xFF2E7D32.toInt()).forEach { seed ->
            val palette = PaletteFactory.fromWallpaper(seed)
            listOf(10, 40, 80, 95).forEach { tone ->
                val drawn = toneOf(palette.tone(PaletteRole.PRIMARY, tone))
                assertTrue(abs(drawn - tone) < 1.5, "seed ${Integer.toHexString(seed)} tone $tone drawn at $drawn")
            }
        }
    }

    @Test
    fun theRampsRunFromBlackToWhite() {
        val ramp = PaletteFactory.fromSeed(blue).primary
        assertEquals(ToneRamp.TONES.size, ramp.size)
        assertEquals(0xFF000000.toInt(), ramp.first())
        assertEquals(0xFFFFFFFF.toInt(), ramp.last())
    }

    @Test
    fun theNeutralsAreQuieterThanThePrimary() {
        val palette = PaletteFactory.fromWallpaper(blue)
        val primary = Hct.fromInt(palette.tone(PaletteRole.PRIMARY, 50)).chroma
        val neutral = Hct.fromInt(palette.tone(PaletteRole.NEUTRAL, 50)).chroma
        assertTrue(neutral < primary / 4)
    }

    @Test
    fun aGreyOrMissingWallpaperGetsTheOneFallback() {
        val fallback = PaletteFactory.fromWallpaper(PaletteFactory.FALLBACK_SEED).primary
        assertContentEquals(fallback, PaletteFactory.fromWallpaper(null).primary)
        assertContentEquals(fallback, PaletteFactory.fromWallpaper(0xFF808080.toInt()).primary)
    }

    @Test
    fun aMutedPickStaysMutedWhereTheWallpaperIsLiftedToAndroidsChroma() {
        val muted = 0xFF8A7F70.toInt()
        val picked = Hct.fromInt(PaletteFactory.fromSeed(muted).tone(PaletteRole.PRIMARY, 40)).chroma
        val wallpaper = Hct.fromInt(PaletteFactory.fromWallpaper(muted).tone(PaletteRole.PRIMARY, 40)).chroma
        assertTrue(picked < wallpaper, "picked $picked, wallpaper $wallpaper")
    }
}
