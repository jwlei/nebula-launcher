package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite

// Nebula: Folder settings' Behind an open folder: whether what is behind it is
// darkened, blurred, both or neither. Not stored: it is what the two bars
// under it show, 0 being off.
//
// A part turned off, here or by its bar, keeps the amount it had, for this to
// bring back: that is what DrawerExtras.folderDimOff and folderBlurOff are
// for, over an amount they leave in its pref. The bar reads 0 meanwhile.
enum class FolderBehindParts(val darkens: Boolean, val blurs: Boolean) {
    NOTHING(false, false),
    DARKEN(true, false),
    BLUR(false, true),
    DARKEN_AND_BLUR(true, true);

    // Picking it: a part it adds has its amount back, or one to start with,
    // and one that was on already stays as it is.
    fun picked(prefs: LauncherPrefs): LauncherPrefs {
        val dim = if (darkens) FolderBehind.keptDim(prefs).takeIf { it > 0 } ?: START_DIM else 0
        val blur = if (blurs) prefs.folderBehindBlur.takeIf { it > 0 } ?: START_BLUR else 0
        return withBlur(withDim(prefs, dim), blur)
    }

    companion object {
        const val START_DIM = 40
        const val START_BLUR = 50

        fun of(prefs: LauncherPrefs): FolderBehindParts {
            val darkens = FolderBehind.dimOf(prefs) > 0
            val blurs = FolderBehind.blurOf(prefs) > 0
            return entries.first { it.darkens == darkens && it.blurs == blurs }
        }

        // The bars set to an amount. The amount kept is written only where it
        // is another one, so a shade never set stays the way of opening's.
        fun withDim(prefs: LauncherPrefs, amount: Int): LauncherPrefs {
            val same = amount == 0 || amount == FolderBehind.keptDim(prefs)
            return DrawerExtras.with(if (same) prefs else prefs.copy(folderDim = amount)) {
                copy(folderDimOff = amount == 0)
            }
        }

        fun withBlur(prefs: LauncherPrefs, amount: Int): LauncherPrefs =
            DrawerExtras.with(if (amount == 0) prefs else prefs.copy(folderBehindBlur = amount)) {
                copy(folderBlurOff = amount == 0)
            }

        // Each as from has it stored: a reset, or its undo.
        fun dimFrom(prefs: LauncherPrefs, from: LauncherPrefs): LauncherPrefs =
            DrawerExtras.with(prefs.copy(folderDim = from.folderDim)) {
                copy(folderDimOff = DrawerExtras.of(from).folderDimOff)
            }

        fun blurFrom(prefs: LauncherPrefs, from: LauncherPrefs): LauncherPrefs =
            DrawerExtras.with(prefs.copy(folderBehindBlur = from.folderBehindBlur)) {
                copy(folderBlurOff = DrawerExtras.of(from).folderBlurOff)
            }

        // What stores any of the above, in one go.
        fun writes(changed: LauncherPrefs): List<PrefWrite<*>> = listOf(
            PrefWrite(Pref.folderDim, changed.folderDim),
            PrefWrite(Pref.folderBehindBlur, changed.folderBehindBlur),
            PrefWrite(Pref.drawerExtras, changed.drawerExtras)
        )
    }
}
