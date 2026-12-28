package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PopupShortcutsTest {
    private data class Entry(val id: String, val rank: Int, val manifest: Boolean = false)

    private fun listed(entries: List<Entry>) =
        PopupShortcuts.select(entries, Entry::manifest, Entry::rank, Entry::id)

    private fun selected(entries: List<Entry>) = listed(entries).first.map { it.id }

    private fun folded(entries: List<Entry>) = listed(entries).more.map { it.id }

    @Test
    fun ranksEachGroupBeforeTakingFour() {
        val entries = listOf(
            Entry("third", 2), Entry("second", 1), Entry("camera", 1, true),
            Entry("first", 0), Entry("compose", 0, true)
        )
        assertEquals(listOf("compose", "camera", "first", "second"), selected(entries))
    }

    @Test
    fun tiedRanksAtTheCutAreIndependentOfQueryOrder() {
        val entries = listOf(Entry("a", 0), Entry("b", 1), Entry("c", 2), Entry("e", 3), Entry("d", 3))
        assertEquals(listOf("a", "b", "c", "d"), selected(entries))
        assertEquals(selected(entries), selected(entries.reversed()))
        assertEquals(listOf("e"), folded(entries))
        assertEquals(folded(entries), folded(entries.reversed()))
    }

    // Nebula: the rest is folded, in the same order: the app's own first,
    // then by rank, then by id.
    @Test
    fun whatIsPastFourIsKeptInOrder() {
        val entries = listOf(
            Entry("chat c", 1), Entry("chat b", 1), Entry("chat a", 0), Entry("last", 9, true),
            Entry("scan", 2, true), Entry("pay", 1, true), Entry("new", 0, true), Entry("send", 1, true)
        )
        assertEquals(listOf("new", "pay", "send", "scan"), selected(entries))
        assertEquals(listOf("last", "chat a", "chat b", "chat c"), folded(entries))
    }

    @Test
    fun fourOrFewerLeaveNothingToFold() {
        val entries = listOf(Entry("a", 0), Entry("b", 1), Entry("c", 2), Entry("d", 3))
        assertEquals(entries.map { it.id }, selected(entries))
        assertEquals(emptyList<String>(), folded(entries))
        assertEquals(emptyList<String>(), selected(emptyList()))
    }
}
