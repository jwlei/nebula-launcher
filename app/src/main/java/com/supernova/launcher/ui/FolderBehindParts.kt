package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PartWrite
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite

// Nebula: Folder settings' Behind folders: whether what is behind it is
// darkened, blurred, both or neither. Not stored: it is what the four bars
// under it show, an effect being on that is over 0 on the home screen or in
// the drawer (FolderBehindEffect).
enum class FolderBehindParts(val darkens: Boolean, val blurs: Boolean) {
    NOTHING(false, false),
    DARKEN(true, false),
    BLUR(false, true),
    DARKEN_AND_BLUR(true, true);

    // Picking it, for both places.
    fun picked(prefs: LauncherPrefs): LauncherPrefs =
        FolderBehindEffect.entries.fold(prefs) { out, effect ->
            if (has(effect)) effect.turnedOn(out) else effect.turnedOff(out)
        }

    private fun has(effect: FolderBehindEffect) = if (effect == FolderBehindEffect.DARKEN) darkens else blurs

    companion object {
        fun of(prefs: LauncherPrefs): FolderBehindParts =
            entries.first { parts -> FolderBehindEffect.entries.all { it.isOn(prefs) == parts.has(it) } }

        // All four as from has them stored: a reset, or its undo.
        fun setFrom(prefs: LauncherPrefs, from: LauncherPrefs): LauncherPrefs =
            FolderBehindEffect.entries.fold(prefs) { out, effect -> effect.write(out, effect.read(from)) }

        // What stores any change of them, in one go.
        fun writes(changed: LauncherPrefs): List<PrefWrite<*>> = listOf(
            PrefWrite(Pref.folderDim, changed.folderDim),
            PrefWrite(Pref.folderBehindBlur, changed.folderBehindBlur),
            DrawerExtras.of(changed).let { now ->
                PartWrite.extras(changed) {
                    copy(folderDimBeside = now.folderDimBeside, folderBlurBeside = now.folderBlurBeside)
                }
            }
        )
    }
}
