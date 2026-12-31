package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.MenuZone
import com.jwlei.nebula.ui.PopupMenuStyle
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula: Contextual entries position: where the long-press menu has the app's
// shortcuts (#51), with the rows that are there only for where the item was
// held, and the line between them and the rest (MenuZone). Kept in DrawerExtras with the menu's other looks.
internal object MenuZoneRows {

    fun of(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): List<SettingItem> = listOf(
        rows.choice(
            R.string.menu_context_at, MenuZone.entries,
            { DrawerExtras.of(it).menuContextAt }, ::label,
            subtitle = { context.getString(R.string.menu_context_at_value, context.getString(label(MenuZone.of(it)))) }
        ) { at -> viewModel.editDrawerExtras { copy(menuContextAt = at) } },
        SettingItem.Toggle(
            R.string.menu_context_divider,
            get = { DrawerExtras.of(it).menuContextDivider },
            set = { on -> viewModel.editDrawerExtras { copy(menuContextDivider = on) } },
            subtitle = R.string.menu_context_divider_summary
        ).hiddenWhen {
            // Pills are apart already, with no panel to draw a line on.
            dependsOn(R.string.popup_shape, it.menu.popupStyle == PopupMenuStyle.PILLS)
        }
    )

    private fun label(at: MenuZone): Int =
        if (at == MenuZone.TOP) R.string.tab_bar_top else R.string.tab_bar_bottom
}
