package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.MenuItemOrder
import com.jwlei.nebula.ui.MenuZone
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.PopupMenus
import com.jwlei.nebula.ui.PopupRows

// Nebula: Long-press menu items, a page of its own under Long-press menu (#42):
// a line for each optional row of the menus, with a tick for the home screen's
// and one for the app drawer's, in two columns. They are in the menu's own order
// (MenuItemOrder), with the rows it always has greyed among them, and move with
// Contextual entries position. onNotifications: Notifications was ticked, which
// needs access.
internal class MenuItemsPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val onNotifications: () -> Unit
) {

    fun section(): SettingsSection = SettingsSection(
        TITLE,
        listOf(MenuItemRow.Places()) + ORDER.map(::entry) +
            SettingItem.Header(R.string.popup_items_drawer_bars) + row(PopupExtraRow.DRAWER_LOCK) +
            noticeRow(context.getString(R.string.popup_items_note)).leadingCard()
    )

    // Its row on the Long-press menu page, which says how many each menu has.
    fun link(actions: SettingsCatalogue.Actions): SettingItem = SettingItem.Row(
        R.string.popup_menu_rows,
        subtitle = {
            context.getString(R.string.popup_items_summary, PopupRows.homeCount(it), PopupRows.drawerCount(it))
        },
        onClick = { actions.openSection(TITLE) }
    )

    private fun entry(entry: MenuItemOrder.Entry): SettingItem = when (entry) {
        is MenuItemOrder.Choice -> row(entry.row)
        is MenuItemOrder.Fixed -> MenuFixedRow(entry)
        MenuItemOrder.Rule -> MenuRuleRow()
    }.apply { standsAt = { MenuItemOrder.of(MenuZone.of(it)).indexOf(entry) } }

    private fun row(row: PopupExtraRow) = MenuItemRow(row) { change ->
        val before = PopupMenus.of(viewModel.state.value.prefs)
        viewModel.setAll(listOf(com.jwlei.nebula.data.PartWrite.menus(viewModel.state.value.prefs, change)))
        if (!before.notifies && before.change().notifies) onNotifications()
    }

    companion object {
        val TITLE = R.string.popup_menu_rows

        val ORDER = MenuItemOrder.of(MenuZone.TOP)
    }
}
