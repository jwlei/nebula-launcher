package com.jwlei.nebula.ui

// Nebula: the expanded dock (DockFold) and an app opened with it in reach.
// With its Close after launching off it is still expanded behind the app, and
// Home pressed there comes back to it, as Back does and as an open folder and
// the drawer have it (FolderBehindLaunch, DrawerBehindLaunch). A Home press
// on the home screen itself folds it.
//
// Gesture navigation's swipe home starts with a press off the dock, which
// folds it before the Home press the swipe ends in: that press found nothing
// to fold and ran the home button's action, the drawer by default, on top. So
// a fold by a press is remembered, as a folder card's close is
// (CardSwipeClose), and that Home press counts as the one that folded it.
class DockFoldLaunch(
    private val fold: DockFold,
    settleMs: Long = BehindLaunch.SETTLE_MS,
    private val swipeMs: Long = CardSwipeClose.WINDOW_MS
) {

    private val launch = BehindLaunch(settleMs)

    // When a press that may be a swipe home's folded the dock.
    private var foldedByPressAt: Long? = null

    // Every press on the home screen: whether it folded the dock.
    fun pressed(folded: Boolean, now: Long) {
        foldedByPressAt = now.takeIf { folded }
    }

    // The finger was lifted here: a tap. The system takes a swipe home for
    // its own and cancels it instead.
    fun lifted() {
        foldedByPressAt = null
    }

    fun launched() {
        fold.on(DockFold.Event.LAUNCHED)
        launch.launched()
    }

    fun resumed(now: Long) = launch.resumed(now)

    // A Home press. True when it folded the dock, or the swipe it ends did,
    // and that was its job.
    // fromAnotherApp: the launcher was behind it as Home was pressed.
    fun home(fromAnotherApp: Boolean, now: Long): Boolean {
        val bySwipe = foldedByPressAt?.let { now - it in 0..swipeMs } == true
        foldedByPressAt = null
        if (launch.comesBack(fromAnotherApp, now)) return false
        val was = fold.expanded
        fold.on(DockFold.Event.HOME)
        return bySwipe || (was && !fold.expanded)
    }
}
