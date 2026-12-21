package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A kind's general border is drawn on every surface that follows it, and on
// those that follow one of them; a surface's own border (StyleConfig.borders)
// is drawn over the colours it follows, part by part, until its row's reset
// takes the part back to the followed one.
class OwnBorderTest {

    private val red = "#FFFF0000"
    private val green = "#FF00FF00"
    private val panels = SurfaceStyle(surface = ColorSpec(fixed = "#FF000080"), borderWidth = 2, borderColor = red)
    private val shared = StyleConfig.EMPTY.withGeneral(SurfaceGroup.PANELS, panels)

    @Test
    fun theGeneralBorderReachesEveryFollower() {
        val windows = shared.withGeneral(SurfaceGroup.WINDOWS, SurfaceStyle(borderWidth = 1))

        // The dock follows Panels; the drawer dock and Search by index follow
        // the drawer, which follows Panels; widgets follow the cards.
        for (id in listOf(SurfaceId.DOCK, SurfaceId.DRAWER, SurfaceId.DRAWER_DOCK, SurfaceId.INDEX)) {
            assertEquals(2, windows.effective(id).borderWidth, "$id")
            assertEquals(red, windows.effective(id).borderColor, "$id")
        }
        assertEquals(1, windows.effective(SurfaceId.WIDGETS).borderWidth)
        assertEquals(1, windows.effective(SurfaceId.INDEX_TILE).borderWidth)
    }

    @Test
    fun anOwnBorderIsDrawnOverTheColoursFollowed() {
        val config = shared.withBorder(SurfaceId.DOCK, OwnBorder(width = 3, sides = BorderSides.TOP.name))

        val dock = config.effective(SurfaceId.DOCK)
        assertEquals(panels.surface, dock.surface)
        assertEquals(3, dock.borderWidth)
        assertEquals(BorderSides.TOP.name, dock.borderSides)
        // A part not set is still the general one's.
        assertEquals(red, dock.borderColor)
        // Still following: Custom style isn't on, and the others keep the general border.
        assertTrue(!config.isOwn(SurfaceId.DOCK))
        assertEquals(2, config.effective(SurfaceId.DRAWER).borderWidth)
    }

    @Test
    fun theDrawersOwnBorderReachesWhatFollowsIt() {
        val config = shared.withBorder(SurfaceId.DRAWER, OwnBorder(color = green))
            .withBorder(SurfaceId.INDEX, OwnBorder(width = 1))

        assertEquals(green, config.effective(SurfaceId.DRAWER_DOCK).borderColor)
        assertEquals(2, config.effective(SurfaceId.DRAWER_DOCK).borderWidth)
        assertEquals(green, config.effective(SurfaceId.INDEX).borderColor)
        assertEquals(1, config.effective(SurfaceId.INDEX).borderWidth)
    }

    @Test
    fun offIsStoredAsNoneOnlyWhereTheFollowedBorderHasOne() {
        val off = shared.withBorder(SurfaceId.DOCK, shared.borderSwitched(SurfaceId.DOCK, on = false))
        assertEquals(0, off.borderOf(SurfaceId.DOCK)?.width)
        assertEquals(0, off.effective(SurfaceId.DOCK).borderWidth)

        // On again is the general border, nothing of its own left.
        val on = off.withBorder(SurfaceId.DOCK, off.borderSwitched(SurfaceId.DOCK, on = true))
        assertNull(on.borderOf(SurfaceId.DOCK))
        assertEquals(shared, on)

        // With no general border, on is Thin and off sets nothing.
        val plain = StyleConfig.EMPTY
        assertEquals(SurfaceBorder.THIN_DP, plain.borderSwitched(SurfaceId.DOCK, on = true).width)
        assertNull(plain.borderSwitched(SurfaceId.DOCK, on = false).width)
    }

