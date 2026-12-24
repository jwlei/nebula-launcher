package com.supernova.launcher.ui.settings.groups

import android.graphics.Canvas
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp

// Dragging a group to a new place, by its handle or by a hold on its row:
// among its own kind, or onto the other card to become a tab or a folder
// (#267). All moves among the tabs as they do (GroupCards.canDrop). The row
// lifts off its card while it is held. onDragging brackets
// the drag; onDropped says whether any row moved.
class GroupReorder(
    private val adapter: GroupListAdapter,
    private val onDragging: (Boolean) -> Unit,
    private val onDropped: (Boolean) -> Unit
) : ItemTouchHelper.Callback() {

    private var moved = false

    private fun moves(holder: RecyclerView.ViewHolder) =
        adapter.row(holder.bindingAdapterPosition) is GroupListRow.Movable

    override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int =
        if (moves(viewHolder)) makeMovementFlags(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) else 0

    override fun canDropOver(
        recyclerView: RecyclerView,
        current: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ): Boolean = GroupCards.canDrop(adapter.rows, current.bindingAdapterPosition, target.bindingAdapterPosition)

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ): Boolean {
        val from = viewHolder.bindingAdapterPosition
        val to = target.bindingAdapterPosition
        if (!moves(viewHolder) || from < 0 || to < 0) return false
        val crossing = GroupCards.typeAt(adapter.rows, from) != GroupCards.typeAt(adapter.rows, to)
        adapter.move(from, to)
        // The cards' ends moved: their insets follow.
        if (crossing) recyclerView.invalidateItemDecorations()
        moved = true
        return true
    }

    override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
        super.onSelectedChanged(viewHolder, actionState)
        if (actionState != ItemTouchHelper.ACTION_STATE_DRAG || viewHolder == null) return
        viewHolder.itemView.setBackgroundResource(R.drawable.bg_group_lifted)
        // The card's decoration draws the band it left.
        viewHolder.itemView.isActivated = true
        onDragging(true)
    }

    // The helper raises a dragged row just over its neighbours; this one
    // stands well clear, with a shadow.
    override fun onChildDraw(
        c: Canvas,
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        dX: Float,
        dY: Float,
        actionState: Int,
        isCurrentlyActive: Boolean
    ) {
        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
        if (isCurrentlyActive) viewHolder.itemView.elevation = recyclerView.dp(LIFT_DP).toFloat()
    }

    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        viewHolder.itemView.background = null
        viewHolder.itemView.elevation = 0f
        viewHolder.itemView.isActivated = false
        recyclerView.invalidateItemDecorations()
        onDragging(false)
        onDropped(moved)
        moved = false
    }

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

    private companion object {
        const val LIFT_DP = 8
    }
}
