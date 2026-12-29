package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderBehindBeside
import com.jwlei.nebula.data.FolderOpen
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.ui.settings.FolderOpenRows

// Nebula: the two things done to what is behind an open folder (FolderBehind),
// each with an amount for folders over the home screen and one for those over
// the drawer, 0 being off. This is the one place that reads and writes them:
// the home screen's is a pref, the drawer's stands beside it (FolderBehindBeside).
enum class FolderBehindEffect(val max: Int) {
    DARKEN(FolderBehind.DIM_MAX),
    BLUR(FolderBehind.BLUR_MAX);

    // now is as stored: a shade never set is FolderBehind.DIM_AUTO, not the
    // percent it reads as. was: what it had before it was turned off, 0 for none.
    data class Amount(val now: Int, val was: Int = 0) {
        fun to(amount: Int): Amount = when {
            amount != 0 -> Amount(amount)
            now != 0 -> Amount(0, was = now)
            else -> this
        }

        // On again, with what it had.
        fun back(): Amount = if (now != 0) this else Amount(was)
    }

    data class Amounts(val home: Amount, val drawer: Amount) {
        constructor(both: Int) : this(Amount(both), Amount(both))

        fun at(over: FolderOver): Amount = if (over == FolderOver.HOME) home else drawer

        fun with(over: FolderOver, amount: Amount): Amounts =
            if (over == FolderOver.HOME) copy(home = amount) else copy(drawer = amount)

        fun each(change: (Amount) -> Amount): Amounts = Amounts(change(home), change(drawer))
    }

    fun read(prefs: LauncherPrefs): Amounts {
        val home = if (this == DARKEN) prefs.folders.folderDim else prefs.folders.folderBehindBlur
        val beside = beside(DrawerExtras.of(prefs))
        return Amounts(Amount(home, beside.homeWas), Amount(beside.drawer ?: home, beside.drawerWas))
    }

    // Both places at once, so the drawer keeps its own as the home screen's
    // changes. The same as the home screen's, it is stored as none of its own,
    // and follows a theme, which says one amount.
    fun write(prefs: LauncherPrefs, amounts: Amounts): LauncherPrefs {
        val (home, drawer) = amounts
        val beside = FolderBehindBeside(
            drawer.now.takeIf { it != home.now }, home.was, drawer.was
        )
        return if (this == DARKEN) {
            DrawerExtras.with(prefs.withFolders { copy(folderDim = home.now) }) { copy(folderDimBeside = beside) }
        } else {
            DrawerExtras.with(
                prefs.withFolders { copy(folderBehindBlur = home.now) }
            ) { copy(folderBlurBeside = beside) }
        }
    }

    // In percent, as the Folders page's bar for that place reads.
    fun shown(prefs: LauncherPrefs, over: FolderOver): Int {
        val now = read(prefs).at(over).now
        return if (this == DARKEN) FolderBehind.dimFor(now, fullScreenPage(prefs)) else now.coerceIn(0, max)
    }

    // That bar set. A shade never set stays so at the percent it reads as.
    fun set(prefs: LauncherPrefs, over: FolderOver, percent: Int): LauncherPrefs {
        if (percent != 0 && percent == shown(prefs, over)) return prefs
        val amounts = read(prefs)
        return write(prefs, amounts.with(over, amounts.at(over).to(percent)))
    }

    // That bar as from has it stored: its reset, or the reset's undo.
    fun setFrom(prefs: LauncherPrefs, over: FolderOver, from: LauncherPrefs): LauncherPrefs =
        write(prefs, read(prefs).with(over, read(from).at(over)))

    fun isOn(prefs: LauncherPrefs): Boolean = FolderOver.entries.any { shown(prefs, it) > 0 }

    // On in neither place: each has back what it had, or both an amount to
    // start with. On somewhere already, it stays as it is.
    fun turnedOn(prefs: LauncherPrefs): LauncherPrefs {
        if (isOn(prefs)) return prefs
        val back = write(prefs, read(prefs).each(Amount::back))
        return if (isOn(back)) back else write(prefs, Amounts(if (this == DARKEN) START_DIM else START_BLUR))
    }

    // None in either place, and each keeps what it had, a place with none too.
    fun turnedOff(prefs: LauncherPrefs): LauncherPrefs {
        val on = isOn(prefs)
        return write(prefs, read(prefs).each { if (on) Amount(0, was = it.now) else it.to(0) })
    }

    private fun beside(extras: DrawerExtras): FolderBehindBeside =
        if (this == DARKEN) extras.folderDimBeside else extras.folderBlurBeside

    private fun fullScreenPage(prefs: LauncherPrefs): Boolean =
        FolderOpenRows.pageOpen(FolderLooks.page(prefs), prefs).let {
            it == FolderOpen.FULL_SCREEN || it == FolderOpen.IMMERSIVE
        }

    companion object {
        const val START_DIM = 40
        const val START_BLUR = 50
    }
}
