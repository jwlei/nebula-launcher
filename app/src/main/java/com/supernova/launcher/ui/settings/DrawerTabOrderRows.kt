package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerScrollStyle
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.DrawerTabOrder
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: Separate order for other tabs, last in Order on the App drawer page,
// and Separate scrollbar for other tabs, last in Scrollbar (DrawerTabOrder).
// The rows of the same names above, in the same order, are then All's alone,
// so these say in their names which tabs they are for.
// noTabs: why there are none (DrawerTabRows).
internal class DrawerTabOrderRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows,
    private val noTabs: (LauncherPrefs) -> SettingItem.HiddenBy?
) {

    fun order(): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.tab_order,
            get = { DrawerTabOrder.stored(it).own },
            set = { on -> viewModel.editDrawerExtras(DrawerTabOrder.switchOrder(prefs(), on)) },
            subtitle = R.string.tab_order_about
        ).hiddenWhen(noTabs).blockedWhen(::noBar),
        rows.choice(
            R.string.tab_order_sort, DrawerSort.entries,
            { DrawerTabOrder.stored(it).sort }, { EnumLabels.of(it) },
            subtitle = { context.getString(DrawerRowValues.sort(theirs(it))) }
        ) { edit { copy(sort = it) } }.hiddenWhen(::orderFollows).nested(),
        SettingItem.Toggle(
            R.string.tab_order_letters,
            get = { DrawerTabOrder.stored(it).grouped },
            set = { on -> edit { copy(grouped = on) } }
        ).hiddenWhen { orderFollows(it) ?: paged(it) }.nested().blockedWhen {
            R.string.needs_sort_not_custom.takeIf { _ -> DrawerTabOrder.stored(it).sort == DrawerSort.CUSTOM }
        }
    )

    // Pages have no scrollbar.
    fun scrollbar(): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.tab_scrollbar,
            get = { DrawerTabOrder.stored(it).barOwn },
            set = { on -> viewModel.editDrawerExtras(DrawerTabOrder.switchBar(prefs(), on)) },
            subtitle = R.string.tab_scrollbar_about
        ).hiddenWhen { noTabs(it) ?: paged(it) }.blockedWhen(::noBar),
        SettingItem.Toggle(
            R.string.tab_order_scrollbar,
            get = { DrawerTabOrder.stored(it).scrollbar },
            set = { on -> edit { copy(scrollbar = on) } }
        ).hiddenWhen(::barFollows).nested(),
        rows.choice(
            R.string.tab_order_scroller, DrawerScrollStyle.entries,
            { DrawerTabOrder.stored(it).scrollStyle }, { EnumLabels.of(it) },
            subtitle = { context.getString(DrawerRowValues.scrollStyle(theirs(it))) }
        ) { edit { copy(scrollStyle = it) } }.hiddenWhen {
            barFollows(it) ?: needsOn(R.string.tab_order_scrollbar, !DrawerTabOrder.stored(it).scrollbar)
        }.nested(2)
    )

    private fun prefs(): LauncherPrefs = viewModel.state.value.prefs

    private fun theirs(prefs: LauncherPrefs) = DrawerTabOrder.stored(prefs).over(prefs)

    private fun noBar(prefs: LauncherPrefs): Int? =
        R.string.needs_tab_bar_on.takeUnless { OffSwitch.TAB_BAR.isOn(prefs) }

    private fun orderFollows(prefs: LauncherPrefs): SettingItem.HiddenBy? =
        noTabs(prefs) ?: needsOn(R.string.tab_order, !DrawerTabOrder.stored(prefs).own)

    private fun barFollows(prefs: LauncherPrefs): SettingItem.HiddenBy? =
        noTabs(prefs) ?: paged(prefs) ?: needsOn(R.string.tab_scrollbar, !DrawerTabOrder.stored(prefs).barOwn)

    private fun paged(prefs: LauncherPrefs): SettingItem.HiddenBy? =
        dependsOn(R.string.drawer_style, prefs.drawerStyle == DrawerStyle.PAGED_GRID)

    private fun edit(change: DrawerTabOrder.() -> DrawerTabOrder) =
        viewModel.editDrawerExtras(DrawerTabOrder.edit(viewModel.state.value.prefs, change))
}
