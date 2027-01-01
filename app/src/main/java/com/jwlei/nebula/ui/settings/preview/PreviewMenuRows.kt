package com.jwlei.nebula.ui.settings.preview

import android.os.Build
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.MenuItemOrder
import com.jwlei.nebula.ui.MenuPlace
import com.jwlei.nebula.ui.MenuZone
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.PopupRows

// Nebula: the rows the long-press menu's preview shows: those a home app's
// menu has (LauncherActivity's item menu), in its order (MenuItemOrder). Add to and Edit
// always; the others and the app's shortcut only as Menu rows sets them. A
// sample notification on top while notifications are set to show.
internal object PreviewMenuRows {

    enum class Row(val label: Int, val icon: Int, val place: MenuPlace = MenuPlace.ACTION) {
        REMOVE(R.string.remove, R.drawable.ic_menu_remove_item, MenuPlace.REMOVE),
        ADD_TO(R.string.add_to, R.drawable.ic_menu_add),
        APP_INFO(R.string.app_info, R.drawable.ic_menu_info, MenuPlace.APP_INFO),
        EDIT(R.string.edit, R.drawable.ic_menu_edit),
        WIDGETS(R.string.widgets_row, R.drawable.ic_menu_widgets),
        RESIZE(R.string.widget_resize, R.drawable.ic_menu_resize),
        SHARE(R.string.popup_row_share, R.drawable.ic_menu_share),
        STORE(R.string.popup_row_store, R.drawable.ic_menu_store),
        CLOSE_APP(R.string.popup_row_close_app, R.drawable.ic_menu_close_app),
        RELAUNCH(R.string.popup_row_relaunch, R.drawable.ic_menu_relaunch),
        SAVE_APK(R.string.popup_row_save_apk, R.drawable.ic_menu_save),
        UNINSTALL(R.string.uninstall, R.drawable.ic_menu_uninstall, MenuPlace.REMOVE)
    }

    data class Shown(val notification: Boolean, val rows: List<Row>, val shortcut: Boolean)

    // What Lock home blocks.
    val blocked = setOf(Row.REMOVE, Row.WIDGETS, Row.RESIZE)

    // The rows while locked: left out with Show locked actions on Hidden, else
    // with Remove for one to see it on, had Menu rows left all of them out.
    fun locked(shown: Shown, hidden: Boolean): Shown = when {
        hidden -> shown.copy(rows = shown.rows - blocked)
        shown.rows.any { it in blocked } -> shown
        else -> shown.copy(rows = listOf(Row.REMOVE) + shown.rows)
    }

    // What is folded under Add to.
    val addTo = listOf(R.string.existing_folder, R.string.new_folder_group)

    private val fixed = mapOf(MenuItemOrder.Fixed.ADD_TO to Row.ADD_TO, MenuItemOrder.Fixed.EDIT to Row.EDIT)

    private val choices = mapOf(
        PopupExtraRow.WIDGETS to Row.WIDGETS,
        PopupExtraRow.RESIZE to Row.RESIZE,
        PopupExtraRow.SHARE to Row.SHARE,
        PopupExtraRow.PLAY_STORE to Row.STORE,
        PopupExtraRow.CLOSE_APP to Row.CLOSE_APP,
        PopupExtraRow.RELAUNCH to Row.RELAUNCH,
        PopupExtraRow.SAVE_APK to Row.SAVE_APK,
        PopupExtraRow.APP_INFO to Row.APP_INFO,
        PopupExtraRow.REMOVE to Row.REMOVE,
        PopupExtraRow.UNINSTALL to Row.UNINSTALL
    )

    // popupItemsHome as stored: "" is the home menu's defaults.
    fun of(popupItemsHome: String, notifications: Boolean, sdk: Int = Build.VERSION.SDK_INT): Shown {
        val set = PopupRows.offered(PopupRows.decode(popupItemsHome, PopupRows.homeDefaults), sdk)
        val rows = MenuItemOrder.of(MenuZone.TOP).mapNotNull {
            if (it is MenuItemOrder.Choice) choices[it.row].takeIf { _ -> it.row in set } else fixed[it]
        }
        return Shown(notifications, rows, shortcut = PopupExtraRow.SHORTCUTS in set)
    }
}
