package com.jwlei.nebula.ui

// Nebula: whether a lock taken off for a change made now goes on again by
// itself (Relock automatically). One each for Lock home (DesktopLock) and
// Lock drawer (DrawerLock). Held in memory only: it is cleared as Nebula is
// next left or the screen goes off, and a fresh process starts from the stored
// lock as it is.
internal class Relock {
    @Volatile
    private var pending = false

    // Taken off where the lock stood in the way.
    fun unlocked() {
        pending = true
    }

    // Set by hand: that is the lock's state from now on.
    fun setByHand() {
        pending = false
    }

    // Nebula was left or the screen went off: true, once, when the lock goes on
    // again. relocks: the switch as it is by now, which may have been set since
    // the unlock.
    fun due(relocks: Boolean): Boolean = (pending && relocks).also { pending = false }
}

// Nebula was left (NebulaLeft) or the screen went off: each lock taken off goes
// on again if its Relock automatically is on. Not on the way to a new widget's
// setup screen: placing it is what the layout was unlocked for.
internal fun relockIfPending(viewModel: LauncherViewModel) {
    if (viewModel.pendingWidgetAdd != null) return
    DesktopLock.relockIfPending(viewModel)
    DrawerLock.relockIfPending(viewModel)
}
