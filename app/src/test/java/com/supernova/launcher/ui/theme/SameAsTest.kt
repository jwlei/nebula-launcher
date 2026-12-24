package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A surface with its own style drawn as another picked for it
// (StyleConfig.sameAs): the drawer dock as the home dock.
class SameAsTest {

    private val red = SurfaceStyle(surface = ColorSpec(fixed = "#FF800000"), borderWidth = 2)
    private val blue = SurfaceStyle(surface = ColorSpec(fixed = "#FF000080"))
    private val dockOwn = StyleConfig().withOwn(SurfaceId.DOCK, true).with(SurfaceId.DOCK, red)

    @Test
    fun itIsDrawnAsThePickedSurfaceWithItsOwnStyleKept() {
        val mine = dockOwn.withOwn(SurfaceId.DRAWER_DOCK, true).with(SurfaceId.DRAWER_DOCK, blue)
        val config = mine.withSameAs(SurfaceId.DRAWER_DOCK, SurfaceId.DOCK)

        assertTrue(config.isOwn(SurfaceId.DRAWER_DOCK))
        assertEquals(SurfaceId.DOCK, config.shownAs(SurfaceId.DRAWER_DOCK))
        assertEquals(red, config.effective(SurfaceId.DRAWER_DOCK))
        // Its own style again, as it was.
        val back = config.withSameAs(SurfaceId.DRAWER_DOCK, null)
        assertEquals(blue, back.effective(SurfaceId.DRAWER_DOCK))
    }

    // A pick turns its Custom style on; with that off, it follows as before.
    @Test
    fun aPickNeedsItsOwnStyleOn() {
        val config = dockOwn.withSameAs(SurfaceId.DRAWER_DOCK, SurfaceId.DOCK)
        assertTrue(config.isOwn(SurfaceId.DRAWER_DOCK))

        val off = config.withOwn(SurfaceId.DRAWER_DOCK, false)
        assertNull(off.shownAs(SurfaceId.DRAWER_DOCK))
        assertEquals(off.effective(SurfaceId.DRAWER), off.effective(SurfaceId.DRAWER_DOCK))
    }

    // Two surfaces each the other's, or one through the surface it always
    // follows, would never end: such a pick is none.
    @Test
    fun aPickThatComesRoundIsNone() {
        val both = StyleConfig().withOwn(SurfaceId.DOCK, true).withOwn(SurfaceId.POPUP, true)
        val loop = both.copy(sameAs = mapOf(SurfaceId.DOCK to SurfaceId.POPUP, SurfaceId.POPUP to SurfaceId.DOCK))
        assertNull(loop.shownAs(SurfaceId.DOCK))
        assertNull(loop.shownAs(SurfaceId.POPUP))

        val throughDrawer = StyleConfig().withSameAs(SurfaceId.DRAWER, SurfaceId.DRAWER_DOCK)
        assertTrue(throughDrawer.leadsTo(SurfaceId.DRAWER_DOCK, SurfaceId.DRAWER))
        assertNull(throughDrawer.shownAs(SurfaceId.DRAWER))
        assertEquals(throughDrawer.styleFor(SurfaceId.DRAWER), throughDrawer.effective(SurfaceId.DRAWER))
    }

    // Started afresh, a surface wears what it was drawn with, not the style
    // it kept, and neither a pick nor what was kept is left behind for it.
    @Test
    fun startedFreshItWearsWhatItFollowedWithNothingLeftFromBefore() {
        val config = StyleConfig(
            surfaces = mapOf(SurfaceId.DOCK to red),
            general = mapOf(SurfaceGroup.PANELS to blue),
            own = emptySet(),
            sameAs = mapOf(SurfaceId.DOCK to SurfaceId.POPUP, SurfaceId.CARDS to SurfaceId.POPUP),
            kept = setOf(SurfaceId.DOCK, SurfaceId.CARDS)
        )
        val fresh = config.startedFresh(SurfaceId.DOCK)

        assertTrue(fresh.isOwn(SurfaceId.DOCK))
        assertEquals(blue, fresh.effective(SurfaceId.DOCK))
        assertEquals(mapOf(SurfaceId.CARDS to SurfaceId.POPUP), fresh.sameAs)
        assertEquals(setOf(SurfaceId.CARDS), fresh.kept)
    }

    @Test
    fun resetColorsTakesItAwayAndItIsStored() {
        val config = dockOwn.withSameAs(SurfaceId.DRAWER_DOCK, SurfaceId.DOCK)

        assertEquals(emptyMap(), config.withoutColors().sameAs)
        assertEquals(config, StyleConfig.decode(config.encode()))
    }
}
