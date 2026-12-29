package com.supernova.launcher

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.LockSupport

// Notes a frozen main thread in the crash log: how long it froze, how long
// after the process started and the last touch, and how much of it the main
// thread spent working.
// "Home took ten seconds" came with nothing to go on; this is the evidence a
// shared log brings. It runs only while the launcher is in front (started),
// so it never wakes the phone in the background. Nebula: closely for a while
// after it starts and after each touch, when a freeze is felt, and else with a
// look now and then, or it kept a phone left on the home screen from resting.
// Nebula: it never asks for the main thread's stack. Android has to pause a
// thread for that, and ends the whole app when a busy phone doesn't let it in
// time: the note about a freeze crashed the launcher.
object MainStallWatch {
    private const val STALL_MS = 1_000L
    private const val GIVE_UP_MS = 30_000L
    private const val POLL_MS = 100L

    private val main = Handler(Looper.getMainLooper())

    @Volatile
    private var running = false

    @Volatile
    private var answeredAt = 0L

    // The last start or touch, which the main thread was awake for.
    @Volatile
    private var stirredAt = 0L
    private var watcher: Thread? = null

    // Main thread only, from onStart and onStop.
    fun start() {
        if (running) return
        running = true
        stirredAt = SystemClock.uptimeMillis()
        watcher = Thread(::watch, "stall-watch").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        watcher?.interrupt()
        watcher = null
    }

    // Main thread only, as a finger comes down on the launcher.
    fun touched() {
        val now = SystemClock.uptimeMillis()
        val rested = stallRestMs(now, stirredAt) > 0L
        stirredAt = now
        if (rested) watcher?.let(LockSupport::unpark)
    }

    // The main thread answers a ping a second. One unanswered after a
    // second is a freeze, which began after the last answer and ended at
    // this one's: its length is given as that range.
    private fun watch() {
        var lastAnswer = SystemClock.uptimeMillis()
        try {
            while (running) {
                val askedAt = SystemClock.uptimeMillis()
                val workedAt = mainWorkedMs()
                answeredAt = 0L
                main.post { answeredAt = SystemClock.uptimeMillis() }
                Thread.sleep(STALL_MS)
                if (answeredAt == 0L && running) awaitAndReport(askedAt, lastAnswer, workedAt)
                if (answeredAt != 0L) lastAnswer = answeredAt
                val rest = stallRestMs(SystemClock.uptimeMillis(), stirredAt)
                if (rest > 0L) LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(rest))
                lastAnswer = maxOf(lastAnswer, stirredAt)
            }
        } catch (_: InterruptedException) {
            // Stopped.
        }
    }

    // How long the freeze lasts.
    private fun awaitAndReport(askedAt: Long, lastAnswer: Long, workedAt: Long?) {
        while (answeredAt == 0L && running && SystemClock.uptimeMillis() - askedAt < GIVE_UP_MS) {
            Thread.sleep(POLL_MS)
        }
        val stillFrozen = answeredAt == 0L
        val end = if (stillFrozen) SystemClock.uptimeMillis() else answeredAt
        val worked = mainWorkedMs()
        val stall = Stall(
            leastMs = end - askedAt,
            mostMs = end - lastAnswer,
            stillFrozen = stillFrozen,
            sinceProcessMs = askedAt - android.os.Process.getStartUptimeMillis(),
            sinceStirredMs = askedAt - stirredAt,
            workedMs = if (worked != null && workedAt != null) worked - workedAt else null
        )
        Diagnostics.note("main thread froze", stall.detail())
    }

    // The main thread's time on the processor so far, from the system's own
    // count, which needs no pause. Its thread id is the process's.
    private fun mainWorkedMs(): Long? = runCatching {
        val stat = File("/proc/self/task/${android.os.Process.myPid()}/stat").readText()
        threadTicks(stat)?.let { it * TimeUnit.SECONDS.toMillis(1) / Os.sysconf(OsConstants._SC_CLK_TCK) }
    }.getOrNull()
}

// Nebula: one freeze, as the crash log tells it. Working for most of it, the
// launcher was busy; for next to none, it waited for something or the phone
// had no time for it.
internal data class Stall(
    val leastMs: Long,
    val mostMs: Long,
    val stillFrozen: Boolean,
    val sinceProcessMs: Long,
    // Since the launcher came to the front or was last touched; below 0 for a
    // touch that came in as it froze.
    val sinceStirredMs: Long,
    val workedMs: Long?
) {
    fun detail(): String = buildString {
        if (stillFrozen) append("Still frozen after ").append(leastMs).append(" ms")
        else append("Frozen for ").append(leastMs).append("-").append(mostMs).append(" ms")
        append(", ").append(sinceProcessMs).append(" ms after the process started and ")
        append(sinceStirredMs.coerceAtLeast(0L)).append(" ms after the last touch or return home.")
        if (workedMs != null) append(" The main thread was working for ").append(workedMs).append(" ms of it.")
    }
}

// The processor time in a /proc thread stat line, in clock ticks: its 14th and
// 15th fields. Counted from the name's closing bracket, as a name can hold spaces.
internal fun threadTicks(stat: String): Long? {
    val fields = stat.substringAfterLast(") ", "").split(' ')
    val user = fields.getOrNull(USER_FIELD)?.toLongOrNull()
    val system = fields.getOrNull(USER_FIELD + 1)?.toLongOrNull()
    return if (user != null && system != null) user + system else null
}

private const val USER_FIELD = 11

// Nebula: how long the watch waits before the next ping, beyond the second it
// is given. stirredAt: the last start or touch.
internal fun stallRestMs(now: Long, stirredAt: Long): Long = if (now - stirredAt < CLOSE_MS) 0L else REST_MS

private const val CLOSE_MS = 15_000L
private const val REST_MS = 10_000L
