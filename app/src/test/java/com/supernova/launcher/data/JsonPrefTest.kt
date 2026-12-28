package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonPrefTest {
    private val broken = mutableListOf<Throwable>()
    private val default = DockGesture("none")
    private val pref = JsonPref(DockGesture.serializer(), default) { broken += it }

    @Test
    fun `the default is stored as nothing, and nothing reads as the default`() {
        assertEquals("", pref.encode(default))
        assertEquals(default, pref.decode(""))
        assertEquals(default, pref.decode(" "))
        assertTrue(broken.isEmpty())
    }

    @Test
    fun `a value comes back as it was stored`() {
        val value = DockGesture("com.a/com.a.Main@0", "A")
        assertEquals(value, pref.decode(pref.encode(value)))
    }

    @Test
    fun `a newer version's keys are passed over`() {
        assertEquals(DockGesture("t"), pref.decode("""{"target":"t","later":1}"""))
    }

    @Test
    fun `a value of no use to its field is the field's default`() {
        val looks = JsonPref(ThemedIconLook.serializer(), ThemedIconLook()) { broken += it }
        assertEquals(ThemedIconLook(plate = false), looks.decode("""{"source":"LATER","plate":false}"""))
        assertTrue(broken.isEmpty())
    }

    @Test
    fun `one value of the wrong kind costs itself alone, at any depth`() {
        val extras = JsonPref(DrawerExtras.serializer(), DrawerExtras()) { broken += it }
        val stored = """{"locked":true,"folderAppSize":"big","dock":{"enabled":true,"radiusDp":[],
            "entries":{"":["app:0/a/a"],"tab":3},"gestures":{"app:0/a/a":{"SWIPE_UP":{"label":"no target"}}}}}"""

        val read = extras.decode(stored)

        assertEquals(true, read.locked)
        assertEquals(DrawerExtras().folderAppSize, read.folderAppSize)
        val dock = DrawerDock(enabled = true, entries = mapOf("" to listOf("app:0/a/a")))
        assertEquals(dock, read.dock.copy(gestures = emptyMap()))
        assertEquals(1, broken.size)
        assertEquals(false, extras.reads(stored))
        assertEquals(true, extras.reads(extras.encode(read)))
    }

    @Test
    fun `what can't be read is the default, and said`() {
        assertEquals(default, pref.decode("not json"))
        assertEquals(1, broken.size)
    }
}
