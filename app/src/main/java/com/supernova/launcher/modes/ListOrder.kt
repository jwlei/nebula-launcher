package com.supernova.launcher.modes

import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.LetterGroups

// The A-Z list's rows, each letter's apps in the order the list is set to
// (HomeList.letterSort, letterFirst). A launch changes an order by use and
// brings no new state, and one taken from the next state could move rows
// under a finger. So it is taken anew only when the apps or the settings
// change, and when the list comes back in sight (ListFrame.onShown).
// sort: LauncherViewModel.sortedApps.
class ListOrder(
    private val letterOf: (String) -> String,
    private val sort: (List<LaunchableApp>, DrawerSort) -> List<LaunchableApp>
) {
    var rows = ListRows(emptyList(), letterOf = letterOf)
        private set

    private var apps: List<LaunchableApp> = emptyList()
    private var by = By()

    fun follow(now: List<LaunchableApp>, list: HomeList) {
        // The drawer's own order by use makes a new list of the same apps.
        val sameApps = now === apps || now.toSet() == apps.toSet()
        apps = now
        val next = By.of(list)
        if (sameApps && next == by) return
        by = next
        take()
    }

    // False where nothing but the apps and the settings moves the order.
    fun refresh(): Boolean {
        if (by.sort.ranks) take()
        return by.sort.ranks
    }

    private fun take() {
        rows = if (by.sort == DrawerSort.ALPHA) {
            ListRows(apps, letterOf = letterOf)
        } else {
            ListRows(apps, sort(apps, by.sort), by.first, letterOf)
        }
    }

    // How many rows go first, and how wide those are, only counts in an
    // order by use or date.
    private data class By(
        val sort: DrawerSort = DrawerSort.ALPHA,
        val first: LetterGroups.First = LetterGroups.First()
    ) {
        companion object {
            fun of(list: HomeList): By =
                if (list.letterSort.ranks) {
                    By(list.letterSort, LetterGroups.First(list.letterFirst, if (list.grid) list.columns else 1))
                } else {
                    By(list.letterSort)
                }
        }
    }
}
