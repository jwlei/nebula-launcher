package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderAppSize
import com.supernova.launcher.ui.FolderBehindEffect
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.FolderPlate
import com.supernova.launcher.ui.FolderSpacing
import com.supernova.launcher.ui.settings.FolderStyleRows
import com.supernova.launcher.ui.settings.FolderWindowRows
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: what of a folder its preview at rest is about (FolderShot).
internal enum class FolderLead {
    // Nothing in particular: the folder and its icon.
    FOLDER,

    // Where its window opens from its icon.
    PLACE,

    // How many apps the window shows.
    COUNT,

    // The window's edges: its corners, border, padding and gaps.
    EDGES,

    // Its padding at the foot.
    FOOT,
    ICON,

    // What lies behind the window.
    BEHIND
}

// Nebula: which of them the row changed last is about, as a bar moves or a
// choice is made, until something else is changed or the page is left. A new
// row of the window's or the icon's look needs its line here.
internal class PreviewFolderLead {

    private class Seen(val prefs: LauncherPrefs, val own: FolderLook?) {
        val opening = FolderStyleRows.opening(prefs, own)
        val extras = DrawerExtras.of(prefs)
        val room = FolderSpacing.of(prefs)
        val style = StyleConfig.decode(prefs.styleConfig).styleFor(SurfaceId.FOLDER)
    }

    private var last: Seen? = null

    var now = FolderLead.FOLDER
        private set

    // own: the look of the folder whose own page it is, null on the Folders page.
    fun follow(prefs: LauncherPrefs, own: FolderLook?): FolderLead {
        val before = last
        val seen = Seen(prefs, own)
        last = seen
        when {
            before == null || (before.own == null) != (own == null) -> now = FolderLead.FOLDER
            before.prefs != prefs || before.own != own -> now = changed(before, seen)
        }
        return now
    }

    fun leave() {
        now = FolderLead.FOLDER
    }

    // Several at once are a reset or a theme, which are about the whole folder.
    // But a folder's own page sets its top and its foot with one bar.
    private fun changed(before: Seen, now: Seen): FolderLead {
        val changed = reads.filterValues { read -> read(before) != read(now) }.keys
        return (if (FolderLead.EDGES in changed) changed - FolderLead.FOOT else changed)
            .singleOrNull() ?: FolderLead.FOLDER
    }

    private companion object {
        val reads = mapOf<FolderLead, (Seen) -> Any?>(
            FolderLead.PLACE to {
                listOf(
                    it.prefs.folderMode, it.opening.open, it.opening.direction, it.opening.grow,
                    it.extras.folderCentred, it.extras.folderArrow
                )
            },
            FolderLead.COUNT to { listOf(it.prefs.folderColumns, it.opening.rows) },
            FolderLead.EDGES to {
                listOf(
                    it.room.copy(marginBottom = 0), FolderWindowRows.cornerOf(it.prefs),
                    it.style.borderWidth, it.style.borderColor, it.style.borderSides, it.style.borderType
                )
            },
            FolderLead.FOOT to { it.room.marginBottom },
            FolderLead.ICON to {
                listOf(
                    FolderArrangement.of(it.prefs), FolderAppSize.of(it.prefs), FolderPlate.shown(it.prefs, it.own),
                    FolderLooks.swipeIcon(it.prefs, it.own), PreviewFolderRows.appearance(it.prefs),
                    it.prefs.folderBadges
                )
            },
            FolderLead.BEHIND to { seen -> FolderBehindEffect.entries.map { it.read(seen.prefs) } }
        )
    }
}
