package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.ShortcutMenu
import com.jwlei.nebula.data.ShortcutMenus

// Nebula (#69): an app's shortcuts for Manage shortcuts: those its menu lists,
// in order, and the hidden ones, those it doesn't publish right now among them.
internal class ShortcutRows(val shown: List<Row>, val hidden: List<Row>) {

    data class Row(val id: String, val label: String, val shown: Boolean)

    companion object {

        // published: each one's id and name, in the app's own order.
        fun of(menu: ShortcutMenu, published: List<Pair<String, String>>): ShortcutRows {
            val names = published.toMap()
            val picked = menu.hidden.map { Row(it.id, names[it.id] ?: it.label, shown = false) }
            val kept = picked.mapTo(HashSet()) { it.id }
            val new = published.filter { (id, _) -> menu.hides(id) && id !in kept }
            return ShortcutRows(
                menu.arranged(published) { it.first }.map { (id, label) -> Row(id, label, shown = true) },
                picked + new.map { (id, label) -> Row(id, label, shown = false) }
            )
        }

        // null where the app has none to manage, or they wait for a lock: a
        // private app's (PackageLock), and a private space's, whose names
        // aren't to be kept outside it.
        fun of(viewModel: LauncherViewModel, prefs: LauncherPrefs, app: LaunchableApp): ShortcutRows? {
            if (app.privateSpace || PackageLock.hides(prefs, app.userSerial, app.packageName)) return null
            val published = PopupShortcuts.sorted(
                viewModel.appCatalog().appShortcuts(app.packageName, app.userSerial)
            ).map { it.id to ShortcutsPage.labelOf(it) }
            return of(ShortcutMenus.of(prefs).of(app.userSerial, app.packageName), published)
                .takeIf { it.shown.isNotEmpty() || it.hidden.isNotEmpty() }
        }
    }
}
