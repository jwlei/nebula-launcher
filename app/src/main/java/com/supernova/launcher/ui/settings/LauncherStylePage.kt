package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.StyleGestures
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the launcher styles' rows on pages that are not theirs: Labs' switch,
// the pieces' way back, and on the Gestures page those that differ by style.
// Its other rows read the settings as the home screen has them
// (HomeScreens.onHome), and the view model saves to the style.
class LauncherStylePage(private val context: Context, private val viewModel: LauncherViewModel) {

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

    // Last on the style's own page.
    fun restore(mode: LauncherMode): SettingItem = SettingItem.Row(
        R.string.mode_restore,
        subtitle = { context.getString(R.string.mode_restore_summary) },
        onClick = viewModel::restorePieces,
        look = SettingItem.RowLook(end = 0)
    ).shownFor(mode)

    // First on the Gestures page: whether the rows under it are the style's.
    fun ownGestures(): SettingItem = SettingItem.Toggle(
        R.string.style_gestures_own,
        get = { StyleGestures.of(it, HomeScreens.mode(it)).own },
        set = viewModel::setOwnGestures,
        subtitle = R.string.style_gestures_own_summary
    ).shownFor(LauncherMode.LIST, LauncherMode.INDEX)

    // Where the Home button's action runs, and where Home from an app leads:
    // the favorites are the list's home page.
    fun homeOnMain(): List<SettingItem> = listOf(
        homeOnMain(R.string.home_button_main_page_only).shownFor(LauncherMode.GRID, LauncherMode.INDEX),
        homeOnMain(R.string.list_home_favorites_only).shownFor(LauncherMode.LIST)
    )

    fun returnHome(): List<SettingItem> = listOf(
        returnHome(R.string.home_return_default_page, R.string.home_return_default_page_summary)
            .shownFor(LauncherMode.GRID, LauncherMode.INDEX),
        returnHome(R.string.list_return_favorites, R.string.list_return_favorites_summary)
            .shownFor(LauncherMode.LIST)
    )

    private fun homeOnMain(title: Int): SettingItem = SettingItem.Toggle(
        title,
        get = { HomeScreens.onHome(it).homeButtonOnMainPage },
        set = viewModel::setHomeOnMainPage
    )

    private fun returnHome(title: Int, summary: Int): SettingItem = SettingItem.Toggle(
        title,
        get = { HomeScreens.onHome(it).homeReturnToDefaultPage },
        set = viewModel::setReturnToDefaultPage,
        subtitle = summary
    )
}
