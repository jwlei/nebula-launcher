package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// The window that grows up lays its rows out from the bottom: a header goes
// after the rows it names, so it is drawn over them.
class SearchGrowUpTest {
    private fun turned(vararg rows: String) = SearchGrowUp.headersLast(
        rows.toList(), header = { it.startsWith("H") }, named = { it.startsWith("n") }
    )

    @Test
    fun `a header goes after the rows it names, the rest keep their order`() {
        assertEquals(
            listOf("n1", "n2", "H", "pills", "apps"),
            turned("H", "n1", "n2", "pills", "apps")
        )
    }

    @Test
    fun `a header naming nothing stays where it is`() {
        assertEquals(listOf("top", "H", "web", "n", "H2"), turned("top", "H", "web", "H2", "n"))
    }

    @Test
    fun `turning it twice changes nothing more`() {
        val once = turned("top", "H", "n1", "n2", "apps", "H2", "n3")
        assertEquals(once, SearchGrowUp.headersLast(once, { it.startsWith("H") }, { it.startsWith("n") }))
    }

    @Test
    fun `no rows, none back`() {
        assertEquals(emptyList(), turned())
    }
}
