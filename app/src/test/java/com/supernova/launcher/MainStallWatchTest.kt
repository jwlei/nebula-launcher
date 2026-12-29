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

    private val stall = Stall(
        leastMs = 1_200L, mostMs = 1_900L, stillFrozen = false,
        sinceProcessMs = 60_000L, sinceStirredMs = 300L, workedMs = 1_100L
    )

    @Test
    fun `a freeze is told by its length, what came before it and the work in it`() {
        assertEquals(
            "Frozen for 1200-1900 ms, 60000 ms after the process started and 300 ms after the last touch or " +
                "return home. The main thread was working for 1100 ms of it.",
            stall.detail()
        )
    }

    @Test
    fun `one without an end or a count of the work leaves them out`() {
        assertEquals(
            "Still frozen after 30000 ms, 60000 ms after the process started and 0 ms after the last touch or " +
                "return home.",
            stall.copy(leastMs = 30_000L, stillFrozen = true, sinceStirredMs = -5L, workedMs = null).detail()
        )
    }

    @Test
    fun `the work is read past a name with spaces and brackets`() {
        val line = "812 (my (app) x) S 300 812 0 0 -1 1077936448 900 0 12 0 250 40 0 0 10 -10 45 0 7000"
        assertEquals(290L, threadTicks(line))
        assertEquals(null, threadTicks(""))
        assertEquals(null, threadTicks("812 (app) S 300"))
    }
}
