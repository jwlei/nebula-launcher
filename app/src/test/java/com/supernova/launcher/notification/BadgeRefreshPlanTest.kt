package com.supernova.launcher.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BadgeRefreshPlanTest {

    private var now = 0L
    private val plan = BadgeRefreshPlan { now }

    private fun <T> at(ms: Long, call: BadgeRefreshPlan.() -> T): T {
        now = ms
        return plan.call()
    }

    private fun inView() {
        at(0L) { shown(1, true) }
        at(0L) { wanted(true) }
        at(0L) { connected() }
        at(0L) { begin() }
    }

    @Test
    fun `nothing is read while the home screen is away, and once when it is back`() {
        inView()
        at(1_000L) { shown(1, false) }
        repeat(60) { assertNull(at(2_000L + it * 1_000L) { changed() }) }
        assertNull(at(62_000L) { begin() })
        assertEquals(0L, at(70_000L) { shown(1, true) })
        assertEquals(true, at(70_000L) { begin() })
    }

    @Test
    fun `a return with nothing new reads nothing`() {
        inView()
        at(1_000L) { shown(1, false) }
        assertNull(at(2_000L) { shown(1, true) })
        // And what comes next comes in view.
        assertEquals(BadgeRefreshPlan.SETTLE_MS, at(3_000L) { changed() })
        assertEquals(false, at(3_100L) { begin() })
    }

    @Test
    fun `nothing is read until something shows notifications`() {
        assertNull(at(0L) { connected() })
        assertNull(at(0L) { shown(1, true) })
        assertNull(at(1_000L) { changed() })
        assertEquals(0L, at(2_000L) { wanted(true) })
        assertEquals(true, at(2_000L) { begin() })
        assertNull(at(3_000L) { wanted(false) })
        assertNull(at(4_000L) { changed() })
    }

    @Test
    fun `said again, a read that waits is not put off`() {
        at(0L) { wanted(true) }
        assertEquals(0L, at(10L) { shown(1, true) })
        assertEquals(0L, at(20L) { wanted(true) })
    }

    @Test
    fun `a burst is read a moment after it settles`() {
        inView()
        assertEquals(100L, at(5_000L) { changed() })
        assertEquals(100L, at(5_050L) { changed() })
        assertEquals(100L, at(5_120L) { changed() })
    }

    @Test
    fun `a stream is read every half second, its last event included`() {
        inView()
        var time = 10_000L
        var due: Long? = null
        val reads = ArrayList<Long>()
        while (time < 12_000L) {
            due?.takeIf { it <= time }?.let {
                at(it) { begin() }
                reads += it
                due = null
            }
            due = at(time) { changed() }?.plus(time)
            time += 20L
        }
        assertEquals(listOf(10_500L, 11_000L, 11_500L), reads)
        assertEquals(12_000L, due)
    }

    @Test
    fun `the report reads whatever is shown`() {
        assertNull(at(0L) { begin() })
        assertEquals(true, at(0L) { begin(forced = true) })
    }

    // Opened by its icon first, the home screen then starts in a task of its
    // own, before the first copy stops.
    @Test
    fun `a second home screen in view is read for as the first one stops`() {
        inView()
        assertNull(at(1_000L) { shown(2, true) })
        assertNull(at(1_100L) { shown(1, false) })
        assertEquals(BadgeRefreshPlan.SETTLE_MS, at(5_000L) { changed() })
        assertEquals(false, at(5_100L) { begin() })
        // And with that one gone too, nothing is.
        at(6_000L) { shown(2, false) }
        assertNull(at(7_000L) { changed() })
    }
}
