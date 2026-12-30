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
        ADD_TO(R.string.add_to, R.drawable.ic_menu_add),
        APP_INFO(R.string.app_info, R.drawable.ic_menu_info, MenuPlace.APP_INFO),
        EDIT(R.string.edit, R.drawable.ic_menu_edit),
        STORE(R.string.popup_row_store, R.drawable.ic_menu_store),
        CLOSE_APP(R.string.popup_row_close_app, R.drawable.ic_menu_close_app),
        RELAUNCH(R.string.popup_row_relaunch, R.drawable.ic_menu_relaunch),
        SAVE_APK(R.string.popup_row_save_apk, R.drawable.ic_menu_save),
        UNINSTALL(R.string.uninstall, R.drawable.ic_menu_uninstall, MenuPlace.REMOVE)
    }

    data class Shown(val notification: Boolean, val rows: List<Row>, val shortcut: Boolean)

    // What is folded under Add to.
    val addTo = listOf(R.string.existing_folder, R.string.new_folder_group)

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
        val rows = listOf(Row.REMOVE, Row.ADD_TO, Row.APP_INFO, Row.EDIT) +
            extras.filter { it.first in set }.map { it.second }
        return Shown(notifications, rows, shortcut = PopupExtraRow.SHORTCUTS in set)
    }
}
