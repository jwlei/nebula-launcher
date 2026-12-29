package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TestBuildTest {

    @Test
    fun `a test build shows its version`() {
        assertEquals("0.3.5-dev.19", TestBuild.of("0.3.5-dev.19"))
    }

    @Test
    fun `a canary shows its version`() {
        assertEquals("0.5.0-canary.1", TestBuild.of("0.5.0-canary.1"))
    }

    @Test
    fun `a public release shows none`() {
        assertNull(TestBuild.of("0.3.5"))
        assertNull(TestBuild.of(null))
    }
}
