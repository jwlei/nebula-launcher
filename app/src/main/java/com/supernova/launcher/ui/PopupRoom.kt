package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.Spacing
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceRoom
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the long-press menu's padding, in dp, on the template rows of its
// page (SurfaceTemplate): over its first row and under its last, and at its
// sides, each its style's own until set. It has no margins (it opens by
// what was pressed) and never pulls in past its rows.
object PopupRoom {

    // What the rows read while unset: what each style always had.
    fun unset(prefs: LauncherPrefs): Spacing {
        val edge = edgeDp(prefs.popupStyle)
        return Spacing(paddingTop = edge, paddingBottom = edge, paddingSide = 0)
    }

    fun of(prefs: LauncherPrefs): SurfaceRoom = SurfaceRoom.of(prefs, SurfaceId.POPUP, unset(prefs)).let {
        fun pad(dp: Int) = dp.coerceIn(0, SurfaceSpacing.PADDING_MAX)
        it.copy(
            paddingTop = pad(it.paddingTop), paddingBottom = pad(it.paddingBottom), paddingSide = pad(it.paddingSide)
        )
    }

    // Pills carry the surface per row and keep the container all but bare.
    fun edgeDp(style: PopupMenuStyle): Int = when (style) {
        PopupMenuStyle.PILLS -> PILLS_DP
        PopupMenuStyle.BLOCK -> BLOCK_DP
        PopupMenuStyle.ANDROID12 -> ANDROID12_DP
    }

    private const val PILLS_DP = 2
    private const val BLOCK_DP = 8
    private const val ANDROID12_DP = 10
}
