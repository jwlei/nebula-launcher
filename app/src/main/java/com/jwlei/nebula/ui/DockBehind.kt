package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withDock

// Nebula: behind the expanded dock (DockFold), so its upper rows read as the
// dock's with no background of its own too. Drawn by DockFoldMotion.
object DockBehind : HomeBehind(Pref.dockBehindDim, Pref.dockBehindBlur) {

    override fun dimOf(prefs: LauncherPrefs): Int = prefs.dock.dockBehindDim

    override fun blurOf(prefs: LauncherPrefs): Int = prefs.dock.dockBehindBlur

    override fun with(prefs: LauncherPrefs, dim: Int, blur: Int): LauncherPrefs =
        prefs.withDock { copy(dockBehindDim = dim, dockBehindBlur = blur) }
}
