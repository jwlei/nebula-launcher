package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editHomeScreens

// Nebula: whether the page overview opens as it was left, grid or row,
// with the home screen's other page settings. Kept in HomeScreens, as
// LauncherPrefs has no room; a Toggle brings its own reset.
internal object PreviewViewRow {

    fun row(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.previews_remember,
        get = { HomeScreens.of(it).previewsRemembered },
        set = { on -> viewModel.editHomeScreens { HomeScreens.withPreviewsRemembered(it, on) } },
        subtitle = R.string.previews_remember_summary
    ).searchableBy(R.string.action_desktop_previews)
}
