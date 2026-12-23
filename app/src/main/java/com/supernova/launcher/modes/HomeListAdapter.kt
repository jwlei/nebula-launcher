package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.SpokenRole
import com.supernova.launcher.ui.folderDescription

// The A-Z list's rows (ListRow) as views.
class HomeListAdapter(private val host: Host) : RecyclerView.Adapter<HomeListAdapter.Holder>() {

    interface Host {
        // The icon, or null while it renders: onLate is called once it is in.
        fun icon(app: LaunchableApp, onLate: () -> Unit): Drawable?
        fun folderIcon(folder: ListRow.Folder, onLate: () -> Unit): Drawable?
        fun onTap(view: View, row: ListRow)
        fun onHold(view: View, row: ListRow)
        // A favorite widget, or null while it can't be shown.
        fun widget(widget: FavoriteWidget): View?
        fun onMissing(widget: FavoriteWidget)
        // Nebula: what a screen reader says for an app's row, and its swipes
        // as actions.
        fun spokenName(app: LaunchableApp): String = app.label
        fun bound(view: AppRow, row: ListRow) = Unit
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view)

    var rows: List<ListRow> = emptyList()
        private set
    private lateinit var look: ListLook

    // restyled: every row is drawn again; otherwise only those that changed.
    @SuppressLint("NotifyDataSetChanged")
    fun show(rows: List<ListRow>, look: ListLook, restyled: Boolean) {
        // The same rows, scrolled to another letter.
        if (!restyled && rows === this.rows) return
        val before = this.rows
        this.rows = rows
        this.look = look
        if (restyled) notifyDataSetChanged() else DiffUtil.calculateDiff(Changes(before, rows)).dispatchUpdatesTo(this)
    }

    override fun getItemCount(): Int = rows.size

    // The height the favorites fill (ListPiece).
    var room: () -> Int = { 0 }

    // The list has another size.
    fun resized() = rows.indexOfFirst { it is ListRow.Favorites }.let { if (it >= 0) notifyItemChanged(it) }

    private val favorites = object : FavoritesSection.Host {
        override fun wear(view: AppRow, item: ListRow) = bindItem(view, item)
        override fun widget(widget: FavoriteWidget): View? = host.widget(widget)
        override fun onMissing(widget: FavoriteWidget) = host.onMissing(widget)
    }

    // Whether the row is one of a letter's apps, which can share a line.
    fun isApp(position: Int): Boolean = rows.getOrNull(position) is ListRow.App

    // Whether the line between a letter's first apps and the rest is over it.
    fun isLined(position: Int): Boolean =
        (rows.getOrNull(position) as? ListRow.App)?.startsRest == true && look.list.letterLine

    override fun getItemViewType(position: Int): Int = when (rows[position]) {
        is ListRow.Letter -> TYPE_LETTER
        is ListRow.Favorites -> TYPE_FAVORITES
        else -> TYPE_APP
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = when (viewType) {
            TYPE_LETTER -> LetterRow(parent.context)
            TYPE_FAVORITES -> FavoritesSection(parent.context).also { it.room = { room() } }
            else -> AppRow(parent.context)
        }
        view.layoutParams = RecyclerView.LayoutParams(rowParams())
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.itemView.translationX = 0f
        when (val row = rows[position]) {
            is ListRow.Letter -> (holder.itemView as LetterRow).wear(look, row.label)
            is ListRow.Favorites -> (holder.itemView as FavoritesSection).show(row.items, look, favorites)
            else -> bindItem(holder.itemView as AppRow, row)
        }
    }

    // An app's or a folder's row or tile.
    private fun bindItem(view: AppRow, row: ListRow) {
        val list = look.list
        val favorite = row !is ListRow.App
        val label = if (row is ListRow.Folder) row.name else row.app?.label.orEmpty()
        val rows = if (favorite) list.favoritesLook else list.appsLook
        if (if (favorite) list.favoriteGrid else list.grid) {
            view.wearTile(look, rows, label)
        } else {
            view.wear(look, rows, label, indent = row is ListRow.Member)
        }
        view.shown = row
        // A folder's row opens and closes its apps under it: said, as well as seen.
        if (row is ListRow.Folder) SpokenRole.folds(view, row.open) else SpokenRole.plain(view)
        // Named as a folder is on the grid; its icon here carries no badge to count.
        if (row is ListRow.Folder) view.contentDescription = view.context.folderDescription(label)
        row.app?.let { view.contentDescription = host.spokenName(it) }
        host.bound(view, row)
        if (view.icon.isVisible) {
            // Late, the row draws it only if it still shows the same thing.
            val redraw = { if (view.shown == row) view.icon.setImageDrawable(iconOf(row) {}) }
            view.icon.setImageDrawable(iconOf(row, redraw))
        }
        view.setOnClickListener { host.onTap(it, row) }
        view.setOnLongClickListener {
            host.onHold(it, row)
            true
        }
    }

    private fun iconOf(row: ListRow, onLate: () -> Unit): Drawable? =
        if (row is ListRow.Folder) host.folderIcon(row, onLate) else row.app?.let { host.icon(it, onLate) }

    private class Changes(private val old: List<ListRow>, private val new: List<ListRow>) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = old.size
        override fun getNewListSize(): Int = new.size
        override fun areItemsTheSame(a: Int, b: Int): Boolean {
            val (from, to) = old[a] to new[b]
            return from == to || (from is ListRow.Favorites && to is ListRow.Favorites)
        }
        override fun areContentsTheSame(a: Int, b: Int): Boolean = old[a] == new[b]
    }

    private companion object {
        const val TYPE_LETTER = 1
        const val TYPE_APP = 2
        const val TYPE_FAVORITES = 3
    }
}
