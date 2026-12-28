package com.supernova.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MainStallWatchTest {

    @Test
    fun `it looks closely after a start or a touch, and rests else`() {
        assertEquals(0L, stallRestMs(now = 1_000L, stirredAt = 1_000L))
        assertEquals(0L, stallRestMs(now = 15_999L, stirredAt = 1_000L))
        assertTrue(stallRestMs(now = 16_000L, stirredAt = 1_000L) > 0L)
    }
}
