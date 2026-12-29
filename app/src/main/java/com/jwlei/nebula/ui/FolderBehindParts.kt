package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite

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

        // Whether the choice reads differently in two setups for what is
        // stored: a shade never set reads by how folders open, which is that
        // setting's change and not this one's.
        fun changed(a: LauncherPrefs, b: LauncherPrefs): Boolean =
            of(a) != of(b) && FolderBehindEffect.entries.any { effect ->
                FolderOver.entries.any { effect.read(a).at(it).now != effect.read(b).at(it).now }
            }

        // The bars' defaults under the choice as it is now: a fresh install's,
        // with another choice made on them. Back at 0, a bar that was reset
        // would have turned Blur off in one place.
        fun defaults(now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs =
            of(now).let { if (it == of(fresh)) fresh else it.picked(fresh) }

        // All four as from has them stored: a reset, or its undo.
        fun setFrom(prefs: LauncherPrefs, from: LauncherPrefs): LauncherPrefs =
            FolderBehindEffect.entries.fold(prefs) { out, effect -> effect.write(out, effect.read(from)) }

        // What stores any change of them, in one go.
        fun writes(changed: LauncherPrefs): List<PrefWrite<*>> = listOf(
            PrefWrite(Pref.folderDim, changed.folders.folderDim),
            PrefWrite(Pref.folderBehindBlur, changed.folders.folderBehindBlur),
            DrawerExtras.of(changed).let { now ->
                PartWrite.extras(changed) {
                    copy(folderDimBeside = now.folderDimBeside, folderBlurBeside = now.folderBlurBeside)
                }
            }
        )
    }
}
