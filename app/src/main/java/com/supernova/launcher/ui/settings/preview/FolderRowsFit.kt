package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.core.view.isVisible
import com.supernova.launcher.data.AppCatalog
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.PopupFolderBinding
import com.supernova.launcher.ui.FolderGridRoom
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.FolderMemberAdapter
import com.supernova.launcher.ui.FolderMode
import com.supernova.launcher.ui.FolderNamePlace
import com.supernova.launcher.ui.FolderPageDots
import com.supernova.launcher.ui.FolderPopup
import com.supernova.launcher.ui.FolderScroll
import com.supernova.launcher.ui.FolderSpacing
import com.supernova.launcher.ui.dp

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
            immersive = folder.opening.mode(prefs.folderMode) == FolderMode.IMMERSIVE,
            fill = folder.opening.fillsScreen, named = prefs.folderShowName, around = popup.aroundGrid(card)
        )
        val room = FolderGridRoom(screen, around) { context.dp(it) }
        val row = rowHeight(folder, columns, catalog)
        val dots = if (prefs.folderScroll == FolderScroll.HORIZONTAL) {
            FolderPageDots.heightOf(card.folderPageDots, FolderPageDots.Look.of(context, prefs))
        } else {
            0
        }
        return Rows(room.height() / row, room.height(dots) / row)
    }

    // The card's padding and its name row, as the window sets them.
    private fun dress(folder: Folder) {
        val prefs = folder.prefs
        val named = prefs.folderShowName
        popup.spacing = FolderSpacing.of(prefs)
        popup.padCard(card)
        card.folderTitle.visibility = if (named) View.VISIBLE else View.GONE
        card.folderCount.isVisible = named && prefs.folderShowCount
        card.folderEditButton.isVisible = named
        val largeTitle = DrawerExtras.of(prefs).folderLargeTitle
        popup.placeName(card, FolderNamePlace.of(folder.opening, largeTitle, named))
    }

    private fun rowHeight(folder: Folder, columns: Int, catalog: AppCatalog): Int {
        val prefs = folder.prefs
        val spacing = popup.spacing
        val tiles = FolderMemberAdapter(
            catalog, prefs.folderLabels, prefs, FolderLooks.iconScale(prefs), onClick = {}, onLongPress = null
        )
        val padH = FolderPopup.cellPadPx(context, spacing.paddingH)
        tiles.cellPaddingPx = padH to FolderPopup.cellPadPx(context, spacing.paddingV)
        val grid = FolderPopup.gridWidthPx(context, columns, tiles.iconScale, padH, context.dp(spacing.cardPadH))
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
        val dock = FolderGridRoom.lastDock?.takeIf { folder.overDock && folder.prefs.dockEnabled }
        return FolderGridRoom.Screen(
            metrics.heightPixels, metrics.widthPixels <= metrics.heightPixels,
            window, bars.first, bars.second, dock?.let { window - it }
        )
    }
}
