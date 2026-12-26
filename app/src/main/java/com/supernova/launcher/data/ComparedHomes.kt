package com.supernova.launcher.data

import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenSettings
import com.supernova.launcher.modes.layout
import com.supernova.launcher.modes.showing

// Nebula: a backup's home screens held against the ones in use. Each model
// has the screen and the launcher style it was last showing as its own items
// and the others beside them (ScreenLayouts, LauncherModes), so a backup taken
// upright has other items to the fore than the setup in use has sideways. What
// is compared is the same home screen of both: the one in use now.
class ComparedHomes(backup: Setup, current: Setup) {

    private val brought = homesOf(backup.model)
    private val here = homesOf(current.model)

    // The screen in use, where the backup has a home screen for it too. Else
    // that one goes off with the restore, and the main one shows.
    private val screen: String =
        current.model.screen.takeIf { ScreenSettings.of(backup.stored).has(ScreenKind.of(it)) }.orEmpty()

    // A screen with no layout yet starts as a copy of the one before it.
    private val broughtOn = brought[screen] ?: brought.getValue(backup.model.screen)
    private val hereOn = here[screen] ?: here.getValue(current.model.screen)

    // The style in use, else the backup's, else the grid: the first both have.
    private val mode: LauncherMode? =
        listOf(current.mode, backup.mode, LauncherMode.GRID).firstOrNull { it in broughtOn && it in hereOn }

    // Each with that home screen as its own, and no other. Empty in both
    // where they have none in common.
    val then: Setup = showing(backup, broughtOn[mode])
    val now: Setup = showing(current, hereOn[mode])

    // The home screen the restore brings up.
    val shown: Setup = showing(backup, broughtOn[backup.mode] ?: broughtOn[LauncherMode.GRID])

    // Whether the home screens that are not compared differ: another
    // screen's, its grid with it, and the other styles' on this one.
    val otherScreens: Boolean = compared(brought - screen) != compared(here - screen) ||
        (screen.isNotEmpty() && mainGrid(backup) != mainGrid(current))
    val otherStyles: Boolean = compared(mapOf(screen to broughtOn - setOfNotNull(mode))) !=
        compared(mapOf(screen to hereOn - setOfNotNull(mode)))

    // The key of the screen compared, "" for the main one.
    val screenKey: String get() = screen

    private fun showing(setup: Setup, home: HomeLayout?) = Setup(
        setup.model.showing(home ?: HomeLayout())
            .copy(screen = screen, mode = "", layouts = emptyMap(), screens = emptyMap()),
        setup.stored
    )

    private fun mainGrid(setup: Setup) = setup.stored.run { listOf(gridCols, gridRows, dockCount) }

    private companion object {
        // Every home screen there is, by its screen's key and its style.
        fun homesOf(model: LauncherModel): Map<String, Map<LauncherMode, HomeLayout>> =
            model.screens.mapValues { (_, it) -> styles(it.mode, it.home, it.layouts) } +
                (model.screen to styles(model.mode, model.layout(), model.layouts))

        fun styles(mode: String, home: HomeLayout, others: Map<String, HomeLayout>): Map<LauncherMode, HomeLayout> =
            others.mapKeys { (key, _) -> style(key) } + (style(mode) to home)

        fun style(key: String): LauncherMode = LauncherMode.entries.firstOrNull { it.name == key } ?: LauncherMode.GRID

        fun compared(homes: Map<String, Map<LauncherMode, HomeLayout>>) = homes.mapValues { (_, styles) ->
            styles.mapValues { (_, it) -> Triple(SetupChanges.compared(it.items), it.pageCount, it.defaultPage) }
        }
    }
}
