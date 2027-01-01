package com.jwlei.nebula.ui

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// An Edit page has no Save: when its changes are stored.
class EditSaverTest {
    private data class Page(val name: String, val icon: Int = 0)

    private val written = mutableListOf<Pair<Page, Page>>()

    private fun TestScope.saver() = EditSaver(
        Page("Mail"), this, typing = { from, to -> from.copy(name = to.name) == to }
    ) { was, now -> written += was to now }

    @Test
    fun `a pick is stored at once, from what was stored before it`() = runTest {
        val saver = saver()
        saver.changed(Page("Mail", icon = 1))
        saver.changed(Page("Mail", icon = 0))
        assertEquals(
            listOf(Page("Mail") to Page("Mail", icon = 1), Page("Mail", icon = 1) to Page("Mail", icon = 0)), written
        )
    }

    @Test
    fun `a name is stored once the typing rests`() = runTest {
        val saver = saver()
        listOf("P", "Po", "Post").forEach {
            saver.changed(Page(it))
            advanceTimeBy(EditSaver.REST_MS / 2)
        }
        assertEquals(emptyList(), written)
        advanceTimeBy(EditSaver.REST_MS)
        runCurrent()
        assertEquals(listOf(Page("Mail") to Page("Post")), written)
    }

    @Test
    fun `a name still waiting goes with the next pick, or as the page closes`() = runTest {
        val saver = saver()
        saver.changed(Page("Post"))
        saver.changed(Page("Post", icon = 1))
        saver.changed(Page("Letters", icon = 1))
        saver.flush()
        saver.flush()
        assertEquals(listOf(Page("Post", icon = 1), Page("Letters", icon = 1)), written.map { it.second })
    }

    @Test
    fun `a page looked at, or typed in and put back, writes nothing`() = runTest {
        val saver = saver()
        saver.changed(Page("Mail"))
        saver.changed(Page("Mai"))
        saver.changed(Page("Mail"))
        saver.flush()
        assertEquals(emptyList(), written)
    }
}
