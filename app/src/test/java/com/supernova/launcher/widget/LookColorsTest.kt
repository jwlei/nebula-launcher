package com.supernova.launcher.widget

import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.GradientPick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// A widget look's colours on the Style sheet every surface uses (LookColors):
// the sheet opens on the look as it is, and only what moved there comes back.
class LookColorsTest {

    private val drawn = LookColors.Drawn(surface = 0xFF102030.toInt(), text = 0xFFF0E0D0.toInt())

    @Test
    fun theSheetOpensOnTheLooksColoursAndBlur() {
        val look = BlurPanelConfig(color = "#80112233", blur = 50, contentColor = "#40FFFFFF")
        val style = LookColors.style(look)
        assertEquals(ColorSpec(fixed = "#FF112233"), style.surface)
        assertEquals(0x80 / 255f, style.alpha!!, DELTA)
        assertEquals(ColorSpec(fixed = "#FFFFFFFF"), style.text)
        assertEquals(0x40 / 255f, style.textAlpha!!, DELTA)
        assertEquals(look.blur, LookColors.percentOf(style.blur!!))
        assertNull(LookColors.style(BlurPanelConfig()).textAlpha)
    }

    @Test
    fun aWallpaperGradientOpensAsOne() {
        val look = BlurPanelConfig(gradient = true, gradientIndex = 2, gradientLight = 70, gradientAngle = 90)
        val spec = LookColors.style(look).surface
        assertEquals(GradientPick(2, 70, angle = 90), look.gradientPick())
        assertEquals(listOf(2, 70, 90), listOf(spec.gradientIndex, spec.gradientLight, spec.gradientAngle))
        assertEquals(true, spec.gradient)
    }

    // Nothing moved on the sheet, nothing changes on the look.
    @Test
    fun nothingPickedLeavesTheLookAsItIs() {
        val look = BlurPanelConfig(color = "#80112233", contentColor = "#40FFFFFF")
        val opened = LookColors.style(look)
        assertEquals(look, LookColors.picked(look, look, opened, opened, drawn))
    }

    @Test
    fun aPickedBackgroundTakesTheDrawnColourAtItsOpacity() {
        val look = BlurPanelConfig(color = "#80112233")
        val opened = LookColors.style(look)
        val picked = opened.copy(surface = ColorSpec(fixed = "#FF102030"), alpha = 0.5f)
        val next = LookColors.picked(look, look, opened, picked, drawn)
        assertEquals("#80102030", next.color)
        assertEquals(look.contentColor, next.contentColor)
    }

    // A colour picked while it follows elsewhere makes them its own, from
    // the ones it wore; a blur alone keeps it following.
    @Test
    fun aColourPickedWhileFollowingMakesThemItsOwn() {
        val look = BlurPanelConfig(color = "#00000000").from(LookSource.THEME)
        val worn = look.copy(color = "#CC445566", contentColor = "#FFEEEEEE")
        val opened = LookColors.style(worn)
        val text = LookColors.picked(look, worn, opened, opened.copy(text = ColorSpec(fixed = "#FFF0E0D0")), drawn)
        assertEquals(LookSource.OWN, text.source)
        assertEquals("#CC445566", text.color)
        assertEquals("#FFF0E0D0", text.contentColor)
        val blurred = LookColors.picked(look, worn, opened, opened.copy(blur = 0), drawn)
        assertEquals(LookSource.THEME, blurred.source)
        assertEquals(0, blurred.blur)
    }

    // While it wears its folder's card, a colour picked makes the look its
    // own as it was worn, corners and blur too; a blur alone is only the
    // blur's, and the rest is still the card's.
    @Test
    fun aPickWhileWearingTheFoldersCardStartsFromIt() {
        val look = FolderCard.DEFAULT_LOOK
        val worn = look.copy(color = "#CC445566", contentColor = "#FFEEEEEE", cornerDp = 20, blur = 50)
        val opened = LookColors.style(worn)
        val text = LookColors.picked(look, worn, opened, opened.copy(text = ColorSpec(fixed = "#FFF0E0D0")), drawn)
        assertEquals(LookSource.OWN, text.source)
        assertEquals("#CC445566", text.color)
        assertEquals(listOf(20, 50), listOf(text.cornerDp, text.blur))
        assertEquals(listOf(false, false), listOf(text.cornerFollows, text.blurFollows))
        val blurred = LookColors.picked(look, worn, opened, opened.copy(blur = 0), drawn)
        assertEquals(look.copy(blur = 0, blurFollows = false), blurred)
        assertEquals(LookSource.FOLDER, blurred.source)
    }

    private companion object {
        const val DELTA = 0.001f
    }
}
