package com.supernova.launcher.data

import com.supernova.launcher.modes.LauncherModes

// The layout a restore of a backup writes, on every home screen: without
// what this phone can't show. Nebula: apart from the restore, so that what a
// backup's card says it would change is that too (LauncherRepository.backupSetup).
// skipped: the items of apps that are not here.
internal class RestoredLayout private constructor(val model: LauncherModel, val skipped: List<LauncherItem>) {

    companion object {
        fun of(
            backup: LauncherModel,
            isInstalled: (packageName: String, userSerial: Long) -> Boolean,
            widgetBound: (appWidgetId: Int, provider: String?) -> Boolean
        ): RestoredLayout {
            val migrated = ModelMigrations.migrate(backup)
            // Apps that vanished since the backup would render as dead icons.
            val skipped = SkippedApps.itemsOf(LauncherModes.itemsOf(migrated), isInstalled)
            val missing = skipped.map { it.id }.toSet()
            // A folder left empty goes, and one that held only that folder too.
            // Another launcher's folder of only folders or widgets arrives empty.
            val validated = LauncherModes.onEvery(migrated) { layout ->
                val kept = layout.items.filterNot { it.id in missing }
                RestoredWidgets.withStaleCleared(
                    layout.copy(items = NestedFolders.withEmptyFoldersRemoved(kept)),
                    widgetBound
                )
            }
            return RestoredLayout(validated, skipped)
        }
    }
}
