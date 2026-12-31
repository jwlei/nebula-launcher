package com.jwlei.nebula.ui

import android.content.Context
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.settings.DrawerDockSettings
import com.jwlei.nebula.ui.settings.DrawerDockSpacing
import com.jwlei.nebula.ui.settings.SurfaceTemplate
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the drawer dock's Width and Height, as the home dock's (DockWidth,
// DockHeight), over the room it has in its style (DrawerDockSpacing). Its
// margin is counted from the drawer's own side padding, so the full width is a
// margin of less than 0 where the drawer has some.
internal object DrawerDockWidth {

    // The furthest in it could be before it had a Width: the drawer's side
    // padding, its margin and its own side padding, each at its most.
    const val ALWAYS_DP = DrawerAppsRoom.MAX_DP + DrawerDockSettings.ROOM_MAX - DrawerDockSpacing.SIDE_MIN

    private fun dock(prefs: LauncherPrefs): DrawerDock = DrawerExtras.of(prefs).dock

    // How far the background comes in over the icons' cells; 0 or less, and
    // nothing to see without one.
    private fun inward(prefs: LauncherPrefs): Int =
        dock(prefs).let { if (it.background) DrawerDockSpacing.room(prefs, it).paddingSide else 0 }

    // Its icons before they are fitted to their cells: the drawer's own, which
    // are smaller in a list (DrawerController.frequentRowSizes).
    fun iconDp(prefs: LauncherPrefs, density: Float): Float {
        val base = if (prefs.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST) LIST_ICON_DP else IconFitRoom.BASE_DP
        val fit = if (prefs.drawer.drawerMatchDesktop) IconFitRoom.desktopFit(prefs, density) else 1f
        return base * DrawerColumns.iconScale(prefs) * fit * dock(prefs).iconScale / PERCENT
    }

    // Its edge from the screen's, in dp.
    fun side(prefs: LauncherPrefs): Int =
        prefs.drawer.drawerPaddingH + DrawerDockSpacing.room(prefs).marginSide - inward(prefs)

    // As far out as it goes: its cells at the screen's edge.
    fun leastSide(prefs: LauncherPrefs): Int = -inward(prefs)

    fun of(prefs: LauncherPrefs, columns: Int, screenDp: Int, density: Float = 1f): BarWidth =
        BarWidth.dock(columns, iconDp(prefs, density), inward(prefs), screenDp, ALWAYS_DP)

    fun of(context: Context, prefs: LauncherPrefs): BarWidth =
        of(prefs, columns(context, prefs), BarWidth.screenDp(context), context.resources.displayMetrics.density)

    fun columns(context: Context, prefs: LauncherPrefs): Int =
        DrawerColumns.count(prefs, DrawerColumns.Window.screen(context))

    fun with(prefs: LauncherPrefs, side: Int): LauncherPrefs {
        val margin = maxOf(side, leastSide(prefs)) - prefs.drawer.drawerPaddingH + inward(prefs)
        return SurfaceSpacing.with(prefs, SurfaceId.DRAWER_DOCK) {
            it.copy(marginSide = margin.takeUnless { dp -> dp == dock(prefs).marginHDp })
        }
    }

    // The margin as drawn, past the drawer's side padding: within the screen,
    // and never so far in that its icons don't fit (BarWidth.drawn).
    fun margin(prefs: LauncherPrefs, width: BarWidth): Int {
        val padding = prefs.drawer.drawerPaddingH
        val most = width.mostDrawn - padding + inward(prefs)
        return DrawerDockSpacing.room(prefs).marginSide.coerceIn(-padding, most)
    }

    private const val PERCENT = 100f
    private const val LIST_ICON_DP = 40
}

// Nebula: see DrawerDockWidth.
internal object DrawerDockHeight {

    private val PADDING = DrawerDockSpacing.LIMITS.getValue(SurfaceTemplate.Part.PADDING_TOP)

    // The padding over and under its cells that both ends have.
    fun room(prefs: LauncherPrefs): Int = DrawerDockSpacing.room(prefs).let { minOf(it.paddingTop, it.paddingBottom) }

    // Both ends of it, for the height as seen.
    fun both(prefs: LauncherPrefs): Int = DrawerDockSpacing.room(prefs).let { it.paddingTop + it.paddingBottom }

    // What the slider offers, to as much room as the home dock's.
    fun range(prefs: LauncherPrefs): IntRange =
        PADDING.first..maxOf(room(prefs), minOf(DockHeight.MOST, most(prefs)))

    private fun most(prefs: LauncherPrefs): Int =
        room(prefs) + PADDING.last - DrawerDockSpacing.room(prefs).let { maxOf(it.paddingTop, it.paddingBottom) }

    fun with(prefs: LauncherPrefs, room: Int): LauncherPrefs {
        val by = room.coerceIn(PADDING.first, most(prefs)) - room(prefs)
        if (by == 0) return prefs
        val now = DrawerDockSpacing.room(prefs)
        val unset = DrawerDockSpacing.unset(DrawerExtras.of(prefs).dock)
        return SurfaceSpacing.with(prefs, SurfaceId.DRAWER_DOCK) {
            it.copy(
                paddingTop = (now.paddingTop + by).takeUnless { dp -> dp == unset.paddingTop },
                paddingBottom = (now.paddingBottom + by).takeUnless { dp -> dp == unset.paddingBottom }
            )
        }
    }
}
