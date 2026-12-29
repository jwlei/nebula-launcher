package com.jwlei.nebula.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.jwlei.nebula.ui.IndexApps
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelOverride

// Nebula: Even row spacing was a switch on each page: the app drawer's, the
// folders' and Search by index's. Now it is one on Icons and labels
// (labelEvenRows) that a page's Custom labels can set otherwise
// (LabelOverride.evenRows). What each page showed is carried into that as the
// store opens and as a backup is read, once: the pages' own switches are off
// after it. Supernova's fields stay, so its settings still read.
object EvenRowsMove {

    // What each page with rows showed. Search by index set out as the drawer
    // goes by the drawer's, then as now.
    private fun shown(prefs: LauncherPrefs): Map<LabelContext, Boolean> = listOfNotNull(
        LabelContext.DRAWER to (prefs.drawer.drawerEvenRows || prefs.labels.labelEvenRows),
        LabelContext.FOLDER to (prefs.folders.folderEvenRows || prefs.labels.labelEvenRows),
        IndexApps.of(prefs)?.let { LabelContext.INDEX to it.evenRows }
    ).toMap()

    // A page's own switch is on. Off after the move, so it is made once.
    private fun pending(prefs: LauncherPrefs): Boolean =
        prefs.drawer.drawerEvenRows || prefs.folders.folderEvenRows || IndexApps.stored(prefs).evenRows

    // Null with nothing to carry. On for everything when the drawer and the
    // folders both had it; a page that differs from that keeps what it showed
    // in its Custom labels. Labels a page kept while switched off give way to
    // it: what shows now comes first.
    private fun moved(prefs: LauncherPrefs): LauncherPrefs? {
        if (!pending(prefs)) return null
        val shown = shown(prefs)
        val all = shown.getValue(LabelContext.DRAWER) && shown.getValue(LabelContext.FOLDER)
        val labels = shown.entries.fold(LabelConfig.decode(prefs.labels.labelConfig)) { config, (page, on) ->
            val kept = config.stored(page)
            val follows = (config.of(page).evenRows ?: all) == on
            when {
                follows -> config
                kept.off -> config.with(page, LabelOverride(evenRows = on))
                else -> config.with(page, kept.copy(evenRows = on))
            }
        }
        val plain = prefs
            .withLabels { copy(labelEvenRows = all, labelConfig = labels.encode()) }
            .withDrawer { copy(drawerEvenRows = false) }
            .withFolders { copy(folderEvenRows = false) }
        return IndexApps.with(plain) { copy(evenRows = false) }
    }

    fun carried(prefs: LauncherPrefs): LauncherPrefs = moved(prefs) ?: prefs

    object Migration : DataMigration<Preferences> {
        private fun of(values: Preferences) = moved(LauncherPreferences.decode(values))

        override suspend fun shouldMigrate(currentData: Preferences): Boolean = of(currentData) != null

        override suspend fun migrate(currentData: Preferences): Preferences {
            val moved = of(currentData) ?: return currentData
            return currentData.toMutablePreferences().also { target ->
                val writes = listOf(
                    PrefWrite(Pref.labelEvenRows, moved.labels.labelEvenRows),
                    PrefWrite(Pref.drawerEvenRows, false),
                    PrefWrite(Pref.folderEvenRows, false),
                    PrefWrite(Pref.labelConfig, moved.labels.labelConfig),
                    // Search by index's own switch, kept with its layout.
                    PrefWrite(Pref.styleConfig, moved.colors.styleConfig)
                )
                writes.forEach { it.into(target) }
            }
        }

        override suspend fun cleanUp() = Unit
    }
}
