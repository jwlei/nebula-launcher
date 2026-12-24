package com.supernova.launcher.onboarding

import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.modes.ScreenGrid
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenLayouts
import com.supernova.launcher.modes.ScreenSettings
import java.util.UUID

// Nebula: the home screen a run of the wizard sets up: in a second run (Quick
// start) the unfolded screen's own, where it has one and shows, else the main
// one. The one for the phone held sideways is left alone: the preview and the
// grids offered are the phone's upright. Every prefs here is as stored.
internal class RunHome(private val isRerun: Boolean, private val wide: Boolean) {

    private fun screen(prefs: LauncherPrefs): ScreenKind =
        if (isRerun) ScreenLayouts.kind(prefs, wide, landscape = false) else ScreenKind.MAIN

    // The settings as that home screen draws them, for the preview and the
    // chosen tiles.
    fun shown(prefs: LauncherPrefs): LauncherPrefs = ScreenLayouts.onScreen(prefs, screen(prefs).key)

    // The layout with its items, also while the launcher, behind Settings
    // since the phone was folded or opened, still has the other's.
    fun layout(prefs: LauncherPrefs, model: LauncherModel): LauncherModel =
        ScreenLayouts.switched(model, screen(prefs)) { UUID.randomUUID().toString() }

    // A choice as it is written for it. A second run plants nothing, so its
    // dock keeps its icons.
    fun writes(chosen: List<PrefWrite<*>>, prefs: LauncherPrefs, model: LauncherModel): List<PrefWrite<*>> {
        if (!isRerun) return chosen
        val kept = OnboardingChoices.keepingDock(chosen, layout(prefs, model), shown(prefs))
        return sizedFor(screen(prefs), kept, prefs)
    }

    // On a screen with a home screen of its own a density's grid and dock are
    // that screen's (ScreenLayouts), and the main one's stay. Another choice
    // of the lot can write the same setting (a preset's colours for the list),
    // so the sizes go on top of it.
    private fun sizedFor(screen: ScreenKind, writes: List<PrefWrite<*>>, prefs: LauncherPrefs): List<PrefWrite<*>> {
        val (sizes, others) = writes.partition { it.spec in SIZES }
        if (screen == ScreenKind.MAIN || sizes.isEmpty()) return writes
        fun size(spec: PrefSpec<Int>, now: Int?): Int? = sizes.lastOrNull { it.spec == spec }?.value as? Int ?: now
        val sized = ScreenSettings.edited(LauncherPreferences.applied(prefs, others)) {
            val now = gridOf(screen)
            val grid = ScreenGrid(
                size(Pref.gridCols, now.cols), size(Pref.gridRows, now.rows), size(Pref.dockCount, now.dock)
            )
            withGrid(screen, grid)
        }
        return others + PrefWrite(Pref.homeScreens, sized.homeScreens)
    }

    private companion object {
        // What a screen has of its own (ScreenGrid).
        val SIZES = setOf<PrefSpec<*>>(Pref.gridCols, Pref.gridRows, Pref.dockCount)
    }
}
