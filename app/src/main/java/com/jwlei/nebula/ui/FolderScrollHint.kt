package com.jwlei.nebula.ui

import android.widget.FrameLayout
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.PopupFolderBinding

// Nebula: an open folder's Scroll hint (DrawerExtras.folderScrollHint): its
// apps fade out at an edge with more of them past it, and with the arrow look
// a small arrow is there, as on a Folder widget. Only where they scroll up
// and down: a folder that turns pages has its dots.
internal object FolderScrollHint {

    // The looks a folder has of the long-press menu's: the others are drawn
    // for a menu's rows.
    val looks = listOf(MenuHintLook.SOFT_EDGE, MenuHintLook.SOFT_ARROW)

    // Null with the hint off.
    fun of(prefs: LauncherPrefs): MenuHintLook? =
        DrawerExtras.of(prefs).run { folderHintLook.takeIf { folderScrollHint } }

    // What a card that scrolls so shows. Pure, for tests.
    fun shown(look: MenuHintLook?, scroll: FolderScroll): MenuHintLook? = when {
        look == null || scroll != FolderScroll.VERTICAL -> null
        look in looks -> look
        else -> MenuHintLook.SOFT_EDGE
    }

    // A card is used again, so each one is set outright. text: the arrow's.
    fun wear(binding: PopupFolderBinding, look: MenuHintLook?, text: Int) {
        val grid = binding.folderGrid
        val edge = grid.context.dp(look?.takesDp ?: 0)
        grid.fadeTop = edge
        grid.fadeBottom = edge
        val arrow = look?.arrow == true
        val arrows = binding.folderGridFrame.findViewById<FolderWidgetHint>(R.id.folder_scroll_hint)
            ?: if (arrow) newArrows(binding) else return
        arrows.isVisible = arrow
        arrows.wear(text)
    }

    private fun newArrows(binding: PopupFolderBinding): FolderWidgetHint {
        val frame = binding.folderGridFrame
        return FolderWidgetHint(frame.context, binding.folderGrid, onList = true).also {
            it.id = R.id.folder_scroll_hint
            frame.addView(it, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
    }
}
