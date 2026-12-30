package com.jwlei.nebula.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// The dock's rows stand from the bottom up, as their items are counted.
class DockContentTest {

    @Test
    fun oneRowIsAllOfIt() {
        val one = DockContent.Home(icon = 48, row = 60, gap = 5, rows = 1)
        assertEquals(60, one.height)
        assertEquals(0, one.top(0))
    }

    @Test
    fun theFirstRowIsTheLowest() {
        val three = DockContent.Home(icon = 48, row = 60, gap = 5, rows = 3)
        assertEquals(190, three.height)
        assertEquals(130, three.top(0))
        assertEquals(0, three.top(2))
    }
}
