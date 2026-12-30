package com.jwlei.nebula.ui

// Nebula: whether a lock taken off for a change made now goes on again by
// itself (Relock automatically). One each for Lock layout (DesktopLock) and
// Lock app drawer (DrawerLock). Held in memory only: it is cleared by the next
// app launch or screen off, and a fresh process starts from the stored lock as
// it is.
internal class Relock {
    @Volatile
    private var pending = false

    // Taken off where the lock stood in the way; relocks: the switch, as it is now.
    fun unlocked(relocks: Boolean) {
        pending = relocks
    }

    // Set by hand: that is the lock's state from now on.
    fun setByHand() {
        pending = false
    }

    // An app was opened or the screen went off: true, once, when the lock goes
    // on again.
    fun due(): Boolean = pending.also { pending = false }
}

// An app was opened or the screen went off: each lock taken off with Relock
// automatically on goes on again.
internal fun relockIfPending(viewModel: LauncherViewModel) {
    DesktopLock.relockIfPending(viewModel)
    DrawerLock.relockIfPending(viewModel)
}
