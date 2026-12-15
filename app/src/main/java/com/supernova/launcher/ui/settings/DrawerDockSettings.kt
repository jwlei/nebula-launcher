package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the drawer dock's rows on the Drawer page: on or off, one for
// every tab or each its own, and its colours, the Dock's until its own.
object DrawerDockSettings {
    private val off: (LauncherPrefs) -> Boolean = { !dock(it).enabled }

    fun toggle(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.drawer_dock,
        get = { dock(it).enabled },
        set = { on -> write(viewModel) { copy(enabled = on) } },
        subtitle = R.string.drawer_dock_summary
    )

    fun perTab(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.drawer_dock_per_tab,
        get = { dock(it).perTab },
        set = { on -> write(viewModel) { copy(perTab = on) } },
        subtitle = R.string.drawer_dock_per_tab_summary
    ).waitsOn(R.string.drawer_dock, off).nested()

    fun own(context: Context, viewModel: LauncherViewModel): SettingItem =
        SurfaceRows.own(context, viewModel, SurfaceId.DRAWER_DOCK).waitsOn(R.string.drawer_dock, off).nested()

    fun colors(context: Context, actions: SettingsCatalogue.Actions): SettingItem =
        SurfaceRows.colors(context, actions, SurfaceId.DRAWER_DOCK, R.string.drawer_dock_colors)
            .waitsOn(R.string.drawer_dock, off).nested()

    private fun dock(prefs: LauncherPrefs): DrawerDock = DrawerExtras.of(prefs).dock

    private fun write(viewModel: LauncherViewModel, change: DrawerDock.() -> DrawerDock) {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        viewModel.set(Pref.drawerExtras, extras.copy(dock = extras.dock.change()).encode())
    }
}
