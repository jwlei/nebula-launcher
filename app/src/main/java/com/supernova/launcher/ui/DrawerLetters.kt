package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import kotlinx.serialization.Serializable

// Nebula: how the drawer's list goes by its letters (DrawerExtras.letters).
@Serializable
data class DrawerLetters(
    // A letter over each group of apps, and the sort order inside each.
    val grouped: Boolean = false,
    // How many rows of a letter's apps go first where the sort is by use or
    // date (LetterGroups.ALL for every one), the rest by name.
    val first: Int = LetterGroups.ALL,
    // A thin line between those rows and the rest (RestLine).
    val line: Boolean = true,
    // The heading's text, in sp.
    val headingSp: Int = HEADING_SP,
    // Folders at their letter come before its apps (DrawerFolderPlace).
    val foldersLead: Boolean = false,
    // Folders at the top and the private space have an icon in the letter column.
    val marks: Boolean = true,
    // Where a letter picked in the column comes to stand in the list.
    val place: LetterPlace = LetterPlace.TOP,
    // The list leaves the letters their room though they hide until touched
    // (AlphabetLook.roomDp).
    val keepRoom: Boolean = false
) {
    companion object {
        const val HEADING_SP = 14
        const val HEADING_MIN = 10
        const val HEADING_MAX = 48

        fun of(prefs: LauncherPrefs): DrawerLetters = DrawerExtras.of(prefs).letters

        fun with(prefs: LauncherPrefs, change: DrawerLetters.() -> DrawerLetters): LauncherPrefs {
            val extras = DrawerExtras.of(prefs)
            return prefs.copy(drawerExtras = extras.copy(letters = extras.letters.change()).encode())
        }

        // Whether the drawer's list has its headings now: pages have no room
        // for them, and an order dragged by hand is not by letter.
        fun headed(prefs: LauncherPrefs): Boolean =
            of(prefs).grouped && prefs.drawerStyle != DrawerStyle.PAGED_GRID && prefs.drawerSort != DrawerSort.CUSTOM

        // Whether folders have their icon in the letter column: at the top
        // of the list only, as elsewhere they are under a letter.
        fun marksFolders(prefs: LauncherPrefs): Boolean =
            of(prefs).marks && DrawerFolderPlace.of(prefs) == DrawerFolderPlace.TOP

        // Whether the drawer's list has letters to go by at all.
        fun lettered(prefs: LauncherPrefs): Boolean =
            headed(prefs) || prefs.drawerSort.byName || prefs.drawerSort == DrawerSort.CUSTOM
    }
}
