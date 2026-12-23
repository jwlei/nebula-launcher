package com.supernova.launcher.modes

import com.supernova.launcher.data.HomeLayout
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.ScreenLayout
import com.supernova.launcher.data.WidgetStacks
import kotlinx.serialization.Serializable

// Nebula: the screens that can have a home screen of their own. MAIN is the
// one every phone has. WIDE is a foldable's inner screen (or any screen a
// tablet profile fits, DeviceProfile.isWide), LANDSCAPE the phone held
// sideways. A screen's key is what the layout is stored under, so it never
// changes.
enum class ScreenKind(val key: String) {
    MAIN(""),
    WIDE("WIDE"),
    LANDSCAPE("LANDSCAPE");

    companion object {
        fun of(key: String): ScreenKind = entries.firstOrNull { it.key == key } ?: MAIN
    }
}

// A screen's own grid and dock; null for the main screen's.
@Serializable
data class ScreenGrid(val cols: Int? = null, val rows: Int? = null, val dock: Int? = null)

// Which screens have a home screen of their own, and their grids by key.
// Part of the HomeScreens pref: LauncherPrefs has no room for a field each.
@Serializable
data class ScreenSettings(
    val wide: Boolean = false,
    val landscape: Boolean = false,
    val grids: Map<String, ScreenGrid> = emptyMap()
) {
    fun has(kind: ScreenKind): Boolean = when (kind) {
        ScreenKind.MAIN -> true
        ScreenKind.WIDE -> wide
        ScreenKind.LANDSCAPE -> landscape
    }

    fun with(kind: ScreenKind, on: Boolean): ScreenSettings = when (kind) {
        ScreenKind.MAIN -> this
        ScreenKind.WIDE -> copy(wide = on)
        ScreenKind.LANDSCAPE -> copy(landscape = on)
    }

    fun gridOf(kind: ScreenKind): ScreenGrid = grids[kind.key] ?: ScreenGrid()

    fun withGrid(kind: ScreenKind, grid: ScreenGrid): ScreenSettings =
        copy(grids = if (grid == ScreenGrid()) grids - kind.key else grids + (kind.key to grid))

    companion object {
        fun of(prefs: LauncherPrefs): ScreenSettings = HomeScreens.of(prefs).screens

        // prefs with the screens' settings changed: what a settings row writes.
        fun edited(prefs: LauncherPrefs, change: ScreenSettings.() -> ScreenSettings): LauncherPrefs =
            HomeScreens.edited(prefs) { copy(screens = screens.change()) }
    }
}

// The home screens, one a screen. The one in use is the model's own items,
// pages, mode and layouts, so everything that edits a home screen edits that;
// the others wait in LauncherModel.screens and come back as they were left.
// This sits over LauncherModes: each screen keeps its own layout per mode.
object ScreenLayouts {

    // The screen the launcher is on. A wide screen held sideways is the wide
    // one when that has a home screen of its own.
    fun kind(prefs: LauncherPrefs, wide: Boolean, landscape: Boolean): ScreenKind {
        val screens = ScreenSettings.of(prefs)
        return when {
            wide && screens.wide -> ScreenKind.WIDE
            landscape && screens.landscape -> ScreenKind.LANDSCAPE
            else -> ScreenKind.MAIN
        }
    }

    fun screenOf(model: LauncherModel): ScreenKind = ScreenKind.of(model.screen)

    // The settings as the screen whose layout shows draws them: its own grid
    // and dock over the main one's. Read from the model's screen, not the
    // device's, so the grid always matches the items drawn on it.
    fun onScreen(prefs: LauncherPrefs, screen: String): LauncherPrefs {
        val grid = screen.takeIf { it.isNotEmpty() }?.let { ScreenSettings.of(prefs).grids[it] } ?: return prefs
        return prefs.copy(
            gridCols = grid.cols ?: prefs.gridCols,
            gridRows = grid.rows ?: prefs.gridRows,
            dockCount = grid.dock ?: prefs.dockCount
        )
    }

    // model showing that screen: the one it showed is kept, and that one's
    // comes back, or starts as a copy of the one left.
    fun switched(model: LauncherModel, to: ScreenKind, newId: () -> String): LauncherModel {
        if (screenOf(model) == to) return model
        val left = ScreenLayout(model.mode, model.layout(), model.layouts)
        val next = model.screens[to.key] ?: copyOf(left, newId)
        return shown(model, next).copy(screen = to.key, screens = model.screens - to.key + (model.screen to left))
    }

    // That screen's home screen as a new copy of the main one, whatever it
    // held. Nothing changes for the main screen itself.
    fun startedAgain(model: LauncherModel, kind: ScreenKind, newId: () -> String): LauncherModel = when {
        kind == ScreenKind.MAIN -> model
        screenOf(model) != kind -> model.copy(screens = model.screens - kind.key)
        else -> model.screens[ScreenKind.MAIN.key]?.let { shown(model, copyOf(it, newId)) } ?: model
    }

    // Every item of the screens that wait.
    fun waitingItems(model: LauncherModel) =
        model.screens.values.flatMap { screen -> screen.home.items + screen.layouts.values.flatMap { it.items } }

    // An edit for every home screen, on the screens that wait: each is shown
    // to it as the screen it is, for an edit that goes by a screen's grid.
    fun onWaiting(model: LauncherModel, edit: (LauncherModel) -> LauncherModel): Map<String, ScreenLayout> =
        model.screens.mapValues { (key, screen) ->
            val on = model.copy(screen = key)
            screen.copy(
                home = edit(on.showing(screen.home)).layout(),
                layouts = screen.layouts.mapValues { (_, layout) -> edit(on.showing(layout)).layout() }
            )
        }

    private fun shown(model: LauncherModel, screen: ScreenLayout): LauncherModel =
        model.showing(screen.home).copy(mode = screen.mode, layouts = screen.layouts)

    private fun copyOf(from: ScreenLayout, newId: () -> String): ScreenLayout = from.copy(
        home = copyOf(from.home, newId),
        layouts = from.layouts.mapValues { (_, layout) -> copyOf(layout, newId) }
    )

    // The items as ones of their own, so taking one off a screen leaves the
    // other screen's. A widget keeps its place and provider but not its id:
    // two items on one id would lose the widget when either is removed. It
    // is bound again as a restored backup's widgets are (RestoredWidgets).
    private fun copyOf(layout: HomeLayout, newId: () -> String): HomeLayout {
        val ids = layout.items.associate { it.id to newId() }
        return layout.copy(
            items = layout.items.map { item ->
                val unbound = WidgetStacks.with(item, WidgetStacks.of(item).map { it.copy(appWidgetId = null) })
                unbound.copy(id = ids.getValue(item.id), folderId = item.folderId?.let { ids[it] ?: it })
            }
        )
    }
}
