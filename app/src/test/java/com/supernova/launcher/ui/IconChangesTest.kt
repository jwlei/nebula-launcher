package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class IconChangesTest {

    @Test
    fun `a screen that missed some states is told of all that changed`() {
        val seen = IconChanges() + setOf("com.mail")
        val now = seen + setOf("com.maps") + setOf("com.clock", "com.maps")
        assertEquals(setOf("com.maps", "com.clock"), now.since(seen))
        assertEquals(emptySet<String>(), now.since(now))
    }

    @Test
    fun `an app updated again has changed again`() {
        val once = IconChanges() + setOf("com.mail")
        assertEquals(setOf("com.mail"), (once + setOf("com.mail")).since(once))
    }
}
