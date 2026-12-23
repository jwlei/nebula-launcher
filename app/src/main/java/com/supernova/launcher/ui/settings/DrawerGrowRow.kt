package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.DrawerGrow
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: App drawer > Layout's Position of the apps (ui/DrawerGrow), for the
// grid and the pages. Named as the A-Z list's Position of the favorites is.
internal object DrawerGrowRow {

    fun row(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem = rows.choice(
        R.string.drawer_grow, DrawerGrow.entries, DrawerGrow::of, ::label,
        // Bottom shows nothing in a drawer its apps fill, so it says when it does.
        subtitle = { prefs ->
            val now = DrawerGrow.of(prefs)
            val how = context.getString(R.string.separator) + context.getString(R.string.drawer_grow_how)
            context.getString(label(now)) + how.takeIf { now == DrawerGrow.BOTTOM }.orEmpty()
        }
    ) { picked -> viewModel.editDrawerExtras { copy(grow = picked) } }
        .describedBy(R.string.drawer_grow_how).searchableBy(R.string.drawer_grow_keywords)
        .hiddenWhen { dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.VERTICAL_LIST) }

    private fun label(grow: DrawerGrow): Int = when (grow) {
        DrawerGrow.TOP -> R.string.tab_bar_top
        DrawerGrow.BOTTOM -> R.string.tab_bar_bottom
    }
}
