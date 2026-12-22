package com.supernova.launcher.ui

import androidx.recyclerview.widget.DefaultItemAnimator
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.widget.SupernovaWidgetHostView

// Nebula: a Folder widget's icons moved about by hand, as on their folder's
// card: held and dragged over the others, which make room
// (FolderReorderDrag), or a place at a time by a screen reader. Dragged off
// the widget, an icon goes on to the home screen.
//
// keep: what saves a new order, null while it can't be changed. redraw: the
// widget's, which waits while an icon is in the hand.
internal class FolderWidgetArrange(
    private val host: SupernovaWidgetHostView,
    private val list: FolderWidgetTiles,
    private val keep: () -> ((List<String>) -> Unit)?,
    private val redraw: () -> Unit
) {
    // An icon is in the hand, or on its way to its place.
    var busy = false
        private set

    init {
        ListMoveActions.attach(
            list, { holder -> keep()?.let { list.tiles?.members?.getOrNull(holder.bindingAdapterPosition)?.id } }
        ) { id, delta -> step(id, delta) }
    }

    // The drag of the icon just held. layer: what its picture is drawn in,
    // over the whole home screen, as it may be on its way out of the widget.
    fun drag(layer: DragLayer, prefs: () -> LauncherPrefs): LiveDragController.WindowDrag? {
        val tiles = list.tiles
        val save = keep()
        if (tiles == null || save == null) return null
        val place = FolderReorderDrag.Place(host, list, layer) { held -> hold(held, Animations.enabled(prefs())) }
        return FolderReorderDrag(place, tiles, prefs, leavesWindow = true, onReordered = save)
    }

    private fun hold(held: Boolean, animated: Boolean) {
        busy = held
        // Only here do the others slide: a widget redrawn is just redrawn.
        list.itemAnimator = if (held && animated) DefaultItemAnimator() else null
        (host.parent as? WidgetStackView)?.still = held
        if (!held) redraw()
    }

    private fun step(id: String, delta: Int): Boolean {
        val tiles = list.tiles
        val save = keep()
        val order = tiles?.members?.map { it.id }?.let { ListMoveActions.moved(it, id, delta) }
        if (tiles == null || save == null || order == null) return false
        tiles.move(tiles.positionOf(id), order.indexOf(id))
        save(order)
        return true
    }
}
