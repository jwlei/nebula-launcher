package com.jwlei.nebula.ui

import android.os.Build
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefSpec
import com.jwlei.nebula.data.PrefWrite

// Nebula: what is done to the home screen behind something that lies over
// it: darkened, blurred, both or neither, each by its own amount in percent.
// The expanded dock's (DockBehind) and the search window's (SearchBehind)
// are each a setting of its own, with Behind folders' names for the choice
// (FolderBehindParts). No views here, pure for tests: DockFoldMotion and
// SearchBackdrop draw it.
abstract class HomeBehind(private val dimPref: PrefSpec<Int>, private val blurPref: PrefSpec<Int>) {

    protected abstract fun dimOf(prefs: LauncherPrefs): Int

    protected abstract fun blurOf(prefs: LauncherPrefs): Int

    abstract fun with(prefs: LauncherPrefs, dim: Int, blur: Int): LauncherPrefs

    fun dim(prefs: LauncherPrefs): Int = dimOf(prefs).coerceIn(0, MAX)

    fun blur(prefs: LauncherPrefs): Int = blurOf(prefs).coerceIn(0, MAX)

    // The choice the two bars read as.
    fun parts(prefs: LauncherPrefs): FolderBehindParts =
        FolderBehindParts.entries.first { it.darkens == (dim(prefs) > 0) && it.blurs == (blur(prefs) > 0) }

    // That choice made: a part turned on starts at a set amount, one already
    // on keeps its own, one turned off is at 0.
    fun picked(prefs: LauncherPrefs, parts: FolderBehindParts): LauncherPrefs = with(
        prefs,
        dim = amount(parts.darkens, dim(prefs), FolderBehindEffect.START_DIM),
        blur = amount(parts.blurs, blur(prefs), FolderBehindEffect.START_BLUR)
    )

    // Resets, as Behind folders has them (FolderBehindParts). The bars'
    // defaults under the choice as it is now: a fresh install's, with another
    // choice made on them. Back at 0, a bar that was reset would have turned
    // its part off.
    fun defaults(now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs =
        parts(now).let { if (it == parts(fresh)) fresh else picked(fresh, it) }

    // Both amounts as `from` has them: a reset, or its undo.
    fun setFrom(prefs: LauncherPrefs, from: LauncherPrefs): LauncherPrefs = with(prefs, dim(from), blur(from))

    // What stores a change of either, in one go.
    fun writes(changed: LauncherPrefs): List<PrefWrite<*>> =
        listOf(PrefWrite(dimPref, dim(changed)), PrefWrite(blurPref, blur(changed)))

    companion object {
        const val MAX = 100

        // From Android 12, which has the blur of the home screen's views. The
        // wallpaper's needs a phone that blurs behind windows too
        // (WindowBlur.isSupported), and stays sharp without.
        val canBlur: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        // The blur as the window's takes it (WindowBlur.Source.setStrength).
        fun windowStrength(percent: Int): Int = percent.coerceIn(0, MAX) * Pref.BG_BLUR_MAX / MAX

        // And the views', as a radius in dp: at 100% the widest the window's
        // own blur has, which the wallpaper gets beside them.
        fun viewRadiusDp(percent: Int): Float =
            if (canBlur) percent.coerceIn(0, MAX) / MAX.toFloat() * WindowBlur.MAX_RADIUS_DP else 0f
    }
}

private fun amount(on: Boolean, now: Int, start: Int): Int = if (!on) 0 else if (now > 0) now else start
