package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.MenuHintLook
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: the long-press menu's Scroll hint and what it looks like, under
// Actions as icons (ui/MenuScroller). Kept in DrawerExtras, as LauncherPrefs
// has no room.
internal object MenuHintRows {

    fun of(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.menu_hint,
            get = { DrawerExtras.of(it).menuScrollHint },
            set = { on -> viewModel.editDrawerExtras { copy(menuScrollHint = on) } },
            subtitle = R.string.menu_hint_summary
        ),
        rows.choice(
            R.string.menu_hint_look, MenuHintLook.entries,
            { DrawerExtras.of(it).menuHintLook }, { EnumLabels.of(it) },
            subtitle = { prefs ->
                val look = DrawerExtras.of(prefs).menuHintLook
                val cut = look == MenuHintLook.CUT_ROW
                context.getString(if (cut) R.string.menu_hint_cut_row_value else EnumLabels.of(look))
            }
        ) { look ->
            viewModel.editDrawerExtras { copy(menuHintLook = look) }
        }.hiddenWhen { needsOn(R.string.menu_hint, !DrawerExtras.of(it).menuScrollHint) }.nested()
    )
}
