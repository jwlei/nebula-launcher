package com.supernova.launcher.gesture

// Nebula: an action another app asked for (ExternalActions) that can't run
// yet: the home screen is still starting, or its window has no focus. It
// runs once both are there, unless that takes so long that it would come out
// of nowhere, or Home was pressed meanwhile.
//
// The same action sent twice asks for one thing. The second finds the first's
// panel or dialog open, with the focus, and would wait for it to close only
// to open it again.
internal class WaitingAction {

    private var waiting: GestureBinding? = null
    private var since = 0L

    // The last one run, until the window has the focus back: what it opened
    // is still up.
    private var open: GestureBinding? = null

    // nowMs: a clock that runs on while the phone sleeps. fromElsewhere:
    // another app was in front, so nothing this opened can still be up.
    fun hold(bound: GestureBinding, nowMs: Long, fromElsewhere: Boolean) {
        if (bound == open && !fromElsewhere) return
        waiting = bound
        since = nowMs
    }

    fun take(nowMs: Long): GestureBinding? {
        val bound = waiting
        waiting = null
        return bound?.takeIf { nowMs - since <= WAIT_MS }
    }

    fun drop() {
        waiting = null
    }

    fun ran(bound: GestureBinding) {
        open = bound
    }

    fun focusBack() {
        open = null
    }

    companion object {
        // Longer than a slow phone takes to start the home screen.
        const val WAIT_MS = 10_000L
    }
}
