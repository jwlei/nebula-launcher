package com.supernova.launcher.data.imports

import com.supernova.launcher.data.AppOverride

// Nebula: the names apps were given in another launcher, as Nebula's own
// custom names.
internal object ImportedAppNames {

    private const val APPS = "draweritem"

    // Set in an app's flags where its label is one the user typed.
    private const val RENAMED = 1L

    fun read(contents: BackupContents): Map<ForeignApp, String> =
        contents.tables[APPS].orEmpty()
            .filter { ((it.long("flags") ?: 0L) and RENAMED) != 0L && it.text("deepShortcutId").isNullOrEmpty() }
            .mapNotNull { row ->
                val pkg = row.text("packageName")?.takeIf(String::isNotEmpty)
                val label = row.text("label")?.trim()?.takeIf(String::isNotEmpty)
                val user = BackupLayouts.userSerial(row.long("userId"))
                if (pkg == null || label == null) null else ForeignApp(pkg, row.text("activityName"), user) to label
            }.toMap()

    // The names by app key, for the apps on this phone.
    fun keyed(names: Map<ForeignApp, String>, phone: LayoutConverter.Phone): Map<String, String> =
        names.mapNotNull { (app, name) -> DrawerGroupConverter.key(app, phone)?.let { it to name } }.toMap()

    // A name given here already stays: it is the newer one.
    fun applied(overrides: Map<String, AppOverride>, names: Map<String, String>): Map<String, AppOverride> =
        overrides + names.filterKeys { overrides[it]?.customLabel == null }
            .mapValues { (key, name) -> (overrides[key] ?: AppOverride()).copy(customLabel = name) }
}
