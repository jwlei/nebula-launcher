package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.StyleGestures
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the launcher styles' rows on pages that are not theirs: Labs' switch,
// and on the Gestures page those that differ by style.
// Its other rows read the settings as the home screen has them
// (HomeScreens.onHome), and the view model saves to the style.
class LauncherStylePage(private val viewModel: LauncherViewModel) {

    // Labs only turns the styles on.
    fun labs(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.launcher_styles),
        SettingItem.Toggle(
            R.string.launcher_styles_use,
            get = { HomeScreens.of(it).experimental },
            set = { on -> viewModel.setLauncherMode(on, HomeScreens.of(viewModel.state.value.prefs).mode) },
            subtitle = R.string.launcher_styles_summary
        )
    )

    // First on the Gestures page: whether the gestures under it are the
    // style's, which the row names.
    fun ownGestures(): List<SettingItem> = listOf(
        ownGestures(R.string.style_gestures_own_list, LauncherMode.LIST),
        ownGestures(R.string.style_gestures_own_index, LauncherMode.INDEX)
    )

    // Where the Home button's action runs, and where Home from an app leads:
    // the favorites are the list's home page.
    fun homeOnMain(): List<SettingItem> = listOf(
        homeOnMain(R.string.home_press_page_first, R.string.home_press_page_first_summary)
            .shownFor(LauncherMode.GRID, LauncherMode.INDEX),
        homeOnMain(R.string.list_home_favorites_only, R.string.list_home_favorites_only_summary)
            .shownFor(LauncherMode.LIST)
    )

    fun returnHome(): List<SettingItem> = listOf(
        returnHome(R.string.home_return_default_page, R.string.home_return_default_page_summary)
            .shownFor(LauncherMode.GRID, LauncherMode.INDEX),
        returnHome(R.string.list_return_favorites, R.string.list_return_favorites_summary)
            .shownFor(LauncherMode.LIST)
    )

    // On only in its own style: hidden in another, it is no changed setting there.
    private fun ownGestures(title: Int, mode: LauncherMode): SettingItem = SettingItem.Toggle(
        title,
        get = { HomeScreens.mode(it) == mode && StyleGestures.of(it, mode).own },
        set = viewModel::setOwnGestures,
        subtitle = R.string.style_gestures_own_summary
    ).shownFor(mode)

    private fun homeOnMain(title: Int, summary: Int): SettingItem = SettingItem.Toggle(
        title,
        get = { HomeScreens.onHome(it).homeButtonOnMainPage },
        set = viewModel::setHomeOnMainPage,
        subtitle = summary
    )

    private fun returnHome(title: Int, summary: Int): SettingItem = SettingItem.Toggle(
        title,
        get = { HomeScreens.onHome(it).homeReturnToDefaultPage },
        set = viewModel::setReturnToDefaultPage,
        subtitle = summary
    )
}
