package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.DockFrame
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: how far the dock's icons stand in from the screen's sides, one row
// (Side padding) over the two values that add up to it: dockPaddingH, which
// counts always, and the icons' side margin (dockMargin, DockFrame.iconSide),
// which counts under a background only. Both are read as they are stored, so
// a dock or a backup from before the two rows became one looks as it did.
// Once the row moves, dockPaddingH holds all of it, with or without a
// background, and the margin is 0.
internal object DockSidePadding {

    fun of(prefs: LauncherPrefs): Int {
        val margin = if (prefs.dockBgStyle == DockBgStyle.NONE) 0 else DockFrame.iconSide(prefs)
        return margin + prefs.dockPaddingH.coerceAtLeast(0)
    }

    // The bottom margin, which is dockMargin's too until it is set, is
    // written down first (withDockSideMargin), and the background's own side
    // never came from it, so only the icons move.
    fun with(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
        SurfaceSpacing.withDockSideMargin(prefs, 0).copy(dockPaddingH = dp)

    // For the row's reset and its Undo, which go by the two values: a margin
    // that waits for a background doesn't outlast a reset, and an Undo
    // brings it back.
    fun differs(a: LauncherPrefs, b: LauncherPrefs): Boolean =
        a.dockPaddingH != b.dockPaddingH || DockFrame.iconSide(a) != DockFrame.iconSide(b)

    fun copied(from: LauncherPrefs, onto: LauncherPrefs): LauncherPrefs =
        SurfaceSpacing.withDockSideMargin(onto, DockFrame.iconSide(from)).copy(dockPaddingH = from.dockPaddingH)
}
