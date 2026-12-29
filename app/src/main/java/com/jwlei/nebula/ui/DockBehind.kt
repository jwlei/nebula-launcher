package com.jwlei.nebula.ui

import android.os.Build
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withDock

// Nebula: what is done to the home screen behind the expanded dock
// (DockFold): darkened, blurred, both or neither, each by its own amount
// (prefs dockBehindDim, dockBehindBlur), so the dock's upper rows read as
// the dock's with no background of its own too. The dock's alone: Folders'
// Behind folders is another setting, and only its choice's names are shared
// (FolderBehindParts). No views here, pure for tests: DockFoldMotion draws it.
object DockBehind {

    const val MAX = 100

    // The blur at 100%, in dp: the widest the window's own blur has, which
    // the wallpaper gets beside the views (DockFoldMotion).
    const val BLUR_MAX_DP = WindowBlur.MAX_RADIUS_DP

    // From Android 12, which has the blur of the home screen's views. The
    // wallpaper's needs a phone that blurs behind windows too
    // (WindowBlur.isSupported), and stays sharp without.
    val canBlur: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun dim(prefs: LauncherPrefs): Int = prefs.dock.dockBehindDim.coerceIn(0, MAX)

    fun blur(prefs: LauncherPrefs): Int = prefs.dock.dockBehindBlur.coerceIn(0, MAX)

    // The choice the two bars read as.
    fun parts(prefs: LauncherPrefs): FolderBehindParts =
        FolderBehindParts.entries.first { it.darkens == (dim(prefs) > 0) && it.blurs == (blur(prefs) > 0) }

    // The blur as the window's takes it (WindowBlur.Source.setStrength).
    fun windowStrength(percent: Int): Int = percent.coerceIn(0, MAX) * Pref.BG_BLUR_MAX / MAX

    // That choice made: a part turned on starts at a set amount, one already
    // on keeps its own, one turned off is at 0.
    fun picked(prefs: LauncherPrefs, parts: FolderBehindParts): LauncherPrefs = prefs.withDock {
        copy(
            dockBehindDim = amount(parts.darkens, dim(prefs), FolderBehindEffect.START_DIM),
            dockBehindBlur = amount(parts.blurs, blur(prefs), FolderBehindEffect.START_BLUR)
        )
    }

    private fun amount(on: Boolean, now: Int, start: Int): Int = if (!on) 0 else if (now > 0) now else start

    // Resets, as Behind folders has them (FolderBehindParts). The bars'
    // defaults under the choice as it is now: a fresh install's, with another
    // choice made on them. Back at 0, a bar that was reset would have turned
    // its part off.
    fun defaults(now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs =
        parts(now).let { if (it == parts(fresh)) fresh else picked(fresh, it) }

    // Both amounts as `from` has them: a reset, or its undo.
    fun setFrom(prefs: LauncherPrefs, from: LauncherPrefs): LauncherPrefs = prefs.withDock {
        copy(dockBehindDim = dim(from), dockBehindBlur = blur(from))
    }

    // What stores a change of either, in one go.
    fun writes(changed: LauncherPrefs): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.dockBehindDim, dim(changed)),
        PrefWrite(Pref.dockBehindBlur, blur(changed))
    )
}
