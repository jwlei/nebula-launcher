package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderBehindEffect
import com.supernova.launcher.ui.FolderOver

// Nebula: whose shade and blur the Folders page's preview draws behind its
// folder: the home screen's, but the drawer's from when one of the drawer's
// bars moves until something else is changed or the page is left.
internal class PreviewFolderPlace {

    private var last: LauncherPrefs? = null
    private var over = FolderOver.HOME

    fun follow(prefs: LauncherPrefs): FolderOver {
        val before = last
        last = prefs
        if (before != null && before != prefs) over = changed(before, prefs)
        return over
    }

    fun leave() {
        last = null
        over = FolderOver.HOME
    }

    private fun changed(before: LauncherPrefs, now: LauncherPrefs): FolderOver {
        fun differs(over: FolderOver) =
            FolderBehindEffect.entries.any { it.read(before).at(over).now != it.read(now).at(over).now }
        return if (differs(FolderOver.DRAWER) && !differs(FolderOver.HOME)) FolderOver.DRAWER else FolderOver.HOME
    }
}
