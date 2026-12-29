package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.Spacing
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceRoom

// Nebula: the room in an open folder, in dp. Padding is the gap between
// neighbouring icons (FolderPopup.cellPadPx); margin is the card's edge to its
// content, at its sides, top (marginV) and bottom. Padding below 0 draws the
// edge in closer, taking from the margin, as before the margin could be set.
data class FolderSpacing(
    val paddingH: Int = 0,
    val paddingV: Int = 0,
    val marginH: Int = MARGIN_DEFAULT,
    val marginV: Int = MARGIN_DEFAULT,
    val marginBottom: Int = marginV
) {
    val cardPadH: Int get() = cardPad(marginH, paddingH)

    val cardPadV: Int get() = cardPad(marginV, paddingV)
    val cardPadBottom: Int get() = cardPad(marginBottom, paddingV)

    companion object {
        // The card's padding before the margin could be set (space_ms).
        const val MARGIN_DEFAULT = 12
        const val MARGIN_MAX = 48

        // The edge is the Folders page's Padding rows (SurfaceTemplate), each
        // side the old margin pref's until set; a folder's own look sets
        // those prefs and clears the rows' (FolderLooks).
        fun of(prefs: LauncherPrefs): FolderSpacing {
            val room = SurfaceRoom.of(prefs, SurfaceId.FOLDER, unset(prefs))
            fun edge(dp: Int) = dp.coerceIn(0, MARGIN_MAX)
            return FolderSpacing(
                prefs.folders.folderPaddingH, prefs.folders.folderPaddingV,
                edge(room.paddingSide), edge(room.paddingTop), edge(room.paddingBottom)
            )
        }

        // What the Padding rows read while unset: the margin prefs, the one
        // for top and bottom on both.
        fun unset(prefs: LauncherPrefs) = Spacing(
            paddingTop = prefs.folders.folderMarginV, paddingBottom = prefs.folders.folderMarginV,
            paddingSide = prefs.folders.folderMarginH
        )

        fun cardPad(marginDp: Int, paddingDp: Int): Int = (marginDp + paddingDp.coerceAtMost(0)).coerceAtLeast(0)
    }
}
