package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TestBuildTest {

    @Test
    fun `a test build shows its version`() {
        assertEquals("0.3.5-dev.19", TestBuild.of("0.3.5-dev.19"))
    }

    @Test
    fun `a public release shows none`() {
        assertNull(TestBuild.of("0.3.5"))
        assertNull(TestBuild.of(null))
    }
}
