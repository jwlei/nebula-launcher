package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// One blur per view, however many ask for one.
class SharedBlurTest {

    private val drawn = mutableListOf<Pair<String, Int>>()
    private val blur = SharedBlur<String> { view, radius -> drawn += view to radius }
    private val dock = blur.source(listOf("pages"))
    private val search = blur.source(listOf("pages", "dock"))

    @Test
    fun `the dock folding away leaves search's blur on the pages`() {
        dock.radius = 10
        search.radius = 30
        drawn.clear()
        dock.radius = 0
        assertEquals(emptyList<Pair<String, Int>>(), drawn)
        search.radius = 0
        assertEquals(listOf("pages" to 0, "dock" to 0), drawn)
    }

    @Test
    fun `a view gets the widest asked for it, and only its own`() {
        search.radius = 10
        dock.radius = 30
        assertEquals(listOf("pages" to 10, "dock" to 10, "pages" to 30), drawn)
        drawn.clear()
        dock.radius = 5
        assertEquals(listOf("pages" to 10), drawn)
    }
}
