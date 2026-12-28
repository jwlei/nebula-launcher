package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.MenuAnimation
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: how the long-press menu opens, on the Animations page and on the
// menu's own, whose preview plays the one picked. Kept in DrawerExtras, as
// LauncherPrefs has no room.
internal object MenuAnimationRow {

    fun of(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem = rows.choice(
        R.string.menu_animation, MenuAnimation.entries,
        { DrawerExtras.of(it).menuAnimation }, { EnumLabels.of(it) },
        subtitle = { prefs ->
            val picked = MenuAnimation.of(prefs)
            val plays = picked.on(prefs.popupStyle) == picked
            context.getString(if (plays) EnumLabels.of(picked) else R.string.menu_animation_unroll_pills)
        }
    ) { animation ->
        viewModel.editDrawerExtras { copy(menuAnimation = animation) }
    }

    fun onMenuPage(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem =
        of(context, viewModel, rows).blockedWhen {
            LauncherSettingsPage.animationsOff(it) ?: LauncherSettingsPage.phoneAnimationsOff(it)
        }
}
