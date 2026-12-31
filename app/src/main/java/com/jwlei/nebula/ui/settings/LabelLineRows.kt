package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.IndexApps
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelStyler
import com.jwlei.nebula.ui.LauncherViewModel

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
        LabelContext.DRAWER -> dependsOn(R.string.drawer_style, prefs.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST)
        LabelContext.INDEX ->
            dependsOn(R.string.index_apps_style, IndexApps.stored(prefs).style == DrawerStyle.VERTICAL_LIST)
        else -> null
    }
}
