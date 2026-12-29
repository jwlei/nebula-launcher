package com.jwlei.nebula.ui

// Whether a Home press comes back from an app opened here, to what that launch
// left open (FolderBehindLaunch, DrawerBehindLaunch), or is made on it.
class BehindLaunch(private val settleMs: Long = SETTLE_MS) {
    // An app was opened, and the launcher hasn't been in front since.
    var isBehind = false
        private set
    private var backAt: Long? = null

    fun launched() {
        isBehind = true
        backAt = null
    }

    fun forget() {
        isBehind = false
        backAt = null
    }

    // The launcher is in front again: the next Home is a press on it.
    fun resumed(now: Long) {
        if (isBehind) backAt = now
        isBehind = false
    }

    // fromAnotherApp: the launcher was behind it as Home was pressed.
    fun comesBack(fromAnotherApp: Boolean, now: Long): Boolean =
        if (isBehind) fromAnotherApp else backAt?.let { now - it <= settleMs } == true

    companion object {
        // A swipe home from the recents sends more home intents just after the
        // launcher has resumed (#317): not presses on what is open.
        const val SETTLE_MS = 300L
    }
}
