package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: App drawer > Appearance's Corners follow the screen (ui/DrawerCorners).
internal object DrawerCornersRow {

    fun row(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.drawer_screen_corners,
        get = { DrawerExtras.of(it).drawerScreenCorners },
        set = { on ->
            val extras = DrawerExtras.of(viewModel.state.value.prefs)
            viewModel.set(Pref.drawerExtras, extras.copy(drawerScreenCorners = on).encode())
        },
        subtitle = R.string.drawer_screen_corners_summary
    ).searchableBy(R.string.drawer_screen_corners_keywords)
}
