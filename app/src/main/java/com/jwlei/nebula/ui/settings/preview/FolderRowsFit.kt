package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.core.view.isVisible
import com.jwlei.nebula.data.AppCatalog
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.PopupFolderBinding
import com.jwlei.nebula.ui.FolderGridRoom
import com.jwlei.nebula.ui.FolderLooks
import com.jwlei.nebula.ui.FolderLabelAt
import com.jwlei.nebula.ui.FolderMemberAdapter
import com.jwlei.nebula.ui.FolderMode
import com.jwlei.nebula.ui.FolderNamePlace
import com.jwlei.nebula.ui.FolderPageDots
import com.jwlei.nebula.ui.FolderPopup
import com.jwlei.nebula.ui.FolderScrollHint
import com.jwlei.nebula.ui.FolderSpacing
import com.jwlei.nebula.ui.dp

// Nebula: how many whole rows the folder's window would have room for on this
// screen, for the Folders preview to show no more. Counted by the window's own
// parts: its card and a tile of it, never shown, and its sum (FolderGridRoom).
internal class FolderRowsFit(private val context: Context) {

    // most: without the page dots; overDots: over them, for a folder that
    // turns pages. The same in one that scrolls.
    data class Rows(val most: Int, val overDots: Int = most)

    // label: the longest on it, which can take two lines. overDock: it opens
    // over the home screen, and not over the drawer.
    data class Folder(
        val prefs: LauncherPrefs,
        val opening: FolderLook,
        val label: String,
        val overDock: Boolean
    )

    private val popup by lazy { FolderPopup(context) }
    private val card by lazy { PopupFolderBinding.inflate(LayoutInflater.from(context)) }

    // Asked at every step of a bar, most of which change none of it.
    private var last: Pair<Any, Rows>? = null

    fun of(folder: Folder, columns: Int, catalog: AppCatalog): Rows {
        val screen = screen(folder)
        val asked = Triple(folder, columns, screen)
        last?.let { (key, rows) -> if (key == asked) return rows }
        return measured(folder, columns, screen, catalog).also { last = asked to it }
    }

    private fun measured(
        folder: Folder, columns: Int, screen: FolderGridRoom.Screen, catalog: AppCatalog
    ): Rows {
        val prefs = folder.prefs
        dress(folder)
        val around = FolderGridRoom.Card(
            immersive = folder.opening.mode(prefs.folders.folderMode) == FolderMode.IMMERSIVE,
            fill = folder.opening.fillsScreen, named = prefs.folders.folderShowName, around = popup.aroundGrid(card)
        )
        val room = FolderGridRoom(screen, around) { context.dp(it) }
        val row = rowHeight(folder, columns, catalog)
        val under = FolderScrollHint.dotsUnder(FolderScrollHint.of(prefs), prefs.folders.folderScroll)
        val dots = if (under) {
            FolderPageDots.heightOf(card.folderPageDots, FolderPageDots.Look.of(context, prefs))
        } else {
            0
        }
        return Rows(room.height() / row, room.height(dots) / row)
    }

    // The card's padding and its name row, as the window sets them.
    private fun dress(folder: Folder) {
        val prefs = folder.prefs
        val named = prefs.folders.folderShowName
        popup.spacing = FolderSpacing.of(prefs)
        popup.padCard(card)
        card.folderTitle.visibility = if (named) View.VISIBLE else View.GONE
        card.folderCount.isVisible = named && prefs.folders.folderShowCount
        card.folderEditButton.isVisible = named
        val largeTitle = DrawerExtras.of(prefs).folderLargeTitle
        popup.placeName(card, FolderNamePlace.of(folder.opening, largeTitle, named))
    }

    private fun rowHeight(folder: Folder, columns: Int, catalog: AppCatalog): Int {
        val prefs = folder.prefs
        val spacing = popup.spacing
        val tiles = FolderMemberAdapter(
            catalog, prefs.folders.folderLabels, prefs, FolderLooks.iconScale(prefs), onClick = {}, onLongPress = null
        )
        tiles.labelAt = FolderLabelAt.of(prefs)
        val padH = FolderPopup.cellPadPx(context, spacing.paddingH)
        tiles.cellPaddingPx = padH to FolderPopup.cellPadPx(context, spacing.paddingV)
        val grid = FolderPopup.gridWidthPx(context, columns, tiles.tile, padH, context.dp(spacing.cardPadH))
        tiles.cellWidthPx = grid / columns
        val app = LauncherItem(
            id = "", itemType = ItemType.APP, container = ContainerType.FOLDER, label = folder.label
        )
        return popup.measureCellHeight(tiles, listOf(app), tiles.cellWidthPx)
    }

    // The home screen's window is as large as this one, bars and all; the dock
    // is where it last was (FolderGridRoom.noteDock). Before Android 11 the
    // bars are known only from a window that is up, and left out.
    private fun screen(folder: Folder): FolderGridRoom.Screen {
        val metrics = context.resources.displayMetrics
        var window = metrics.heightPixels
        var bars = 0 to 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val now = context.getSystemService(WindowManager::class.java).currentWindowMetrics
            val insets = now.windowInsets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            window = now.bounds.height()
            bars = insets.top to insets.bottom
        }
        val dock = FolderGridRoom.lastDock?.takeIf { folder.overDock && folder.prefs.dock.dockEnabled }
        return FolderGridRoom.Screen(
            metrics.heightPixels, metrics.widthPixels <= metrics.heightPixels,
            window, bars.first, bars.second, dock?.let { window - it }
        )
    }
}
