package com.supernova.launcher.ui

import android.view.View
import androidx.core.view.children
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.PopupFolderBinding

// Nebula: how a folder's window opens, and which of its members the icon it
// opens from shows, in the icon's order: none where that icon is another
// folder's (one opened inside a folder) or shows no apps.
class FolderMotion(
    val animation: FolderAnimation = FolderAnimation.GROW,
    val inIcon: (List<LauncherItem>) -> List<LauncherItem> = { emptyList() }
) {
    companion object {
        // inside: opened from inside another folder, from that one's icon,
        // which shows other apps than this one's.
        fun of(
            prefs: LauncherPrefs,
            inside: Boolean,
            inIcon: (List<LauncherItem>) -> List<LauncherItem>
        ): FolderMotion {
            val animation = FolderAnimation.of(prefs)
            return if (inside) FolderMotion(animation) else FolderMotion(animation, inIcon)
        }
    }

    fun opening(
        binding: PopupFolderBinding,
        adapter: FolderMemberAdapter,
        anchor: View,
        cornerPx: Float
    ): FolderOpening {
        val card = binding.folderCard
        val apps = CardApps(binding, adapter, inIcon)
        return FolderOpening.of(animation, FolderScene(card, FolderIconPlace.of(anchor, card), cornerPx, apps))
    }
}

private class CardApps(
    private val binding: PopupFolderBinding,
    private val adapter: FolderMemberAdapter,
    private val shown: (List<LauncherItem>) -> List<LauncherItem>
) : FolderScene.Apps {

    private val grid = binding.folderGrid

    override val beside: List<View> get() = listOf(binding.folderPageDots, binding.folderTitleRow)
    override val frame: View get() = binding.folderGridFrame

    override fun tiles(): List<FolderScene.Tile> =
        grid.children.filter(::inView).sortedBy(grid::getChildAdapterPosition).mapNotNull(::tileOf).toList()

    override fun holds(tile: FolderScene.Tile): Boolean =
        tile.view.parent === grid && idOf(tile.view) == tile.id

    override fun inIcon(): List<String> = shown(adapter.members).map { it.id }

    // A page beside the one shown can be laid out too; one held by a drag is
    // under the finger, and clear here.
    private fun inView(tile: View) =
        tile.alpha > 0f && tile.right > 0 && tile.left < grid.width && tile.bottom > 0 && tile.top < grid.height

    private fun idOf(tile: View): String? = adapter.members.getOrNull(grid.getChildAdapterPosition(tile))?.id

    private fun tileOf(view: View): FolderScene.Tile? = idOf(view)?.let { id ->
        view.findViewById<View>(R.id.icon)?.let { FolderScene.Tile(id, view, it, view.findViewById(R.id.label)) }
    }
}
