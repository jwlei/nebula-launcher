package com.jwlei.nebula.ui

// The folder an app was opened from and that is still open behind that app, as
// with its Close after launching off. Home pressed in the app comes back to it,
// as Back does. A folder that closes as it launches is gone by launched(), so
// the setting needs no asking here.
//
// A folder in the app drawer holds the drawer open under it for as long as it
// is open itself, whatever the drawer's own Close after launching: closed, it
// left the folder floating over the home screen.
//
// W is the folder's window: only the one the launch left open is kept.
class FolderBehindLaunch<W : Any>(private val settleMs: Long = SETTLE_MS) {
    private var window: W? = null
    private var backAt: Long? = null
    private var inDrawer: W? = null

    // A drawer folder was opened over the open drawer. A home folder never is.
    fun openedInDrawer(opened: W?) {
        inDrawer = opened
    }

    // Whether the drawer goes only when the folder open now does.
    fun holdsDrawer(open: W?): Boolean = open != null && open === inDrawer

    // An app was opened, with this folder still showing, or none.
    fun launched(open: W?) {
        window = open
        backAt = null
    }

    // The launcher is in front again: the next Home is a press on the folder.
    fun resumed(now: Long) {
        if (backAt == null) backAt = now
    }

    // fromAnotherApp: the launcher was behind it as Home was pressed.
    fun staysOpen(open: W?, fromAnotherApp: Boolean, now: Long): Boolean {
        if (open == null || open !== window) return false
        return backAt?.let { now - it <= settleMs } ?: fromAnotherApp
    }

    companion object {
        // A swipe home from the recents sends more home intents just after the
        // launcher has resumed (#317): not presses on the folder.
        const val SETTLE_MS = 300L
    }
}
