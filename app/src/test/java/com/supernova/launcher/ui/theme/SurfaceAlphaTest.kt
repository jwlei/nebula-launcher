package com.supernova.launcher.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SurfaceAlphaTest {

    @Test
    fun `no opacity leaves the colour as it is`() {
        assertEquals(0x80123456.toInt(), SurfaceAlpha.apply(0x80123456.toInt(), null))
    }

    @Test
    fun `an opacity goes over the colour's own`() {
        assertEquals(0x80FFFFFF.toInt(), SurfaceAlpha.apply(0xFFFFFFFF.toInt(), 0.5f))
        assertEquals(0x40FFFFFF, SurfaceAlpha.apply(0x80FFFFFF.toInt(), 0.5f))
    }

    @Test
    fun `full opacity is stored as none, and reads back as full`() {
        assertNull(SurfaceAlpha.of(100))
        assertEquals(0.4f, SurfaceAlpha.of(40)!!, 0.001f)
        assertEquals(100, SurfaceAlpha.percent(null))
        assertEquals(40, SurfaceAlpha.percent(0.4f))
    }
}
