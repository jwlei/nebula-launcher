package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.Spacing
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceRoom

// Nebula: the room in an open folder, in dp. Padding is the gap between
// neighbouring icons (FolderPopup.cellPadPx); margin is the card's edge to
// its content, at its sides, top (marginV) and bottom. Padding below 0 still
// draws the edge in closer, taking from the margin, as it did before the
// margin could be set.
data class FolderSpacing(
    val paddingH: Int = 0,
    val paddingV: Int = 0,
    val marginH: Int = MARGIN_DEFAULT,
    val marginV: Int = MARGIN_DEFAULT,
    val marginBottom: Int = marginV
) {
    val cardPadH: Int get() = cardPad(marginH, paddingH)

    // The card's padding at its top, and at its bottom.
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
                prefs.folderPaddingH, prefs.folderPaddingV,
                edge(room.paddingSide), edge(room.paddingTop), edge(room.paddingBottom)
            )
        }

        // What the Padding rows read while unset: the margin prefs, the one
        // for top and bottom on both.
        fun unset(prefs: LauncherPrefs) = Spacing(
            paddingTop = prefs.folderMarginV, paddingBottom = prefs.folderMarginV, paddingSide = prefs.folderMarginH
        )

        fun cardPad(marginDp: Int, paddingDp: Int): Int = (marginDp + paddingDp.coerceAtMost(0)).coerceAtLeast(0)
    }
}
