package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: whether Home screen previews open as they were left, grid or row,
// with the home screen's other page settings. Kept in HomeScreens, as
// LauncherPrefs has no room; a Toggle brings its own reset.
internal object PreviewViewRow {

    fun row(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.previews_remember,
        get = { HomeScreens.of(it).previewsRemembered },
        set = { on ->
            val prefs = HomeScreens.withPreviewsRemembered(viewModel.state.value.prefs, on)
            viewModel.set(Pref.homeScreens, prefs.homeScreens)
        },
        subtitle = R.string.previews_remember_summary
    ).searchableBy(R.string.action_desktop_previews)
}
