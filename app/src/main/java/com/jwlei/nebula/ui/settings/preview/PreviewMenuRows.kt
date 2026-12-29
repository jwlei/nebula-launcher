package com.jwlei.nebula.ui.settings.preview

import android.os.Build
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.MenuPlace
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.PopupRows

// Nebula: the rows the long-press menu's preview shows: those a home app's
// menu has (LauncherActivity's item menu), in its order. Remove always;
// Uninstall, the extra rows and the app's shortcut only as Menu rows sets
// them. A sample notification on top while notifications are set to show.
internal object PreviewMenuRows {

    enum class Row(val label: Int, val icon: Int, val place: MenuPlace = MenuPlace.ACTION) {
        REMOVE(R.string.remove, R.drawable.ic_menu_remove_item, MenuPlace.REMOVE),
        NEW_FOLDER(R.string.new_folder_group, R.drawable.ic_menu_new_folder),
        APP_INFO(R.string.app_info, R.drawable.ic_menu_info, MenuPlace.APP_INFO),
        EDIT(R.string.edit, R.drawable.ic_menu_edit),
        STORE(R.string.popup_row_store, R.drawable.ic_menu_store),
        CLOSE_APP(R.string.popup_row_close_app, R.drawable.ic_menu_close_app),
        RELAUNCH(R.string.popup_row_relaunch, R.drawable.ic_menu_relaunch),
        SAVE_APK(R.string.popup_row_save_apk, R.drawable.ic_menu_save),
        UNINSTALL(R.string.uninstall, R.drawable.ic_menu_uninstall, MenuPlace.REMOVE)
    }

    data class Shown(val notification: Boolean, val rows: List<Row>, val shortcut: Boolean)

    // What opens under the + of Add to, with the actions as icons: only a
    // drawer app's menu has it, but the page is for that menu too.
    fun addTo(icons: Boolean): List<Int> =
        if (icons) listOf(R.string.add_to_home, R.string.move_to_tab) else emptyList()

    // The extra rows in the order the menu adds them (addExtraRows).
    private val extras = listOf(
        PopupExtraRow.PLAY_STORE to Row.STORE,
        PopupExtraRow.CLOSE_APP to Row.CLOSE_APP,
        PopupExtraRow.RELAUNCH to Row.RELAUNCH,
        PopupExtraRow.SAVE_APK to Row.SAVE_APK,
        // It ends the menu, after Remove (MenuPlace).
        PopupExtraRow.UNINSTALL to Row.UNINSTALL
    )

    // popupItemsHome as stored: "" is the home menu's defaults.
    fun of(popupItemsHome: String, notifications: Boolean, sdk: Int = Build.VERSION.SDK_INT): Shown {
        val set = PopupRows.offered(PopupRows.decode(popupItemsHome, PopupRows.homeDefaults), sdk)
        val rows = listOf(Row.REMOVE, Row.NEW_FOLDER, Row.APP_INFO, Row.EDIT) +
            extras.filter { it.first in set }.map { it.second }
        return Shown(notifications, rows, shortcut = PopupExtraRow.SHORTCUTS in set)
    }
}
