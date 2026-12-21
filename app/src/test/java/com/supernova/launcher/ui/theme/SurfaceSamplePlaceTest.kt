package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Same look as and Copy from draw each surface in the shape it has on the
// screen: a widget or a feed card as a card, never as a long-press menu.
class SurfaceSamplePlaceTest {

    private val expected = mapOf(
        SurfaceId.SEARCH_BAR to SurfaceSamplePlace.BAR,
        SurfaceId.DRAWER_SEARCH_BAR to SurfaceSamplePlace.BAR,
        SurfaceId.DOCK to SurfaceSamplePlace.DOCK,
        SurfaceId.DRAWER_DOCK to SurfaceSamplePlace.DOCK,
        SurfaceId.DRAWER to SurfaceSamplePlace.PAGE,
        SurfaceId.INDEX to SurfaceSamplePlace.PAGE,
        SurfaceId.LIST_PANEL to SurfaceSamplePlace.PAGE,
        SurfaceId.LETTERS to SurfaceSamplePlace.COLUMN,
        SurfaceId.CARDS to SurfaceSamplePlace.CARD,
        SurfaceId.WIDGETS to SurfaceSamplePlace.CARD,
        SurfaceId.INDEX_TILE to SurfaceSamplePlace.TILE,
        SurfaceId.HOME to SurfaceSamplePlace.SCREEN,
        SurfaceId.SETTINGS to SurfaceSamplePlace.SCREEN,
        SurfaceId.FOLDER to SurfaceSamplePlace.WINDOW,
        SurfaceId.POPUP to SurfaceSamplePlace.WINDOW,
        SurfaceId.LIST_APPS to SurfaceSamplePlace.WINDOW
    )

    @Test
    fun everySurfaceHasItsPlace() {
        assertEquals(SurfaceId.entries.toSet(), expected.keys, "a surface with no place decided here")
        SurfaceId.entries.forEach { assertEquals(expected[it], SurfaceSamplePlace.of(it), it.name) }
    }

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
