package com.supernova.launcher.ui

import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.widget.FolderWidgetSettings.HeaderAt
import com.supernova.launcher.widget.FolderWidgetSettings.Side

// Nebula: where an open folder's name row goes on its card (FolderPopup), and
// on the settings' preview of it: at the card's head or its foot, the name at
// the row's start, middle or end (FolderTitleRow), large or not. Apart from
// the views, so it can be tested.
data class FolderNamePlace(val top: Boolean, val side: Side, val large: Boolean) {

    companion object {
        // look: how the folder opens (FolderLooks.opening); one that says no
        // place, as the private space's card, has the name at the foot.
        // largeTitle: Large title is for a card that is the whole screen, and
        // is the name above the apps, so there it wins over a place at the
        // foot. The side picked holds either way. shown: a name that isn't
        // shown takes no room, wherever it would have been.
        fun of(look: FolderLook, largeTitle: Boolean, shown: Boolean): FolderNamePlace {
            if (!shown) return FolderNamePlace(top = false, side = Side.START, large = false)
            val at = look.nameAt ?: HeaderAt.BOTTOM_START
            val large = largeTitle && look.fillsScreen
            return FolderNamePlace(at.top || large, at.side, large)
        }
    }
}