    @Test
    fun aResetTakesOnePartBackToTheFollowedBorder() {
        val config = shared.withBorder(SurfaceId.DOCK, OwnBorder(width = 3, color = green))

        val widthReset = config.withBorder(
            SurfaceId.DOCK, BorderPart.WIDTH.copied(requireNotNull(config.borderOf(SurfaceId.DOCK)), null)
        )
        assertEquals(2, widthReset.effective(SurfaceId.DOCK).borderWidth)
        assertEquals(green, widthReset.effective(SurfaceId.DOCK).borderColor)

        val bothReset = widthReset.withBorder(
            SurfaceId.DOCK, BorderPart.COLOR.copied(requireNotNull(widthReset.borderOf(SurfaceId.DOCK)), null)
        )
        assertEquals(shared, bothReset)
    }

    @Test
    fun anEmptyColourIsTheFaintTextInBothModes() {
        val split = panels.copy(night = ModeColors(borderColor = green))
        val over = OwnBorder(color = "").over(split)

        assertNull(over.borderColor)
        assertNull(over.inMode(night = true).borderColor)
        // Not set, both modes keep theirs.
        assertEquals(green, OwnBorder().over(split).inMode(night = true).borderColor)
    }

    @Test
    fun ownStyleHasItsOwnBorderAndStartsFromTheOneDrawn() {
        val config = shared.withBorder(SurfaceId.DOCK, OwnBorder(width = 3))

        val own = config.withOwn(SurfaceId.DOCK, true, fresh = true)
        assertEquals(3, own.effective(SurfaceId.DOCK).borderWidth)
        val edited = own.with(SurfaceId.DOCK, own.styleFor(SurfaceId.DOCK).copy(borderWidth = 1))
        assertEquals(1, edited.effective(SurfaceId.DOCK).borderWidth)
        // Following again, its own border while following is back.
        assertEquals(3, edited.withOwn(SurfaceId.DOCK, false).effective(SurfaceId.DOCK).borderWidth)
    }

    @Test
    fun drawnAsAnotherItTakesThatOnesBorder() {
        val config = shared.withBorder(SurfaceId.DRAWER_DOCK, OwnBorder(width = 0))
            .withBorder(SurfaceId.DOCK, OwnBorder(width = 3))
            .withSameAs(SurfaceId.DRAWER_DOCK, SurfaceId.DOCK)

        assertEquals(3, config.effective(SurfaceId.DRAWER_DOCK).borderWidth)
    }

    @Test
    fun anOwnBorderColourStaysOverMaterialYou() {
        val config = shared.withBorder(SurfaceId.DOCK, OwnBorder(color = green)).copy(material = true)

        assertEquals(green, MaterialOverrides.worn(config, SurfaceId.DOCK).borderColor)
        assertEquals(green, MaterialOverrides.worn(config, SurfaceId.DOCK).inMode(night = true).borderColor)
        // The drawer's general one is Material's: none picked over it.
        assertNull(MaterialOverrides.worn(config, SurfaceId.DRAWER).borderColor)
    }

    @Test
    fun anOlderConfigReadsTheSameAndOwnBordersAreStored() {
        val old = shared.with(SurfaceId.FOLDER, SurfaceStyle(borderWidth = 1))
        assertTrue("borders" !in old.encode())
        assertEquals(old, StyleConfig.decode(old.encode()))

        val config = old.withBorder(SurfaceId.DOCK, OwnBorder(width = 0, color = "", type = BorderType.FADE.name))
        assertEquals(config, StyleConfig.decode(config.encode()))
    }

    @Test
    fun resetAllColorsTakesOwnBordersAway() {
        val config = shared.withBorder(SurfaceId.DOCK, OwnBorder(width = 3))

        assertEquals(emptyMap(), config.withoutColors().borders)
    }

    @Test
    fun theBarsAndIndexLettersCanBeOutlinedButNotFaded() {
        val style = SurfaceStyle(borderWidth = 2, borderType = BorderType.FADE.name)

        for (id in listOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.LETTERS, SurfaceId.INDEX_TILE)) {
            assertEquals(2, SurfaceBorder.outline(id, SurfaceStyle(borderWidth = 2), 0).widthDp, "$id")
            assertEquals(SurfaceBorder.Outline.NONE, SurfaceBorder.outline(id, style, 0), "$id")
        }
    }
}
