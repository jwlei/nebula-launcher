package com.jwlei.nebula.ui.settings

import android.content.Context
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerOpenCurve

// Nebula: what lies between the wallpaper and a preview of the drawer's
// side (PreviewFrame.ON_DRAWER), as the launcher has it. The open drawer,
// Search by index and the full-screen search window dim the wallpaper with
// the drawer's scrim and blur it (DrawerController.drawHome); the floating
// search window has its own backdrop over the home screen and no blur
// (SearchController). Shared by the pinned card and a colour sheet's frame.
object PreviewBehind {

    private const val OPAQUE = 255

    fun blurs(kind: PreviewKind, prefs: LauncherPrefs): Boolean =
        kind in PreviewFrame.ON_DRAWER && !floats(kind, prefs)

    // The dim drawn over the wallpaper, transparent for a preview that
    // stands on none.
    fun scrim(context: Context, kind: PreviewKind, prefs: LauncherPrefs): Int = when {
        kind !in PreviewFrame.ON_DRAWER -> Color.TRANSPARENT
        floats(kind, prefs) -> context.getColor(R.color.searchBackdrop)
        else -> ColorUtils.setAlphaComponent(
            Color.BLACK, (DrawerOpenCurve.scrimAlpha(1f, prefs.drawer.drawerBgDim) * OPAQUE).toInt()
        )
    }

    private fun floats(kind: PreviewKind, prefs: LauncherPrefs): Boolean =
        kind == PreviewKind.SEARCH && prefs.search.searchWindowMode.floats
}
