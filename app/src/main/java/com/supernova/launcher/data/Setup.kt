package com.supernova.launcher.data

import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.ScreenLayouts

// Nebula: a home screen and its settings: the ones in use, or those a backup
// holds (LauncherRepository.backupSetup).
// stored: the settings as they are kept, the main screen's grid among them.
class Setup(val model: LauncherModel, val stored: LauncherPrefs) {

    // With the grid and dock of the screen the layout is for.
    val prefs: LauncherPrefs = ScreenLayouts.onScreen(stored, model.screen)

    val mode: LauncherMode get() = HomeScreens.mode(prefs)

    // The dock the home screen draws, in the list's order, which is what
    // lies over what (DockLayers); empty where it draws none.
    val dock: List<LauncherItem>
        get() = if (HomeScreens.onHome(prefs).dockEnabled) {
            model.items.filter { it.container == ContainerType.DOCK && it.rank in 0 until DockRows.slots(prefs) }
        } else {
            emptyList()
        }
}

// Whether the item is of one of these apps ("userSerial/package/class").
internal fun LauncherItem.isIn(unnamed: Set<String>): Boolean {
    val app = packageName ?: widgetProvider?.substringBefore('/') ?: return false
    return PrivateKeys.covers(unnamed, "$userSerial/$app/")
}
