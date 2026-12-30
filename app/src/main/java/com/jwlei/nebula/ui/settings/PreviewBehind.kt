package com.jwlei.nebula.ui.settings

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerOpenCurve
import com.jwlei.nebula.ui.FolderBehind
import com.jwlei.nebula.ui.HomeBehind
import com.jwlei.nebula.ui.SearchBehind
import com.jwlei.nebula.ui.backdrop.BackdropStrength

// Nebula: what lies between the wallpaper and a preview of the drawer's
// side (PreviewFrame.ON_DRAWER), as the launcher has it. The open drawer,
// Search by index and the full-screen search window dim the wallpaper with
// the drawer's scrim and blur it (DrawerController.drawHome); the floating
// search window has the home screen behind it, darkened and blurred by its
// own setting (SearchBehind). Shared by the pinned card and a colour sheet's frame.
object PreviewBehind {

    private const val OPAQUE = 255

    // The wallpaper's blur behind it, as a strength (WindowBlur).
    fun strength(kind: PreviewKind, prefs: LauncherPrefs): Int = when {
        kind !in PreviewFrame.ON_DRAWER -> 0
        floats(kind, prefs) -> HomeBehind.windowStrength(SearchBehind.blur(prefs))
        else -> BackdropStrength.of(prefs, PreviewFrame.drawerSurface(kind))
    }

    // Whether the preview hides the wallpaper, and with it any blur.
    fun hidden(kind: PreviewKind, prefs: LauncherPrefs): Boolean =
        !floats(kind, prefs) && SurfaceOpacity.isOpaque(prefs, PreviewFrame.drawerSurface(kind))

    // The dim drawn over the wallpaper, transparent for a preview that
    // stands on none.
    fun scrim(kind: PreviewKind, prefs: LauncherPrefs): Int = when {
        kind !in PreviewFrame.ON_DRAWER -> Color.TRANSPARENT
        floats(kind, prefs) -> FolderBehind.shade(SearchBehind.dim(prefs))
        else -> ColorUtils.setAlphaComponent(
            Color.BLACK, (DrawerOpenCurve.scrimAlpha(1f, prefs.drawer.drawerBgDim) * OPAQUE).toInt()
        )
    }

    private fun floats(kind: PreviewKind, prefs: LauncherPrefs): Boolean =
        kind == PreviewKind.SEARCH && prefs.search.searchWindowMode.floats
}
