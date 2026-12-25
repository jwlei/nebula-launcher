package com.supernova.launcher.ui.settings.preview

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Which part of a preview's card the wallpaper takes, and what lies in the
// card's corners beside it.
class ScreenPartTest {

    @Test
    fun aScreenAsWideAsItsCardIsAllOfIt() {
        assertNull(ScreenPart.of(card = 1000, left = 0f, right = 1000f))
        // Off by the pixels its frames were rounded to.
        assertNull(ScreenPart.of(card = 1000, left = 1f, right = 999.5f))
    }

    @Test
    fun oneDrawnSmallerIsAPartOfIt() =
        assertEquals(ScreenPart(200f, 800f), ScreenPart.of(card = 1000, left = 200f, right = 800f))

    @Test
    fun aSignInTheCornerIsBesideThePartWhereItHasTheRoom() {
        assertEquals(0f, ScreenPart.shift(beside = 200f, reach = 90f))
        assertEquals(0f, ScreenPart.shift(beside = 90f, reach = 90f))
    }

    // As far in from the part's edge as it was from the card's.
    @Test
    fun elseItIsOnThePart() {
        assertEquals(60f, ScreenPart.shift(beside = 60f, reach = 90f))
        assertEquals(0f, ScreenPart.shift(beside = 0f, reach = 90f))
    }
}
