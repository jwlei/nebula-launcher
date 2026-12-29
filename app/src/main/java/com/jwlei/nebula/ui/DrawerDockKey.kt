package com.jwlei.nebula.ui

// Nebula: the part of the drawer dock's key (DrawerController.updateDock)
// that stands for what its entries resolve to. The entries' own keys stay
// the same when an app is made private or hidden, uninstalled, or given
// another name or icon, and the dock is only drawn again when its key moves.
internal object DrawerDockKey {

    // The same for two states that draw the same dock, so a badge count or a
    // page swipe redraws nothing. unlocked: whether the private apps are
    // (AppLock), as a shortcut of one shows only then.
    fun of(state: LauncherUiState, unlocked: Boolean): Int = listOf(
        state.apps, state.prefs.privacy.lockedApps, state.prefs.privacy.hiddenApps, state.model.appOverrides,
        // The order of a docked folder's apps, which its icon shows, and how
        // it shows them.
        state.prefs.drawer.drawerSort, FolderPreviewKey.settings(state.prefs), unlocked
    ).hashCode()
}
