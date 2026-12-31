package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withSearch

// Nebula: behind the floating search window (SearchWindowMode.floats), whose
// home screen shows round it and through it. The full-screen one hides the
// home screen, and has the drawer's own dim and blur. Drawn by SearchBackdrop.
object SearchBehind : HomeBehind(Pref.searchBehindDim, Pref.searchBehindBlur) {

    override fun dimOf(prefs: LauncherPrefs): Int = prefs.search.searchBehindDim

    override fun blurOf(prefs: LauncherPrefs): Int = prefs.search.searchBehindBlur

    override fun with(prefs: LauncherPrefs, dim: Int, blur: Int): LauncherPrefs =
        prefs.withSearch { copy(searchBehindDim = dim, searchBehindBlur = blur) }
}
