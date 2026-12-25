package com.supernova.launcher.modes

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import kotlinx.serialization.Serializable

// Nebula: the bar of buttons under the pages in edit mode, as Settings > Home
// screen > Edit mode sets it: whether each has its name under it, and their
// order (#11); and whether the pages show their grid's cells meanwhile
// (EditCells). Kept in HomeScreens.
@Serializable
data class EditBar(
    val labels: Boolean = true,
    // EditAction names. By name rather than as the enum, so one from another
    // version is passed over instead of failing the whole read.
    val order: List<String> = emptyList(),
    val cells: Boolean = true
) {
    // Every button once: those in the kept order, then any it doesn't name.
    val actions: List<EditAction>
        get() = order.mapNotNull { name -> EditAction.entries.firstOrNull { it.name == name } }
            .union(EditAction.entries).toList()

    // The action lands at place to, the others closing up round it.
    fun withMoved(action: EditAction, to: Int): EditBar =
        withOrder((actions - action).toMutableList().apply { add(to.coerceIn(0, size), action) })

    // The order it comes in is stored as none.
    fun withOrder(actions: List<EditAction>): EditBar =
        copy(order = if (actions == EditAction.entries) emptyList() else actions.map { it.name })

    companion object {
        fun of(prefs: LauncherPrefs): EditBar = HomeScreens.of(prefs).editBar

        fun edited(prefs: LauncherPrefs, change: EditBar.() -> EditBar): LauncherPrefs =
            HomeScreens.edited(prefs) { copy(editBar = editBar.change()) }
    }
}

// The bar's buttons, in the order it comes with.
enum class EditAction(@StringRes val label: Int, @DrawableRes val icon: Int) {
    WIDGETS(R.string.edit_widgets_shortcuts_short, R.drawable.ic_menu_widgets),
    WALLPAPERS(R.string.home_action_wallpaper, R.drawable.ic_wallpaper),
    SETTINGS(R.string.home_action_settings, R.drawable.ic_tab_settings),
    LOCK(R.string.desktop_locked, R.drawable.ic_lock_open),
    PAGES(R.string.edit_all_pages, R.drawable.ic_edit_pages)
}
