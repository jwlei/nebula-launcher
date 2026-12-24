package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DrawerTabSet
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PickSheet
import com.supernova.launcher.ui.PickerLook

// Nebula: what Default tab offers and which of it is in force, for its row on
// the App drawer page and on the Drawer groups page and for All's own page.
// An option is what is stored (Pref.drawerDefaultTab): a group tab's id, or
// ALL. tabs: the group tabs, in their order.
internal class DefaultTabPick(
    private val prefs: LauncherPrefs,
    tabs: List<DrawerGroup>,
    private val text: (Int) -> String
) {
    private val names = tabs.associate { it.id to it.name }
    private val allHidden = DrawerTabSet.hidesAll(prefs, groups = tabs.isNotEmpty())

    // In the bar's order. With All hidden its option is First tab, which is
    // no tab of its own to have a place among them, and leads.
    val options: List<String> = tabs.map { it.id }.let { ids ->
        val at = if (allHidden) 0 else DrawerExtras.of(prefs).allTab.placeAmong(ids)
        ids.take(at) + ALL + ids.drop(at)
    }

    // ALL too for a picked tab since deleted.
    val current: String = prefs.drawerDefaultTab.takeIf { it in names } ?: ALL

    // Whether the drawer opens on the All tab itself.
    val onAll: Boolean get() = current == ALL && !allHidden

    fun label(option: String): String = names[option] ?: DrawerTabSet.startLabel(prefs, text)

    companion object {
        const val ALL = ""

        fun of(
            context: Context,
            viewModel: LauncherViewModel,
            prefs: LauncherPrefs = viewModel.state.value.prefs
        ) = DefaultTabPick(prefs, viewModel.drawerTabGroups(), context::getString)

        // The options on a sheet, where there is no settings row to hang a
        // menu on.
        fun show(context: Context, viewModel: LauncherViewModel) {
            val pick = of(context, viewModel)
            val look = PickerLook.of(context, viewModel.state.value.prefs)
            PickSheet(look, context.getString(R.string.drawer_default_tab), pick.options.map(pick::label))
                .one(pick.options.indexOf(pick.current)) { viewModel.set(Pref.drawerDefaultTab, pick.options[it]) }
        }
    }
}
