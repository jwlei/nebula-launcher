package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// How many of Change icon's cards go side by side.
class IconPackCardsTest {

    @Test
    fun aPhoneHasTwoAndAWiderWindowMore() {
        assertEquals(2, IconPackCards.across(widthDp = 360, fontScale = 1f))
        assertEquals(2, IconPackCards.across(widthDp = 411, fontScale = 0.85f))
        assertEquals(4, IconPackCards.across(widthDp = 1280, fontScale = 1f))
    }

    @Test
    fun largeTextAndANarrowWindowHaveOne() {
        assertEquals(1, IconPackCards.across(widthDp = 411, fontScale = 1.5f))
        assertEquals(1, IconPackCards.across(widthDp = 150, fontScale = 1f))
    }
}
