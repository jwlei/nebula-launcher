package com.supernova.launcher.ui

import com.supernova.launcher.data.AppIndex
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceSpacing

// A letter's apps in their order, and where in it the line goes.
typealias LetterApps = LetterGroups.Arranged<LaunchableApp>

// Nebula: the letters of Search by index with the apps under each, in the
// order set for them (IndexApps.letterOrder, first, line). The one place they are
// sorted: for the panel in the drawer, on the home screen and in the preview,
// whichever apps are revealed and however they are set out.
internal object IndexLetters {

    // columns: how many apps share a row there (LetterGroups counts what goes
    // first in rows). sort: LauncherViewModel.sortedApps; apps level in the
    // order keep the one they came in.
    fun of(
        apps: List<LaunchableApp>,
        prefs: LauncherPrefs,
        columns: Int,
        sort: (List<LaunchableApp>, DrawerSort) -> List<LaunchableApp>
    ): List<Pair<String, LetterApps>> {
        val set = IndexApps.stored(prefs)
        val order = IndexApps.letterOrder(prefs)
        val first = LetterGroups.First(if (order.ranks) set.first else LetterGroups.ALL, columns)
        val groups = AppIndex.group(sort(apps, order), numbersTogether = SurfaceSpacing.numbersTogether(prefs)) {
            it.label
        }
        return groups.map { (letter, its) ->
            val arranged = LetterGroups.within(sort(its, DrawerSort.ALPHA), its, first)
            letter to if (set.line) arranged else arranged.copy(restAt = null)
        }
    }
}
