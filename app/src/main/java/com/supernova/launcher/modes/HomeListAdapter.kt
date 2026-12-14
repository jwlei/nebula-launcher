package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.data.LaunchableApp

// The A-Z list's rows (ListRow) as views.
class HomeListAdapter(private val host: Host) : RecyclerView.Adapter<HomeListAdapter.Holder>() {

    interface Host {
        // The icon, or null while it renders: onLate is called once it is in.
        fun icon(app: LaunchableApp, onLate: () -> Unit): Drawable?
        fun folderIcon(folder: ListRow.Folder, onLate: () -> Unit): Drawable?
        fun onTap(view: View, row: ListRow)
        fun onHold(view: View, row: ListRow)
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view)

    var rows: List<ListRow> = emptyList()
        private set
    private lateinit var look: ListLook

    // restyled: every row is drawn again; otherwise only those that changed.
    @SuppressLint("NotifyDataSetChanged")
    fun show(rows: List<ListRow>, look: ListLook, restyled: Boolean) {
        val before = this.rows
        this.rows = rows
        this.look = look
        if (restyled) notifyDataSetChanged() else DiffUtil.calculateDiff(Changes(before, rows)).dispatchUpdatesTo(this)
    }

    override fun getItemCount(): Int = rows.size

    // The room a Gap fills under that many favorites (ListPiece).
    var gapUnder: (Int) -> Int = { 0 }

    // The list has another size.
    fun resizeGap() = rows.indexOfFirst { it is ListRow.Gap }.let { if (it >= 0) notifyItemChanged(it) }

    // Whether the row is one of a letter's apps, which can share a line.
    fun isApp(position: Int): Boolean = rows.getOrNull(position) is ListRow.App

    override fun getItemViewType(position: Int): Int = when (rows[position]) {
        is ListRow.Letter -> TYPE_LETTER
        is ListRow.Gap -> TYPE_GAP
        else -> TYPE_APP
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = when (viewType) {
            TYPE_LETTER -> LetterRow(parent.context)
            TYPE_GAP -> View(parent.context)
            else -> AppRow(parent.context)
        }
        view.layoutParams = RecyclerView.LayoutParams(rowParams())
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.itemView.translationX = 0f
        when (val row = rows[position]) {
            is ListRow.Letter -> (holder.itemView as LetterRow).wear(look, row.label)
            is ListRow.Gap -> holder.itemView.updateLayoutParams { height = gapUnder(row.above) }
            is ListRow.Fav -> bindApp(holder, row, row.app, look.list.favoriteRows)
            is ListRow.Member -> bindApp(holder, row, row.app, look.list.favoriteRows, indent = true)
            is ListRow.App -> if (look.list.grid) {
                (holder.itemView as AppRow).wearTile(look, row.app.label)
                bindRow(holder, row) { host.icon(row.app, it) }
            } else {
                bindApp(holder, row, row.app, look.list.appRows)
            }
            is ListRow.Folder -> {
                (holder.itemView as AppRow).wear(look, look.list.favoriteRows, row.name)
                bindRow(holder, row) { host.folderIcon(row, it) }
            }
        }
    }

    private fun bindApp(holder: Holder, row: ListRow, app: LaunchableApp, rows: AppRowLook, indent: Boolean = false) {
        (holder.itemView as AppRow).wear(look, rows, app.label, indent)
        bindRow(holder, row) { host.icon(app, it) }
    }

    private fun bindRow(holder: Holder, row: ListRow, icon: (onLate: () -> Unit) -> Drawable?) {
        val view = holder.itemView as AppRow
        if (view.icon.isVisible) {
            // Late, the row draws it only if it still shows the same thing.
            view.icon.setImageDrawable(icon { redraw(holder, row, icon) })
        }
        view.setOnClickListener { host.onTap(it, row) }
        view.setOnLongClickListener {
            host.onHold(it, row)
            true
        }
    }

    private fun redraw(holder: Holder, row: ListRow, icon: (onLate: () -> Unit) -> Drawable?) {
        if (rows.getOrNull(holder.bindingAdapterPosition) != row) return
        (holder.itemView as AppRow).icon.setImageDrawable(icon {})
    }

    private class Changes(private val old: List<ListRow>, private val new: List<ListRow>) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = old.size
        override fun getNewListSize(): Int = new.size
        override fun areItemsTheSame(a: Int, b: Int): Boolean {
            val (from, to) = old[a] to new[b]
            return from == to || (from is ListRow.Folder && to is ListRow.Folder && from.index == to.index)
        }
        override fun areContentsTheSame(a: Int, b: Int): Boolean = old[a] == new[b]
    }

    private companion object {
        const val TYPE_LETTER = 1
        const val TYPE_APP = 2
        const val TYPE_GAP = 3
    }
}
