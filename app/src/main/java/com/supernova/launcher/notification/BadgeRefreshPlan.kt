package com.supernova.launcher.notification

// Nebula: when the listener reads the phone's notifications. A read asks the
// system for every one of them, so it is made only while the home screen is
// started and something on it shows them (badges, or the notification rows of
// an app's menu); what happens at any other time is read once, as the home
// screen is back or the setting is switched on. In view, a stream of updates
// (a download, a timer) is read twice a second at most, and always after the
// last of them. Each call answers with the wait before the next read, null for
// none. Pure, for tests.
internal class BadgeRefreshPlan(private val clock: () -> Long) {

    // The home screens started: two for a moment as one gives way to the
    // other, the new one starting before the old one stops.
    private val screens = HashSet<Int>()
    private val shown get() = screens.isNotEmpty()
    private var wanted = false

    // Something changed since the last read; so it is before the first.
    private var dirty = true

    // The next read catches up with what was missed, not with what comes in
    // view.
    private var catchingUp = true
    private var waitingSince: Long? = null
    private var readAt: Long? = null

    @Synchronized
    fun shown(screen: Int, on: Boolean): Long? {
        val opens = on && !shown
        if (on) screens += screen else screens -= screen
        return if (opens) catchUp() else keepOrStop()
    }

    @Synchronized
    fun wanted(on: Boolean): Long? {
        val opens = on && !wanted
        wanted = on
        return if (opens) catchUp() else keepOrStop()
    }

    // The listener connected: whatever was read before is out of date.
    @Synchronized
    fun connected(): Long? {
        dirty = true
        return catchUp()
    }

    // A notification came, went or was ranked again.
    @Synchronized
    fun changed(): Long? {
        dirty = true
        return due(SETTLE_MS)
    }

    // A read begins: whether it only catches up, or null for none, the home
    // screen having gone meanwhile. forced: read whatever is shown (the badge
    // report).
    @Synchronized
    fun begin(forced: Boolean = false): Boolean? {
        if (!forced && !(shown && wanted)) return null
        val catches = catchingUp
        dirty = false
        catchingUp = false
        waitingSince = null
        readAt = clock()
        return catches
    }

    // The read that began came to nothing: the next change or return reads
    // again.
    @Synchronized
    fun missed() {
        dirty = true
    }

    private fun catchUp(): Long? {
        if (!dirty) return null
        catchingUp = true
        readAt = null
        return due(0L)
    }

    // Neither switched on just now: a read that waits still does, or it is
    // dropped as either was switched off.
    private fun keepOrStop(): Long? {
        if (!(shown && wanted)) waitingSince = null
        return if (waitingSince == null) null else due(if (catchingUp) 0L else SETTLE_MS)
    }

    // A moment after the burst settles, but no later than GAP_MS after it
    // began, and no sooner than GAP_MS after the last read.
    private fun due(settleMs: Long): Long? {
        if (!shown || !wanted) return null
        val now = clock()
        val since = waitingSince ?: now.also { waitingSince = it }
        val settled = minOf(now + settleMs, since + GAP_MS)
        val earliest = readAt?.plus(GAP_MS) ?: now
        return (maxOf(settled, earliest) - now).coerceAtLeast(0L)
    }

    companion object {
        const val SETTLE_MS = 100L
        const val GAP_MS = 500L
    }
}
