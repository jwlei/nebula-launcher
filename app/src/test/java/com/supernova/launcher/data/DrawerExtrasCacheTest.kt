package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

// Nebula: the drawer's extras are asked for per bind and per draw, so the
// last string read isn't parsed again (DrawerExtras.decode).
class DrawerExtrasCacheTest {

    @Test
    fun theSameStringIsReadOnce() {
        val stored = DrawerExtras(locked = true).encode()
        // Another String of the same text, as a pref read hands over.
        assertSame(DrawerExtras.decode(stored), DrawerExtras.decode(String(stored.toCharArray())))
    }

    @Test
    fun anotherStringIsReadAfresh() {
        val locked = DrawerExtras.decode(DrawerExtras(locked = true).encode())
        val open = DrawerExtras.decode(DrawerExtras(locked = false).encode())
        assertNotEquals(locked, open)
        assertEquals(DrawerExtras(), DrawerExtras.decode(""))
        assertEquals(DrawerExtras(), DrawerExtras.decode("not json"))
    }
}
