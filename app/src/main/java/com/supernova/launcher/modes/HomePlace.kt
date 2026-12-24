package com.supernova.launcher.modes

import com.supernova.launcher.data.HomeLayout
import com.supernova.launcher.data.LauncherModel

// Nebula: one of the home screens a model holds: a screen's (ScreenLayouts),
// in one launcher mode (LauncherModes). Kept with something that can come
// back later, so an Undo tapped after a rotation, a fold or a change of mode
// still finds the home screen it was taken from.
data class HomePlace(val screen: ScreenKind, val mode: LauncherMode) {

    fun shows(model: LauncherModel): Boolean = this == of(model)

    // model with an edit made on this home screen, whether it shows or waits.
    // Nothing changes once the model no longer has it.
    fun edited(model: LauncherModel, edit: (LauncherModel) -> LauncherModel): LauncherModel {
        fun changed(layout: HomeLayout) = edit(model.showing(layout)).layout()
        fun changedAmong(layouts: Map<String, HomeLayout>) =
            layouts[mode.name]?.let { layouts + (mode.name to changed(it)) } ?: layouts
        return when {
            shows(model) -> edit(model)
            screen == ScreenLayouts.screenOf(model) -> model.copy(layouts = changedAmong(model.layouts))
            else -> model.screens[screen.key]?.let { waiting ->
                val next = if (LauncherModes.modeOf(LauncherModel(mode = waiting.mode)) == mode) {
                    waiting.copy(home = changed(waiting.home))
                } else {
                    waiting.copy(layouts = changedAmong(waiting.layouts))
                }
                model.copy(screens = model.screens + (screen.key to next))
            } ?: model
        }
    }

    companion object {
        fun of(model: LauncherModel): HomePlace =
            HomePlace(ScreenLayouts.screenOf(model), LauncherModes.modeOf(model))

        // Every home screen the model holds, the one that shows first.
        fun all(model: LauncherModel): List<HomePlace> {
            fun on(screen: ScreenKind, mode: LauncherMode, waiting: Set<String>) =
                (listOf(mode) + LauncherMode.entries.filter { it.name in waiting }).map { HomePlace(screen, it) }
            val shown = on(ScreenLayouts.screenOf(model), LauncherModes.modeOf(model), model.layouts.keys)
            val others = model.screens.flatMap { (key, screen) ->
                on(ScreenKind.of(key), LauncherModes.modeOf(LauncherModel(mode = screen.mode)), screen.layouts.keys)
            }
            return (shown + others).distinct()
        }
    }
}
