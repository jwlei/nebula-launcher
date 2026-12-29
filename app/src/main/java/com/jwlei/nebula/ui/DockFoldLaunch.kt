package com.jwlei.nebula.ui

// Nebula: the expanded dock (DockFold) and an app opened with it in reach.
// With its Close after launching off it is still expanded behind the app, and
// Home pressed there comes back to it, as Back does and as an open folder and
// the drawer have it (FolderBehindLaunch, DrawerBehindLaunch). A Home press
// on the home screen itself folds it.
class DockFoldLaunch(private val fold: DockFold, settleMs: Long = BehindLaunch.SETTLE_MS) {

    private val launch = BehindLaunch(settleMs)

    fun launched() {
        fold.on(DockFold.Event.LAUNCHED)
        launch.launched()
    }

    fun resumed(now: Long) = launch.resumed(now)

    // A Home press. True when it folded the dock, and that was its job.
    // fromAnotherApp: the launcher was behind it as Home was pressed.
    fun home(fromAnotherApp: Boolean, now: Long): Boolean {
        if (launch.comesBack(fromAnotherApp, now)) return false
        val was = fold.expanded
        fold.on(DockFold.Event.HOME)
        return was && !fold.expanded
    }
}
