package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula: App drawer > Appearance's Corners follow the screen (ui/DrawerCorners).
internal object DrawerCornersRow {

    fun row(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.drawer_screen_corners,
        get = { DrawerExtras.of(it).drawerScreenCorners },
        set = { on -> viewModel.editDrawerExtras { copy(drawerScreenCorners = on) } },
        subtitle = R.string.drawer_screen_corners_summary
    ).searchableBy(R.string.drawer_screen_corners_keywords)
}
