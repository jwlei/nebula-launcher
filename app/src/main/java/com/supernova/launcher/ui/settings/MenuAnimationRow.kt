package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.MenuAnimation
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: how the long-press menu opens, on the Animations page and on the
// menu's own, whose preview plays the one picked. Kept in DrawerExtras, as
// LauncherPrefs has no room.
internal object MenuAnimationRow {

    fun of(viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem = rows.choice(
        R.string.menu_animation, MenuAnimation.entries,
        { DrawerExtras.of(it).menuAnimation }, { EnumLabels.of(it) }
    ) { animation ->
        viewModel.editDrawerExtras { copy(menuAnimation = animation) }
    }

    fun onMenuPage(viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem =
        of(viewModel, rows).blockedWhen {
            LauncherSettingsPage.animationsOff(it) ?: LauncherSettingsPage.phoneAnimationsOff(it)
        }
}
