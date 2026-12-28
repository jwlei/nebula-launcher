package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.ListWords

// Nebula: the pages with Custom labels on, by their titles, whose labels go by
// neither the Icon labels card nor Label shadow on Icons and labels. Only
// where labels show: a dock without them has none to look different.
internal fun ownLabelPages(prefs: LauncherPrefs): List<Int> {
    val config = LabelConfig.decode(prefs.labelConfig)
    fun own(place: LabelContext, shown: Boolean) = shown && config.stored(place).active()
    val index = IndexApps.of(prefs)
    return listOfNotNull(
        R.string.settings_section_home.takeIf { own(LabelContext.DESKTOP, prefs.showLabels) },
        R.string.settings_section_dock.takeIf { own(LabelContext.DOCK, prefs.dockEnabled && prefs.dockLabels) },
        R.string.settings_section_drawer.takeIf {
            own(LabelContext.DRAWER, prefs.drawerLabels || prefs.drawerStyle == DrawerStyle.VERTICAL_LIST)
        },
        R.string.settings_section_folders.takeIf { own(LabelContext.FOLDER, prefs.folderLabels) },
        // Set out as the drawer, its labels are the drawer's.
        R.string.action_index_search.takeIf {
            index != null && own(LabelContext.INDEX, index.labels || index.style == DrawerStyle.VERTICAL_LIST)
        },
        // The app drawer's until it has its own: neither is Icons and labels'.
        R.string.settings_section_search.takeIf {
            own(LabelContext.SEARCH, true) || own(LabelContext.DRAWER, true)
        }
    )
}

// "Has its own labels: Dock and Folders", null while every page follows.
internal fun ownLabelsNote(context: Context, prefs: LauncherPrefs): CharSequence? =
    ownLabelPages(prefs).map(context::getString).ifEmpty { null }
        ?.let { context.getString(R.string.labels_own_on, ListWords.join(context, it)) }
