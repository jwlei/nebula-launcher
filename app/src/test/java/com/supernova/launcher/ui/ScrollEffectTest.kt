package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// The home screen's and the drawer's page effects, as their pickers list them.
class ScrollEffectTest {

    @Test
    fun nebulasOwnComeLastInBothLists() {
        val own = listOf(ScrollEffect.WHEEL, ScrollEffect.COLUMNS, ScrollEffect.SWAP)
        assertEquals(own, ScrollEffect.entries.takeLast(own.size))
        assertEquals(own, DrawerPageEffect.entries.takeLast(own.size).map { it.own })
    }
}
