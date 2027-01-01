package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref

// Nebula: One lock for home and drawer (AppPrefs.oneLock): Lock home and Lock
// drawer stay stored apart, and whatever sets one sets the other too, so that
// all that asks one of them needs to know nothing of this.
internal object OneLock {

    fun on(prefs: LauncherPrefs): Boolean = prefs.app.oneLock

    // Whether what a lock refused can go on: with one lock, once both are off.
    fun refuses(prefs: LauncherPrefs, asked: Boolean): Boolean =
        asked || (on(prefs) && (prefs.home.desktopLocked || DrawerLock.on(prefs)))

    // Made one, two that differ are both locked, and both lock again by
    // themselves if one did: a layout is not left open by this.
    fun set(viewModel: LauncherViewModel, one: Boolean) {
        val prefs = viewModel.state.value.prefs
        viewModel.set(Pref.oneLock, one)
        if (!one) return
        val locked = joined(prefs.home.desktopLocked, DrawerLock.on(prefs))
        val relocks = joined(prefs.home.desktopAutoRelock, DrawerExtras.of(prefs).relock)
        if (locked != null) {
            DesktopLock.put(viewModel, locked) { setByHand() }
            DrawerLock.put(viewModel, locked) { setByHand() }
        }
        if (relocks != null) {
            viewModel.set(Pref.desktopAutoRelock, relocks)
            viewModel.editDrawerExtras { copy(relock = relocks) }
        }
    }

    // What both become; null where they are the same already.
    internal fun joined(home: Boolean, drawer: Boolean): Boolean? = true.takeIf { home != drawer }

    // One of them set: both, when they are one.
    fun put(viewModel: LauncherViewModel, home: Boolean, locked: Boolean, how: Relock.() -> Unit) {
        val both = on(viewModel.state.value.prefs)
        if (home || both) DesktopLock.put(viewModel, locked, how)
        if (!home || both) DrawerLock.put(viewModel, locked, how)
    }
}
