package com.supernova.launcher.data

import com.supernova.launcher.ui.theme.PaletteSourceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemedIconLookTest {

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()

    // The look a fresh install has stores nothing, so the pref stays empty
    // until something is changed.
    @Test
    fun theDefaultLookEncodesToNothing() {
        assertEquals("", ThemedIconLook().encode())
    }

    @Test
    fun aChangedLookComesBackFromItsJson() {
        val look = ThemedIconLook(ThemedIconLook.Source.OWN, seed = "#3366CC", plate = false)

        val encoded = look.encode()
        assertNotEquals("", encoded)
        assertEquals(look, ThemedIconLook.decode(encoded))
    }

    @Test
    fun blankOrBrokenInputReadsAsTheDefault() {
        for (stored in listOf("", "   ", "not json", "{\"plate\":")) {
            assertEquals(stored, ThemedIconLook(), ThemedIconLook.decode(stored))
        }
    }

    // A source a later version added, read by this one, falls back to the
    // default source and keeps the rest.
    @Test
    fun anUnknownSourceReadsAsTheDefaultSource() {
        val read = ThemedIconLook.decode("{\"source\":\"FROM_THE_FUTURE\",\"plate\":false}")

        assertEquals(ThemedIconLook(plate = false), read)
    }

    @Test
    fun ofReadsTheLookFromThePrefs() {
        val look = ThemedIconLook(ThemedIconLook.Source.WHITE)

        assertEquals(look, ThemedIconLook.of(LauncherPrefs(themedIconLook = look.encode())))
        assertEquals(ThemedIconLook(), ThemedIconLook.of(LauncherPrefs()))
    }

    @Test
    fun themePassesTheThemesOwnPaletteThrough() {
        val look = ThemedIconLook(ThemedIconLook.Source.THEME, seed = "#111111")

        assertEquals(PaletteSourceMode.CUSTOM to "#ABCDEF", look.palette(PaletteSourceMode.CUSTOM, "#ABCDEF"))
        assertEquals(PaletteSourceMode.WALLPAPER to "", look.palette(PaletteSourceMode.WALLPAPER, ""))
    }

    @Test
    fun systemAndWallpaperUseAndroidsTonesWhateverTheThemeUses() {
        val system = ThemedIconLook(ThemedIconLook.Source.SYSTEM)
        val wallpaper = ThemedIconLook(ThemedIconLook.Source.WALLPAPER)

        assertEquals(PaletteSourceMode.SYSTEM to "", system.palette(PaletteSourceMode.CUSTOM, "#ABCDEF"))
        assertEquals(PaletteSourceMode.WALLPAPER to "", wallpaper.palette(PaletteSourceMode.CUSTOM, "#ABCDEF"))
    }

    @Test
    fun ownColorIsACustomPaletteOfItsSeed() {
        val look = ThemedIconLook(ThemedIconLook.Source.OWN, seed = "#3366CC")

        assertEquals(PaletteSourceMode.CUSTOM to "#3366CC", look.palette(PaletteSourceMode.SYSTEM, "#ABCDEF"))
    }

    @Test
    fun whiteAndBlackHaveNoPalette() {
        for (source in listOf(ThemedIconLook.Source.WHITE, ThemedIconLook.Source.BLACK)) {
            assertNull(source.name, ThemedIconLook(source).palette(PaletteSourceMode.SYSTEM, ""))
        }
    }

    // Plate first, glyph second.
    @Test
    fun whiteAndBlackAreFixedOpaquePairs() {
        assertEquals(black to white, ThemedIconLook(ThemedIconLook.Source.WHITE).fixed())
        assertEquals(white to black, ThemedIconLook(ThemedIconLook.Source.BLACK).fixed())
    }

    @Test
    fun aSourceWithAPaletteHasNoFixedPair() {
        val withPalette = ThemedIconLook.Source.entries -
            setOf(ThemedIconLook.Source.WHITE, ThemedIconLook.Source.BLACK)
        for (source in withPalette) {
            assertNull(source.name, ThemedIconLook(source).fixed())
        }
    }
}
