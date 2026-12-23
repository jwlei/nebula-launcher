package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: App drawer > Appearance's Corners follow the screen (ui/DrawerCorners).
internal object DrawerCornersRow {

    fun row(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.drawer_screen_corners,
        get = { DrawerExtras.of(it).drawerScreenCorners },
        set = { on -> viewModel.editDrawerExtras { copy(drawerScreenCorners = on) } },
        subtitle = R.string.drawer_screen_corners_summary
    ).searchableBy(R.string.drawer_screen_corners_keywords)
}
