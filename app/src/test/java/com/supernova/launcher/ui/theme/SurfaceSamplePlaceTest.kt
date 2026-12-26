package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Same look as and Copy from draw each surface in the shape it has on the
// screen: a widget or a feed card as a card, never as a long-press menu.
class SurfaceSamplePlaceTest {

    @Test
    fun aWindowIsOnlyAWindowOrAMenu() {
        val windows = SurfaceId.entries.filter { SurfaceSamplePlace.of(it) == SurfaceSamplePlace.WINDOW }
        assertEquals(setOf(SurfaceId.FOLDER, SurfaceId.POPUP, SurfaceId.LIST_APPS), windows.toSet())
    }

    // All but the drawer's sheet, which runs off the foot, stay in the picture.
    @Test
    fun thePlatesStayInThePicture() = SurfaceSamplePlace.entries.filter { it != SurfaceSamplePlace.PAGE }.forEach {
        assertTrue(it.left >= 0f && it.top >= 0f && it.right <= 1f && it.bottom <= 1f, it.name)
        assertTrue(it.left < it.right && it.top < it.bottom, it.name)
    }
}
