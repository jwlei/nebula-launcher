package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer

// Nebula: where the drawer's folders go in its list. Kept as two values: the
// switch there was before (drawerFoldersFirst), and which of the other places
// it is (DrawerLetters.foldersLead, foldersLast), so a drawer set up earlier
// draws as it did. All can have its own (AllFolders).
enum class DrawerFolderPlace {
    // Above every app.
    TOP,

    // Under its name's letter, before that letter's apps.
    LETTER_FIRST,

    // Under its name's letter, among the apps as they are sorted.
    LETTER_SORTED,

    // Below every app.
    BOTTOM;

    companion object {
        fun of(prefs: LauncherPrefs): DrawerFolderPlace = when {
            prefs.drawer.drawerFoldersFirst -> TOP
            DrawerExtras.of(prefs).letters.foldersLast -> BOTTOM
            DrawerExtras.of(prefs).letters.foldersLead -> LETTER_FIRST
            else -> LETTER_SORTED
        }

        fun with(prefs: LauncherPrefs, place: DrawerFolderPlace): LauncherPrefs = DrawerLetters.with(prefs) {
            copy(foldersLead = place == LETTER_FIRST, foldersLast = place == BOTTOM)
        }.withDrawer { copy(drawerFoldersFirst = place == TOP) }
    }
}
