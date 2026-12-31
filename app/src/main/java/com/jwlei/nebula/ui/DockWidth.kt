package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.settings.DockSidePadding
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the home dock's Width: how far it stands in from the screen's sides,
// its background with the icons in it, which keep their inset. With no
// background it is the icons' room, which is all there is to see, and the
// background to come goes with them: turned on, it has the width set here.
internal object DockWidth {

    private fun hasBackground(prefs: LauncherPrefs): Boolean = prefs.dock.dockBgStyle != DockBgStyle.NONE

    // As stored, in dp.
    fun side(prefs: LauncherPrefs): Int =
        if (hasBackground(prefs)) DockFrame.bgSide(prefs) else DockSidePadding.of(prefs)

    // The icons' room inside the background, at each side.
    fun inset(prefs: LauncherPrefs): Int =
        if (hasBackground(prefs)) (DockSidePadding.of(prefs) - DockFrame.bgSide(prefs)).coerceAtLeast(0) else 0

    fun of(prefs: LauncherPrefs, screenDp: Int, density: Float): BarWidth {
        val scale = if (prefs.dock.dockMatchDesktop) {
            prefs.icons.iconScale * IconFitRoom.desktopFit(prefs, density)
        } else {
            prefs.dock.dockIconScale
        }
        return BarWidth.dock(prefs.dock.dockCount, IconFitRoom.BASE_DP * scale, inset(prefs), screenDp)
    }

    fun with(prefs: LauncherPrefs, side: Int): LauncherPrefs {
        if (side == side(prefs)) return prefs
        val background = hasBackground(prefs)
        val inset = if (background) inset(prefs) else (side(prefs) - DockFrame.bgSide(prefs)).coerceAtLeast(0)
        val icons = DockSidePadding.with(prefs, if (background) side + inset else side)
        // One that rested on the navigation bar goes on from there: its
        // bottom margin is written down as the 0 it was drawn with.
        val rested = background && DockShape.edgesWhenOn(prefs).fullBleed
        return SurfaceSpacing.with(icons, SurfaceId.DOCK) {
            it.copy(
                bgMarginSide = if (background) side else (side - inset).coerceAtLeast(0),
                bgFloats = if (background) true else it.bgFloats,
                marginBottom = if (rested) 0 else it.marginBottom
            )
        }
    }

    // As wide as the screen, whether its background rests on the navigation
    // bar: one whose Width was set keeps its bottom margin there, so the dock
    // doesn't drop as the slider comes to its end.
    fun rests(prefs: LauncherPrefs): Boolean =
        DockFrame.bgSide(prefs) == 0 && !(floats(prefs) && SurfaceSpacing.dockBottomMargin(prefs) > 0)

    fun floats(prefs: LauncherPrefs): Boolean = SurfaceSpacing.of(prefs, SurfaceId.DOCK).bgFloats == true

    // The icons alone, the background staying where it is.
    fun withInset(prefs: LauncherPrefs, inset: Int): LauncherPrefs =
        if (inset == inset(prefs)) prefs else DockSidePadding.with(prefs, DockFrame.bgSide(prefs) + inset)
}
