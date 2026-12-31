package com.jwlei.nebula.ui

import com.jwlei.nebula.data.AppItemEdits
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerShortcut
import com.jwlei.nebula.data.DrawerShortcuts
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withShortcut
import com.jwlei.nebula.data.withoutShortcut

// Nebula: shortcuts put in the drawer's list and taken out of it (#34).
internal object DrawerShortcutEdits {

    // A home item the list can take: an app's shortcut, not a contact, an
    // activity or a launcher action, which have no id with their app.
    fun of(item: LauncherItem, now: Long = System.currentTimeMillis()): DrawerShortcut? {
        val id = item.shortcutId?.takeIf { item.itemType == ItemType.SHORTCUT && item.intentUri == null }
        val pkg = item.packageName
        return if (id == null || pkg == null) null else DrawerShortcut(item.userSerial, pkg, id, item.label, now)
    }

    // Whether its menu has Move to drawer: it leaves one and joins the other.
    fun offered(prefs: LauncherPrefs, item: LauncherItem): Boolean =
        !prefs.home.desktopLocked && !DrawerLock.on(prefs) && of(item) != null

    // With the icon picked for it on the home screen, if any.
    fun add(viewModel: LauncherViewModel, shortcut: DrawerShortcut, item: LauncherItem) {
        viewModel.editDrawerExtras { withShortcut(shortcut) }
        item.shortcutEdit?.takeIf { with(AppItemEdits) { it.hasIcon() } || it.hideLabel }?.let { edit ->
            viewModel.setAppOverride(DrawerShortcuts.entry(shortcut)) { edit.copy(customLabel = null) }
        }
    }

    // Out of the list, and of the drawer dock and the row over the list, whose
    // cells it would leave blank; what puts it back is returned, null for an app.
    fun remove(viewModel: LauncherViewModel, app: LaunchableApp): (() -> Unit)? {
        val before = DrawerExtras.of(viewModel.state.value.prefs)
        val held = before.shortcuts.firstOrNull {
            it.isOf(app.packageName, app.userSerial) && it.id == DrawerShortcuts.idOf(app.className)
        } ?: return null
        viewModel.editDrawerExtras { withoutShortcut(held) }
        return { viewModel.editDrawerExtras { withShortcut(held).copy(dock = before.dock, topRow = before.topRow) } }
    }
}

// An uninstalled app's shortcuts go with it.
internal fun LauncherViewModel.dropDrawerShortcuts(packageName: String, userSerial: Long) {
    if (DrawerExtras.of(state.value.prefs).shortcuts.none { it.isOf(packageName, userSerial) }) return
    editDrawerExtras { copy(shortcuts = shortcuts.filterNot { it.isOf(packageName, userSerial) }) }
}
