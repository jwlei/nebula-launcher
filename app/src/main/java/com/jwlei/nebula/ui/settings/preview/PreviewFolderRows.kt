package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderArrangement
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.FolderBehindParts
import com.jwlei.nebula.ui.FolderLooks
import com.jwlei.nebula.ui.FolderPlate
import com.jwlei.nebula.ui.settings.FolderOpenRows

// Nebula: which switch or choice of the Folder icon and folder window groups
// was changed just now, on the Folders page or one folder's own, for a folded
// preview to open over it, as PreviewMenuHint tells for the long-press menu.
// Their bars open it as they are held (HeldRow).
internal class PreviewFolderRows {

    private class Seen(val page: String, val prefs: LauncherPrefs, val own: FolderLook?)

    private var last: Seen? = null

    // The changed row's title, 0 for none. page: which one shows the preview,
    // null for one that isn't of a folder; own: the look of its folder, null
    // on the Folders page.
    fun follow(page: String?, prefs: LauncherPrefs, own: FolderLook?): Int {
        val before = last
        val now = page?.let { Seen(it, prefs, own) }
        last = now
        if (before == null || now == null || before.page != now.page) return 0
        val rows = if (own == null) pageRows else ownRows
        return rows.firstOrNull { (_, value) -> value(before) != value(now) }?.first ?: 0
    }

    companion object {
        private val pageRows = listOf<Pair<Int, (Seen) -> Any?>>(
            R.string.folder_mode to { FolderOpenRows.pageOpen(FolderLooks.page(it.prefs), it.prefs) },
            R.string.folder_look_grow to { FolderLooks.page(it.prefs).grow },
            R.string.folder_card_side to { FolderLooks.page(it.prefs).direction },
            R.string.folder_card_across to { DrawerExtras.of(it.prefs).folderCentred },
            R.string.folder_arrow to { DrawerExtras.of(it.prefs).folderArrow },
            R.string.folder_large_title to { DrawerExtras.of(it.prefs).folderLargeTitle },
            R.string.folder_behind to { FolderBehindParts.of(it.prefs) },
            R.string.folder_icon_apps to { FolderArrangement.of(it.prefs) },
            R.string.folder_icon_plate to { FolderPlate.shown(it.prefs, null) },
            R.string.folder_icon_shape to { it.prefs.folders.folderIconShape },
            R.string.folder_icon_outline to { it.prefs.folders.folderIconOutline },
            R.string.folder_match_window_color to { it.prefs.folders.folderMatchWindowColor },
            R.string.folder_plate_color to { it.prefs.folders.folderPlateColor },
            R.string.swipe_folders_show to { FolderLooks.swipeIcon(it.prefs, null) },
            R.string.folder_badges to { it.prefs.folders.folderBadges }
        )

        private val ownRows = listOf<Pair<Int, (Seen) -> Any?>>(
            R.string.folder_look_open to { it.own?.open },
            R.string.folder_look_grow to { it.own?.grow },
            R.string.folder_card_side to { it.own?.direction },
            R.string.swipe_icon_shows to { it.own?.swipeIcon },
            R.string.folder_icon_apps to { it.own?.iconApps },
            R.string.folder_icon_plate to { it.own?.iconPlate }
        )

        // What Folder icon appearance sets, but for a colour over Material You.
        fun appearance(prefs: LauncherPrefs) = listOf(
            prefs.folders.folderIconShape, prefs.folders.folderIconOutline, prefs.folders.folderMatchWindowColor,
            prefs.folders.folderPlateColor
        )
    }
}
