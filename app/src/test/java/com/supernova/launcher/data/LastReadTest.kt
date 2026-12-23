package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LastReadTest {
    private val asked = mutableListOf<String>()
    private val last = LastRead("none") { stored -> stored.uppercase().also { asked += stored } }

    @Test
    fun `the same text is read once, another one afresh`() {
        assertEquals("A", last.of("a"))
        assertEquals("A", last.of("a"))
        assertEquals("B", last.of("b"))
        assertEquals("A", last.of("a"))
        assertEquals(listOf("a", "b", "a"), asked)
    }

    @Test
    fun `blank text is never read`() {
        assertEquals("none", last.of(""))
        assertEquals("none", last.of(" "))
        assertEquals("A", last.of("a"))
        assertEquals("none", last.of(""))
        assertEquals(listOf("a"), asked)
    }
}
