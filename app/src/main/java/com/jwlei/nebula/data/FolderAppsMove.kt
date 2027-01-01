package com.jwlei.nebula.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences

// Nebula: beside tabs, the apps in folders were left out of All, but for the
// folders set to keep theirs there. Now All shows them unless its own switch
// says not (AllTab.hidesFolderApps). A drawer whose folders are from before
// keeps what it showed: the switch is on, and a folder that kept its apps in
// All is set so. As the store opens and as a backup is read, once: every
// folder stored since says how it is (DrawerGroup.saysInAll).
object FolderAppsMove {

    private fun isOld(raw: String): Boolean =
        !DrawerGroup.saysInAll(raw) && DrawerGroup.decode(raw)?.type == DrawerGroupType.FOLDER

    private fun moved(raw: String): String {
        val folder = DrawerGroup.decode(raw)?.takeIf { isOld(raw) } ?: return raw
        return folder.copy(hideInAll = false.takeIf { folder.keepInMain == true }).encode()
    }

    // Null with nothing to carry.
    private fun moved(prefs: LauncherPrefs): LauncherPrefs? {
        val groups = prefs.drawer.drawerGroups
        if (groups.none(::isOld)) return null
        return DrawerExtras.with(prefs) { hiding() }
            .withDrawer { copy(drawerGroups = groups.map(::moved).toSet()) }
    }

    private fun DrawerExtras.hiding() = copy(allTab = allTab.copy(hidesFolderApps = true))

    fun carried(prefs: LauncherPrefs): LauncherPrefs = moved(prefs) ?: prefs

    object Migration : DataMigration<Preferences> {
        override suspend fun shouldMigrate(currentData: Preferences): Boolean =
            currentData[Pref.drawerGroups.key].orEmpty().any(::isOld)

        override suspend fun migrate(currentData: Preferences): Preferences {
            val moved = moved(LauncherPreferences.decode(currentData)) ?: return currentData
            return currentData.toMutablePreferences().also { target ->
                PrefWrite(Pref.drawerGroups, moved.drawer.drawerGroups).into(target)
                PartWrite.extras(moved) { hiding() }.into(target)
            }
        }

        override suspend fun cleanUp() = Unit
    }
}
