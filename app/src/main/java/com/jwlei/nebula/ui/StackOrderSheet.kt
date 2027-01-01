package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.StackedWidget
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.databinding.ItemFavoriteBinding
import com.jwlei.nebula.databinding.SheetStackOrderBinding
import com.jwlei.nebula.widget.FolderWidgetProvider

// Nebula (#75): the widgets of one stack, dragged into the order they turn in.
// Each is its app's icon and its name, a Folder widget by its folder's. Kept
// as each row is let go.
internal class StackOrderSheet(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val stack: LauncherItem
) {
    private var widgets: List<StackedWidget> = WidgetStacks.of(stack)
    private val folders = FolderWidgetContents(context, viewModel)
    private val adapter = Rows()
    private val reorder = ItemTouchHelper(Reorder())

    fun show() {
        val colors = SettingsContext.of(context, viewModel.state.value.prefs)
        val binding = SheetStackOrderBinding.inflate(LayoutInflater.from(colors))
        binding.stackOrderList.layoutManager = LinearLayoutManager(colors)
        binding.stackOrderList.adapter = adapter
        reorder.attachToRecyclerView(binding.stackOrderList)
        val sheet = Sheets.open(colors)
        sheet.setContentView(binding.root)
        sheet.show()
    }

    private fun move(from: Int, to: Int): Boolean {
        if (from !in widgets.indices || to !in widgets.indices) return false
        widgets = widgets.toMutableList().apply { add(to, removeAt(from)) }
        adapter.notifyItemMoved(from, to)
        return true
    }

    private fun store() {
        val order = widgets
        viewModel.editStack(stack.id) { WidgetStacks.ordered(it, order) }
    }

    // Two Folder widgets are told apart by their folders' names alone.
    private fun nameOf(widget: StackedWidget): String =
        widget.appWidgetId?.takeIf { FolderWidgetProvider.isFolder(widget.provider) }
            ?.let { folders.of(it).title }?.ifBlank { null } ?: widget.label

    private class Holder(val row: ItemFavoriteBinding) : RecyclerView.ViewHolder(row.root)

    private inner class Rows : RecyclerView.Adapter<Holder>() {
        override fun getItemCount(): Int = widgets.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemFavoriteBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        @SuppressLint("ClickableViewAccessibility") // The handle only starts the drag.
        override fun onBindViewHolder(holder: Holder, position: Int) {
            val row = holder.row
            val widget = widgets[position]
            row.favoriteName.text = nameOf(widget)
            row.favoriteIcon.setImageDrawable(
                widget.provider?.let {
                    viewModel.appCatalog().appIconFor(it.substringBefore('/'), widget.userSerial)?.ownCopy()
                }
            )
            row.favoriteRemove.isVisible = false
            row.favoriteHandle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) reorder.startDrag(holder)
                false
            }
            // The same moves for a screen reader, which cannot drag.
            MoveActions.set(row.favoriteHandle) { delta ->
                val at = holder.bindingAdapterPosition
                move(at, at + delta).also { if (it) store() }
            }
        }
    }

    private inner class Reorder : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ): Boolean = move(viewHolder.bindingAdapterPosition, target.bindingAdapterPosition)

        // Stored once, as the row is let go.
        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)
            store()
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit
    }
}
