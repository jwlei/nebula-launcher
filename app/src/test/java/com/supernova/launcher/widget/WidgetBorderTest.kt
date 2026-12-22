package com.supernova.launcher.widget

import com.supernova.launcher.ui.theme.BorderSides
import com.supernova.launcher.ui.theme.BorderType
import com.supernova.launcher.ui.theme.SurfaceBorder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// A widget look's border (WidgetBorder): a look wearing the Widgets look has
// that surface's border, and one wearing its folder's card that card's, unless
// it sets its own parts; any other look has only its own; a width of 0 is
// none even over the followed one's.
class WidgetBorderTest {

    private val shared = SurfaceBorder.Outline(2, 0x80FF0000.toInt(), type = BorderType.LINE)
    private val theme = BlurPanelConfig().from(LookSource.THEME)

    @Test
    fun aLookWearingTheWidgetsLookHasItsBorder() {
        assertEquals(shared, WidgetBorder.outline(theme, shared))
    }

    @Test
    fun aLookWithItsOwnColoursHasNoBorderButItsOwn() {
        assertEquals(SurfaceBorder.Outline.NONE, WidgetBorder.outline(BlurPanelConfig(), shared))
        val system = BlurPanelConfig().from(LookSource.SYSTEM)
        assertEquals(SurfaceBorder.Outline.NONE, WidgetBorder.outline(system, shared))
        val own = WidgetBorder.outline(BlurPanelConfig(borderWidth = 1, borderColor = "#FF00FF00"), shared)
        assertEquals(1, own.widthDp)
        assertEquals(0xFF00FF00.toInt(), own.color)
    }

    // Each part it sets goes over the followed border, the rest stays.
    @Test
    fun itsOwnPartsGoOverTheWidgetsLooksBorder() {
        assertEquals(SurfaceBorder.Outline.NONE, WidgetBorder.outline(theme.copy(borderWidth = 0), shared))
        assertEquals(shared.copy(widthDp = 3), WidgetBorder.outline(theme.copy(borderWidth = 3), shared))
        val blue = WidgetBorder.outline(theme.copy(borderColor = "#FF0000FF"), shared)
        assertEquals(shared.copy(color = 0xFF0000FF.toInt()), blue)
    }

    // With no colour from anywhere, its text's, faint: the content's, or white.
    @Test
    fun itsTypeIsItsOwnElseTheFollowedBordersElseALine() {
        val faded = shared.copy(type = BorderType.FADE)
        assertEquals(BorderType.FADE, WidgetBorder.outline(theme, faded).type)
        assertEquals(BorderType.LINE, WidgetBorder.outline(theme.copy(borderType = "LINE"), faded).type)
        val own = BlurPanelConfig(borderWidth = 2, borderType = "FADE")
        assertEquals(true, WidgetBorder.outline(own, shared).fades)
        assertEquals(BorderType.LINE, WidgetBorder.outline(BlurPanelConfig(borderWidth = 2), faded).type)
        // No width, no fade: the type alone draws nothing.
        assertEquals(SurfaceBorder.Outline.NONE, WidgetBorder.outline(BlurPanelConfig(borderType = "FADE"), shared))
    }

    @Test
    fun withoutAColourItIsTheTextsFaint() {
        val plain = WidgetBorder.outline(BlurPanelConfig(borderWidth = 1), SurfaceBorder.Outline.NONE)
        assertEquals((SurfaceBorder.DEFAULT_ALPHA shl 24) or 0xFFFFFF, plain.color)
        val ink = BlurPanelConfig(borderWidth = 1, contentColor = "#FF123456")
        val inked = WidgetBorder.outline(ink, shared.copy(widthDp = 0))
        assertEquals((SurfaceBorder.DEFAULT_ALPHA shl 24) or 0x123456, inked.color)
    }

    // As the Widgets look's: whole until a part is set, its sides kept then.
    @Test
    fun aLookWearingItsFoldersCardHasThatCardsBorder() {
        val card = shared.copy(sides = BorderSides.TOP_BOTTOM)
        val folder = FolderCard.DEFAULT_LOOK
        assertEquals(card, WidgetBorder.outline(folder, card))
        assertEquals(card.copy(widthDp = 3), WidgetBorder.outline(folder.copy(borderWidth = 3), card))
        val blue = WidgetBorder.outline(folder.copy(borderColor = "#FF0000FF"), card)
        assertEquals(card.copy(color = 0xFF0000FF.toInt()), blue)
        assertEquals(0, WidgetBorder.switched(folder, card, on = false).borderWidth)
        assertNull(WidgetBorder.switched(folder.copy(borderWidth = 0), card, on = true).borderWidth)
    }

    // The switch stores no width of its own where the followed border is
    // already on or off that way.
    @Test
    fun theSwitchStoresOnlyWhatDiffersFromTheFollowedBorder() {
        assertNull(WidgetBorder.switched(theme.copy(borderWidth = 0), shared, on = true).borderWidth)
        assertEquals(0, WidgetBorder.switched(theme, shared, on = false).borderWidth)
        assertEquals(SurfaceBorder.THIN_DP, WidgetBorder.switched(BlurPanelConfig(), shared, on = true).borderWidth)
        assertNull(WidgetBorder.switched(BlurPanelConfig(borderWidth = 2), shared, on = false).borderWidth)
    }
}
