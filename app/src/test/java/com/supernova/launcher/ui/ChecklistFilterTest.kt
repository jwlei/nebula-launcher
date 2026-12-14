package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class ChecklistFilterTest {

    @Test
    fun aTickedRowStaysInSightWithTheOthersOut() {
        val rows = listOf(0, 1, 2, 3)
        assertEquals(listOf(0, 3), ChecklistFilter.kept(rows, out = setOf(1, 2)) { false })
        assertEquals(listOf(0, 2, 3), ChecklistFilter.kept(rows, out = setOf(1, 2)) { it == 2 })
    }
}
