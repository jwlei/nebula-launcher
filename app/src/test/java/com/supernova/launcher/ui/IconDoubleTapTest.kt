package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconDoubleTapTest {
    @Test
    fun aPressWithinTheTimeoutIsTheSecondTap() {
        assertTrue(IconDoubleTap.isSecondTap(firstUpAt = 1000L, downAt = 1200L, timeoutMs = 300L))
    }

    @Test
    fun aPressAfterTheTimeoutIsAFreshTap() {
        assertFalse(IconDoubleTap.isSecondTap(firstUpAt = 1000L, downAt = 1301L, timeoutMs = 300L))
    }
}
