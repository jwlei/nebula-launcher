package com.supernova.launcher.notification

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Whatever order things happen in, the badges in view end up as the phone's
// notifications are: the plan with the listener's handler, its thread and the
// home screens round it, played through many orders of events.
class BadgeRefreshOrderingTest {

    @Test
    fun `one home screen ends up with the notifications there are`() = play(homes = 1)

    @Test
    fun `so does the one left of two`() = play(homes = 2)

    @Test
    fun `a read that failed is made again on the next return`() = play(homes = 2, failing = true)

    private fun play(homes: Int, failing: Boolean = false) = repeat(RUNS) { seed ->
        val phone = Phone(Random(seed), homes, failing)
        repeat(STEPS) { phone.step() }
        phone.settle()
        assertEquals("seed $seed: ${phone.log.joinToString()}", phone.posted, phone.drawn)
    }

    // posted: how the phone's notifications are, a number that moves with
    // each change. drawn: that number as the launcher last read it.
    private class Phone(private val random: Random, homes: Int, private val failing: Boolean) {
        val log = ArrayList<String>()
        var posted = 0
            private set
        var drawn = NOTHING
            private set

        private var now = 0L
        private val plan = BadgeRefreshPlan { now }
        private val started = BooleanArray(homes)
        private var setting = true
        private var connected = false

        // The handler's one waiting runnable, and how far the thread is with
        // the one it took.
        private var dueAt: Long? = null
        private var stage = Stage.IDLE
        private var read: Int? = null

        fun step() {
            now += random.nextLong(0L, 300L)
            when (random.nextInt(10)) {
                0, 1 -> random.nextInt(started.size).let { if (started[it]) stop(it) else start(it) }
                2 -> turn()
                3 -> if (connected) disconnect() else connect()
                4, 5 -> post()
                else -> thread()
            }
        }

        // Every read that waits is made, with a home screen in view, the
        // setting on and the listener connected.
        fun settle() {
            if (!setting) turn()
            if (!connected) connect()
            if (failing) {
                while (dueAt != null || stage != Stage.IDLE) finishThread()
                started.indices.filter { started[it] }.forEach(::stop)
            }
            if (started.none { it }) start(0)
            var left = 20
            while ((dueAt != null || stage != Stage.IDLE) && left-- > 0) finishThread(mayFail = false)
            assertTrue("still reading: $log", left > 0)
        }

        private fun finishThread(mayFail: Boolean = failing) {
            dueAt?.let { now = maxOf(now, it) }
            thread(mayFail)
        }

        private fun start(home: Int) {
            log += "start $home"
            started[home] = true
            schedule(plan.shown(home, true))
            // A new one's settings load after it starts.
            if (random.nextBoolean()) schedule(plan.wanted(false))
            schedule(plan.wanted(setting))
        }

        private fun stop(home: Int) {
            log += "stop $home"
            started[home] = false
            schedule(plan.shown(home, false))
        }

        // Heard at once by a home screen in view, else as one starts.
        private fun turn() {
            setting = !setting
            log += "setting $setting"
            if (started.any { it }) schedule(plan.wanted(setting))
        }

        private fun connect() {
            log += "connect"
            connected = true
            schedule(plan.connected())
        }

        private fun disconnect() {
            log += "disconnect"
            connected = false
            dueAt = null
            drawn = NOTHING
        }

        private fun post() {
            log += "post"
            posted++
            if (connected) schedule(plan.changed())
        }

        // As the listener's schedule: nothing is posted without one.
        private fun schedule(inMs: Long?) {
            if (!connected) return
            assertTrue("$inMs", (inMs ?: 0L) in 0L..BadgeRefreshPlan.GAP_MS)
            dueAt = inMs?.plus(now)
        }

        // One step of the listener's thread, others' events between them.
        private fun thread(mayFail: Boolean = failing) {
            when (stage) {
                Stage.IDLE -> if (dueAt?.let { it <= now } == true) {
                    dueAt = null
                    stage = Stage.TAKEN
                }

                Stage.TAKEN -> stage = if (plan.begin() == null) Stage.IDLE else Stage.BEGUN

                Stage.BEGUN -> {
                    read = posted.takeIf { connected && !(mayFail && random.nextInt(4) == 0) }
                    if (read == null) plan.missed()
                    log += "read $read"
                    stage = Stage.READ
                }

                Stage.READ -> {
                    read?.let { if (connected) drawn = it }
                    stage = Stage.IDLE
                }
            }
        }
    }

    private enum class Stage { IDLE, TAKEN, BEGUN, READ }

    private companion object {
        const val RUNS = 20_000
        const val STEPS = 30
        const val NOTHING = -1
    }
}
