package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Nebula: the colours of its own a tile's plate can have (LauncherItem.tileStyle).
class TileBackgroundTest {

    private val prefs = LauncherPrefs()
    private val blue = SurfaceStyle(
        surface = ColorSpec(fixed = "#FF3282CC"), alpha = 0.5f, blur = 40,
        cornerRadii = List(4) { 8f }, borderWidth = 2
    )

    @Test
    fun onlyTheColoursOpacityAndBlurAreThePlates() {
        val own = TileBackground.picked(prefs, blue)!!
        assertEquals(blue.surface, own.surface)
        assertEquals(0.5f, own.alpha)
        assertEquals(40, own.blur)
        assertNull(own.cornerRadii)
        assertNull(own.borderWidth)
    }

    // The sheet's Default leaves no colour and the look's blur: the plate
    // follows the Widgets look again.
    @Test
    fun theSheetsDefaultIsTheWidgetsLookAgain() {
        assertNull(TileBackground.picked(prefs, SurfaceStyle(blur = BackdropStrength.of(prefs, SurfaceId.WIDGETS))))
        assertNull(TileBackground.picked(prefs, SurfaceStyle()))
    }

    @Test
    fun aPlateWithItsOwnIsDrawnInThem() {
        val own = TileBackground.picked(prefs, blue)!!
        val drawn = StyleConfig.decode(TileBackground.prefs(prefs, own).styleConfig).effective(SurfaceId.WIDGETS)
        assertEquals(blue.surface, drawn.surface)
        assertEquals(0.5f, drawn.alpha)
        assertEquals(prefs, TileBackground.prefs(prefs, null))
    }
}
