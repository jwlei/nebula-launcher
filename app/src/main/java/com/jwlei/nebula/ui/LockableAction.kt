package com.jwlei.nebula.ui

import androidx.annotation.DrawableRes

// Nebula: what a menu row does that Lock home or Lock drawer can block
// (DesktopLock.guarded, DrawerLock.guarded). Blocked, run says so with a way
// to unlock, unless the row is hidden: Show locked actions is off
// (MenuPrefs.popupLockedRows).
class LockableAction(val hidden: Boolean, val run: () -> Unit)

// Its row, left out while it is hidden.
fun NebulaPopupMenu.addRow(
    label: CharSequence, @DrawableRes icon: Int, action: LockableAction, place: MenuPlace = MenuPlace.ACTION
) {
    if (!action.hidden) addRow(label, icon, place, onClick = action.run)
}

// And under a row that opens others.
fun NebulaPopupMenu.Fold.add(
    label: CharSequence, @DrawableRes icon: Int, action: LockableAction, full: CharSequence = label
) {
    if (!action.hidden) add(label, icon, full, action.run)
}
