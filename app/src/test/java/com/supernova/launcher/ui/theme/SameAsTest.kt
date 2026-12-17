package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A surface drawn as another one picked for it (StyleConfig.sameAs): the
// drawer dock as the home dock, in place of the drawer it follows.
class SameAsTest {

    private val red = SurfaceStyle(surface = ColorSpec(fixed = "#FF800000"), borderWidth = 2)
    private val dockOwn = StyleConfig().withOwn(SurfaceId.DOCK, true).with(SurfaceId.DOCK, red)

    @Test
    fun itIsDrawnAsThePickedSurface() {
        val config = dockOwn.withSameAs(SurfaceId.DRAWER_DOCK, SurfaceId.DOCK)

        assertEquals(SurfaceId.DOCK, config.shownAs(SurfaceId.DRAWER_DOCK))
        assertEquals(red, config.effective(SurfaceId.DRAWER_DOCK))
        assertFalse(config.isOwn(SurfaceId.DRAWER_DOCK))
        // Back to following the drawer.
        val back = config.withSameAs(SurfaceId.DRAWER_DOCK, null)
        assertNull(back.shownAs(SurfaceId.DRAWER_DOCK))
        assertEquals(back.effective(SurfaceId.DRAWER), back.effective(SurfaceId.DRAWER_DOCK))
    }

    // Two surfaces each the other's, or one through the surface it always
    // follows, would never end: such a pick is none.
    @Test
    fun aPickThatComesRoundIsNone() {
        val loop = StyleConfig(sameAs = mapOf(SurfaceId.DOCK to SurfaceId.POPUP, SurfaceId.POPUP to SurfaceId.DOCK))
        assertNull(loop.shownAs(SurfaceId.DOCK))
        assertNull(loop.shownAs(SurfaceId.POPUP))
        assertEquals(StyleConfig().effective(SurfaceId.DOCK), loop.effective(SurfaceId.DOCK))

        val throughDrawer = StyleConfig().withSameAs(SurfaceId.DRAWER, SurfaceId.DRAWER_DOCK)
        assertTrue(throughDrawer.leadsTo(SurfaceId.DRAWER_DOCK, SurfaceId.DRAWER))
        assertNull(throughDrawer.shownAs(SurfaceId.DRAWER))
    }

    // Set here starts from the surface it was drawn as, so nothing jumps.
    @Test
    fun settingItsOwnStartsFromThePickedOne() {
        val own = dockOwn.withSameAs(SurfaceId.DRAWER_DOCK, SurfaceId.DOCK)
            .withOwn(SurfaceId.DRAWER_DOCK, true, fresh = true)

        assertTrue(own.isOwn(SurfaceId.DRAWER_DOCK))
        assertNull(own.shownAs(SurfaceId.DRAWER_DOCK))
        assertEquals(red.surface, own.effective(SurfaceId.DRAWER_DOCK).surface)
    }

    @Test
    fun resetColorsAndAPresetTakeItAway() {
        val config = dockOwn.withSameAs(SurfaceId.DRAWER_DOCK, SurfaceId.DOCK)

        assertEquals(emptyMap(), config.withoutColors().sameAs)
        assertEquals(config, StyleConfig.decode(config.encode()))
    }
}
