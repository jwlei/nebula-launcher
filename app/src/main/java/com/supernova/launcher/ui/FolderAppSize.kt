package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import kotlin.math.abs
import kotlin.math.roundToInt

// Nebula: how large a folder's icon draws its apps, in percent of the size
// each style gives them (#13). The arrangement grows about the icon's middle
// as a whole, so the apps cover no more of each other than at 100. Over 100
// they may reach past the plate's edge (FolderIconDrawable.appsScale).
object FolderAppSize {

    const val MIN = 70
    const val MAX = 150

    // own: a folder's own look; its size, else the Folders page's.
    fun of(prefs: LauncherPrefs, own: FolderLook? = null): Int =
        (own?.iconAppSize ?: DrawerExtras.of(prefs).folderAppSize).coerceIn(MIN, MAX)

    // The size the style in use draws them at: no more than it has room for.
    fun drawn(prefs: LauncherPrefs, own: FolderLook? = null): Int {
        val icon = FolderLooks.iconPrefs(prefs, own)
        return drawn(of(prefs, own), icon.folderPreviewStyle, icon.folderPrioritizeFirst)
    }

    // The size they are held at, set to more than there is room for; else null.
    fun heldAt(prefs: LauncherPrefs, own: FolderLook? = null): Int? =
        drawn(prefs, own).takeIf { it < of(prefs, own) }

    // room: how far past the icon's own edge they may go where it is shown, as
    // a share of its side (room, below).
    fun drawn(
        size: Int,
        style: FolderPreviewStyle,
        prioritizeFirst: Boolean,
        room: Float = ICON_PICTURE_ROOM_FRACTION
    ): Int =
        if (plateless(style, prioritizeFirst)) FULL else size.coerceAtMost(most(style, prioritizeFirst, room))

    // As large as keeps the arrangement within that room, and EDGE_REACH.
    private fun most(style: FolderPreviewStyle, prioritizeFirst: Boolean, room: Float): Int {
        val edge = (MIDDLE + room).coerceIn(MIDDLE, EDGE_REACH)
        return (edge / reach(style, prioritizeFirst) * FULL).roundToInt().coerceAtMost(MAX)
    }

    // An icon's place in its tile, or its label's.
    data class Place(val left: Int, val top: Int, val right: Int, val bottom: Int)

    // The room an icon has round it, as a share of its side: what is left to
    // the nearest edge of its tile and to the label shown in it (null: none).
    // The tile is the icon's own cell, dock slot or drawer column, so its apps
    // stay clear of its neighbours and the screen's edge too. A Large icon's
    // gaps are as wide as a small one's, so its share is less.
    fun room(icon: Place, tileWidth: Int, tileHeight: Int, label: Place?): Float {
        val side = icon.right - icon.left
        if (side <= 0) return ICON_PICTURE_ROOM_FRACTION
        val toEdge = minOf(icon.left, icon.top, tileWidth - icon.right, tileHeight - icon.bottom)
        // Below the icon, or beside it in a list.
        val toLabel = label?.let {
            maxOf(it.top - icon.bottom, icon.top - it.bottom, it.left - icon.right, icon.left - it.right)
        } ?: toEdge
        return minOf(toEdge, toLabel).coerceAtLeast(0).toFloat() / side
    }

    // First in front has no plate to size its apps against: they are the
    // icon, and larger ones would only make a folder larger than an app.
    fun plateless(style: FolderPreviewStyle, prioritizeFirst: Boolean): Boolean =
        style == FolderPreviewStyle.FIRST_IN_FRONT && !prioritizeFirst

    fun plateless(prefs: LauncherPrefs): Boolean = plateless(prefs.folderPreviewStyle, prefs.folderPrioritizeFirst)

    // How far from the icon's middle a full arrangement reaches at 100, to
    // either side, as a share of the icon's side: FolderIconDrawable's own
    // measures for the styles it lays out itself.
    internal fun reach(style: FolderPreviewStyle, prioritizeFirst: Boolean): Float = when {
        prioritizeFirst -> PRIORITIZED
        else -> when (style) {
            FolderPreviewStyle.GRID, FolderPreviewStyle.STACK -> GRID
            FolderPreviewStyle.LINE, FolderPreviewStyle.GRID_3X3, FolderPreviewStyle.GRID_AUTO -> GRID_3X3
            FolderPreviewStyle.FAN -> FAN
            FolderPreviewStyle.RADIAL -> RADIAL
            FolderPreviewStyle.RADIAL_DENSE -> RADIAL_DENSE
            FolderPreviewStyle.FIRST_IN_FRONT -> reach(FolderPreviewLayout.firstInFront(FULL_FOLDER))
            FolderPreviewStyle.FIRST_ABOVE -> reach(FolderPreviewLayout.firstAbove(FULL_FOLDER))
            FolderPreviewStyle.RING_FIVE -> reach(FolderPreviewLayout.ringOfFive(FULL_FOLDER))
        }
    }

    private fun reach(spots: List<FolderPreviewLayout.Spot>): Float =
        spots.flatMap { listOf(it.left, it.top, it.right, it.bottom) }.maxOf { abs(it - MIDDLE) }

    // A tenth of its side past the icon's own edge: the room a drag picture
    // leaves round an icon (ICON_PICTURE_ROOM_FRACTION), and the tiles for
    // its shadow.
    internal const val EDGE_REACH = 0.5f + ICON_PICTURE_ROOM_FRACTION

    private const val FULL = 100
    private const val FULL_FOLDER = 9
    private const val MIDDLE = 0.5f

    private const val PRIORITIZED = 0.42f
    private const val GRID = 0.38f
    private const val GRID_3X3 = 0.4f
    private const val FAN = 0.438f
    private const val RADIAL = 0.465f
    private const val RADIAL_DENSE = 0.445f
}
