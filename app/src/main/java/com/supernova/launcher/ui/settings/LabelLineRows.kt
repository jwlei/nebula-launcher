package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the last rows of a page's Custom labels: its own Single-line
// labels, and where its labels stand in rows (not the home screen or the
// dock) its own Even row spacing, which does nothing while they take one
// line. Both are Icons and labels' until the page sets them.
internal object LabelLineRows {

    fun of(viewModel: LauncherViewModel, labelContext: LabelContext): List<SettingItem> = listOfNotNull(
        SettingItem.Toggle(
            R.string.label_single_line,
            get = { LabelStyler.singleLineFor(labelContext, it) },
            set = { v -> viewModel.updateLabelOverride(labelContext) { it.copy(singleLine = v) } }
        ),
        SettingItem.Toggle(
            R.string.label_even_rows,
            get = { LabelStyler.evenRows(labelContext, it) },
            set = { v -> viewModel.updateLabelOverride(labelContext) { it.copy(evenRows = v) } },
            subtitle = R.string.label_even_rows_summary
        ).blockedWhen {
            R.string.needs_two_line_labels.takeIf { _ -> LabelStyler.singleLineFor(labelContext, it) }
        }.takeIf { labelContext != LabelContext.DESKTOP && labelContext != LabelContext.DOCK }
    )

    // A list has no rows of tiles to space evenly.
    fun inList(labelContext: LabelContext, prefs: LauncherPrefs): SettingItem.HiddenBy? = when (labelContext) {
        LabelContext.DRAWER -> dependsOn(R.string.drawer_style, prefs.drawerStyle == DrawerStyle.VERTICAL_LIST)
        LabelContext.INDEX ->
            dependsOn(R.string.index_apps_style, IndexApps.stored(prefs).style == DrawerStyle.VERTICAL_LIST)
        else -> null
    }
}
