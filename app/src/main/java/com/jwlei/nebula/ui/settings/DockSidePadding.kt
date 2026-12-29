package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DockFrame
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: how far the dock's icons stand in from the screen's sides, one row
// (Side padding) over the two values that add up to it: dockPaddingH, which
// counts always, and the icons' side margin (dockMargin, DockFrame.iconSide),
// which counts under a background only. Both are read as they are stored, so
// a dock or a backup from before the two rows became one looks as it did.
// Once the row moves, dockPaddingH holds all of it, with or without a
// background, and the margin is 0.
internal object DockSidePadding {

    fun of(prefs: LauncherPrefs): Int {
        val margin = if (prefs.dock.dockBgStyle == DockBgStyle.NONE) 0 else DockFrame.iconSide(prefs)
        return margin + prefs.dock.dockPaddingH.coerceAtLeast(0)
    }

    // The bottom margin, which is dockMargin's too until it is set, is
    // written down first (withDockSideMargin), and the background's own side
    // never came from it, so only the icons move.
    fun with(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
        SurfaceSpacing.withDockSideMargin(prefs, 0).withDock { copy(dockPaddingH = dp) }

    // For the row's reset and its Undo, which go by the two values: a margin
    // that waits for a background doesn't outlast a reset, and an Undo
    // brings it back.
    fun differs(a: LauncherPrefs, b: LauncherPrefs): Boolean =
        a.dock.dockPaddingH != b.dock.dockPaddingH || DockFrame.iconSide(a) != DockFrame.iconSide(b)

    fun copied(from: LauncherPrefs, onto: LauncherPrefs): LauncherPrefs =
        SurfaceSpacing.withDockSideMargin(onto, DockFrame.iconSide(from)).withDock {
            copy(dockPaddingH = from.dock.dockPaddingH)
        }
}
