package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class IconNamesTest {

    @Test
    fun `a pack drawable's name reads as words`() {
        assertEquals("Text drawer", readableIconName("_text_drawer"))
        assertEquals("Google maps", readableIconName("google_maps"))
        assertEquals("Camera", readableIconName("CAMERA"))
    }

    @Test
    fun `separators in a row make one space`() {
        assertEquals("Ic launcher", readableIconName("__ic--launcher_"))
    }

    @Test
    fun `a name of separators alone stays as it is`() {
        assertEquals("__", readableIconName("__"))
    }
}
