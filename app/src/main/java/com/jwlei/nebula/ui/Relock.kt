package com.jwlei.nebula.ui

import androidx.lifecycle.viewModelScope
import com.jwlei.nebula.data.LauncherPrefs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// Nebula: whether a lock taken off for a change made now goes on again by
// itself (Relock automatically). One each for Lock home (DesktopLock) and
// Lock drawer (DrawerLock). Held in memory only: it is cleared as Nebula is
// next left or the screen goes off, and a fresh process starts from the stored
// lock as it is.
internal class Relock {
    @Volatile
    var pending = false
        private set

    // Whether this once goes by the padlock's tick (LockPad) rather than by the
    // setting, which the tick starts as; null for the setting.
    private var ticked: Boolean? = null

    // Taken off where the lock stood in the way.
    fun unlocked(relocks: Boolean? = null) {
        pending = true
        ticked = relocks
    }

    // Set by hand: that is the lock's state from now on.
    fun setByHand() {
        pending = false
    }

    // Nebula was left or the screen went off: true, once, when the lock goes on
    // again. relocks: the switch as it is by now, which may have been set since
    // the unlock.
    fun due(relocks: Boolean): Boolean = (pending && (ticked ?: relocks)).also { pending = false }
}

// Nebula was left (NebulaLeft) or the screen went off: each lock taken off goes
// on again if its Relock automatically is on. Not on the way to a new widget's
// setup screen or a new shortcut's: placing it is what the layout was unlocked
// for, and the lock goes on again the next time Nebula is left.
internal fun relockIfPending(viewModel: LauncherViewModel) {
    if (viewModel.pendingWidgetAdd != null || viewModel.pendingShortcut != null) return
    DesktopLock.relockIfPending(viewModel)
    DrawerLock.relockIfPending(viewModel)
}

// What a lock refused, done once its Unlock has taken the lock off (#64). The
// setting is saved first and the state says so a moment later; an action asks
// the lock again on its way, and would be refused a second time before that.
internal fun LauncherViewModel.onceUnlocked(locked: (LauncherPrefs) -> Boolean, then: () -> Unit) {
    viewModelScope.launch {
        withTimeoutOrNull(UNLOCK_WAIT_MS) {
            state.first { !OneLock.refuses(it.prefs, locked(it.prefs)) }
        } ?: return@launch
        then()
    }
}

// Far longer than a setting takes to save. After that it wasn't, and doing it
// late would come out of nowhere.
private const val UNLOCK_WAIT_MS = 2_000L

// For the device tests, which put the stored settings back themselves: a lock
// still waiting to go on again would be written over those.
internal fun dropPendingRelocks() {
    DesktopLock.dropPending()
    DrawerLock.dropPending()
}
