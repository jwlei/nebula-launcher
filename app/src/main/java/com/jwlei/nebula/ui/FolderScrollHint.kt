package com.jwlei.nebula.ui

import android.widget.FrameLayout
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.databinding.PopupFolderBinding

// Nebula: an open folder's Scroll hint (DrawerExtras.folderScrollHint): its
// apps fade out at an edge with more of them past it, under a small arrow, as
// a Folder widget's do. Only where they scroll up and down: a folder that
// turns pages has its dots.
internal object FolderScrollHint {

    // Whether a card shows it. Pure, for tests.
    fun shows(on: Boolean, scroll: FolderScroll): Boolean = on && scroll == FolderScroll.VERTICAL

    // A card is used again, so each one is set outright. text: the arrows'.
    fun wear(binding: PopupFolderBinding, shows: Boolean, text: Int) {
        val grid = binding.folderGrid
        val edge = if (shows) grid.context.dp(FADE_DP) else 0
        grid.fadeTop = edge
        grid.fadeBottom = edge
        val frame = binding.folderGridFrame
        val arrows = frame.findViewById<FolderWidgetHint>(R.id.folder_scroll_hint)
            ?: if (shows) newArrows(binding) else return
        arrows.isVisible = shows
        arrows.wear(text)
    }

    private fun newArrows(binding: PopupFolderBinding): FolderWidgetHint {
        val frame = binding.folderGridFrame
        return FolderWidgetHint(frame.context, binding.folderGrid, onList = true).also {
            it.id = R.id.folder_scroll_hint
            frame.addView(it, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
    }

    // As a Folder widget's: short, for a card of a row or two.
    private const val FADE_DP = 16
}
