package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite

// Nebula: Folder settings' Behind an open folder: whether what is behind it is
// darkened, blurred, both or neither. Not stored: it is read from the two
// amounts, as their bars show them, and from whether each was switched off
// here (DrawerExtras.folderDimOff, folderBlurOff), which keeps its amount.
enum class FolderBehindParts(val darkens: Boolean, val blurs: Boolean) {
    NOTHING(false, false),
    DARKEN(true, false),
    BLUR(false, true),
    DARKEN_AND_BLUR(true, true);

    // What picking it writes. A part with no amount yet, or one set to 0,
    // starts with one that shows.
    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> = buildList {
        if (darkens && FolderBehind.dimOf(prefs) == 0) add(PrefWrite(Pref.folderDim, START_DIM))
        if (blurs && prefs.folderBehindBlur == 0) add(PrefWrite(Pref.folderBehindBlur, START_BLUR))
        val switched = DrawerExtras.with(prefs) { copy(folderDimOff = !darkens, folderBlurOff = !blurs) }
        add(PrefWrite(Pref.drawerExtras, switched.drawerExtras))
    }

    companion object {
        const val START_DIM = 40
        const val START_BLUR = 50

        fun of(prefs: LauncherPrefs): FolderBehindParts {
            val extras = DrawerExtras.of(prefs)
            val darkens = !extras.folderDimOff && FolderBehind.dimOf(prefs) > 0
            val blurs = !extras.folderBlurOff && prefs.folderBehindBlur > 0
            return entries.first { it.darkens == darkens && it.blurs == blurs }
        }

        // All that was set of them, as from has it: a reset, or its undo.
        fun restored(prefs: LauncherPrefs, from: LauncherPrefs): List<PrefWrite<*>> {
            val then = DrawerExtras.of(from)
            val switched = DrawerExtras.with(prefs) {
                copy(folderDimOff = then.folderDimOff, folderBlurOff = then.folderBlurOff)
            }
            return listOf(
                PrefWrite(Pref.folderDim, from.folderDim),
                PrefWrite(Pref.folderBehindBlur, from.folderBehindBlur),
                PrefWrite(Pref.drawerExtras, switched.drawerExtras)
            )
        }
    }
}
