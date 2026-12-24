package com.supernova.launcher.ui

// When the drawer closes after an app or shortcut opened from it (App
// drawer's Automatically close). Slid shut at the launch, it showed the home
// screen behind an app still opening (issue #4), so it stays until the app
// covers it, and closes there unseen.
class DrawerAfterLaunch(
    private val later: (delayMs: Long, check: () -> Unit) -> Unit,
    private val inFront: () -> Boolean,
    private val close: (instant: Boolean) -> Unit
) {
    // One object per launch: an earlier launch's check must not close the
    // drawer under a later one.
    private var waiting: Any? = null

    // A drawer on screen that no launch is about to close.
    fun staysOpen(visible: Boolean): Boolean = visible && waiting == null

    fun launched() {
        val launch = Any()
        waiting = launch
        // Nothing came in front (split screen, a launch the system dropped):
        // no stop or resume will follow to close it.
        later(COVER_WAIT_MS) { if (waiting === launch && inFront()) finish(instant = false) }
    }

    // The launcher stopped: nobody sees the drawer go.
    fun covered() = finish(instant = true)

    // Back before anything covered the launcher (a dialog, a quick Back):
    // the drawer is on screen, so it closes as it does by hand.
    fun resumed() = finish(instant = false)

    // The drawer closed some other way, or was asked for again.
    fun forget() {
        waiting = null
    }

    private fun finish(instant: Boolean) {
        if (waiting == null) return
        waiting = null
        close(instant)
    }

    companion object {
        // A launch pauses the launcher well within this, even when the app
        // itself is slow to draw.
        const val COVER_WAIT_MS = 1000L
    }
}
