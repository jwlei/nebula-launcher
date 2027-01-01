package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ShortcutInfo
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import com.google.android.material.snackbar.Snackbar
import com.jwlei.nebula.R
import com.jwlei.nebula.data.readsShortcuts
import com.jwlei.nebula.data.HiddenShortcut
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.ShortcutMenu
import com.jwlei.nebula.data.ShortcutMenus
import com.jwlei.nebula.databinding.ItemShortcutAddBinding
import com.jwlei.nebula.databinding.ItemShortcutBinding
import com.jwlei.nebula.databinding.ItemShortcutDynamicBinding
import com.jwlei.nebula.databinding.ItemShortcutLabelBinding
import com.jwlei.nebula.databinding.PageShortcutsBinding

// Nebula (#69): Manage shortcuts, a page over an app's Edit: its shortcuts as
// its menu lists them, the first few apart from those folded under More
// shortcuts, and the hidden ones. Dragged into order, hidden and shown with the
// eye; each change is stored as it is made. Add shortcut puts one of the user's
// own among them, which is removed in place of hidden (#74).
internal class ShortcutsPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val app: LaunchableApp,
    private val onChange: (ShortcutRows) -> Unit
) {
    private val look = PickerLook.of(context, viewModel.state.value.prefs)
    private val catalog = viewModel.appCatalog()
    private val published = PopupShortcuts.sorted(catalog.appShortcuts(app.packageName, app.userSerial))
    private val byId = published.associateBy { it.id }

    // Held here: a write reaches the stored settings a moment later.
    private var menu: ShortcutMenu = ShortcutMenus.of(viewModel.state.value.prefs).of(app.userSerial, app.packageName)
    private var rows = entries()
    private val adapter = Rows()
    private val reorder = ItemTouchHelper(Reorder())
    private lateinit var binding: PageShortcutsBinding

    // The bar whose Undo takes back the last change, gone with the next: it
    // puts back all as it was before.
    private var bar: Snackbar? = null

    fun show() {
        val colors = SettingsContext.of(context, viewModel.state.value.prefs)
        binding = PageShortcutsBinding.inflate(LayoutInflater.from(colors))
        binding.shortcutList.layoutManager = LinearLayoutManager(colors)
        binding.shortcutList.adapter = adapter
        reorder.attachToRecyclerView(binding.shortcutList)
        binding.shortcutsReset.setOnClickListener { change(menu.asPublished(), R.string.edit_reset_done) }
        showReset()
        val page = Sheets.open(colors)
        page.setContentView(binding.root)
        Sheets.settingsPage(page, look, binding.shortcutsTitle)
        page.show()
    }

    private fun addOne() {
        val picker = OpenDialogs.ownerOf(context) as? TargetPicker ?: return
        picker.pickShortcutTarget { label, target -> change(menu.adding(target, label)) }
    }

    private fun showReset() {
        binding.shortcutsReset.isInvisible = menu == menu.asPublished()
    }

    private fun entries(): List<Entry> = buildList {
        val prefs = viewModel.state.value.prefs
        val listed = menu.withAdded { AddedShortcuts.listed(context, prefs, it, app.userSerial) }
        val now = ShortcutRows.of(listed, published.map { it.id to labelOf(it) })
        add(Entry.Note)
        // What is published now counts as known, so it has to be readable.
        if (context.readsShortcuts(catalog.userForSerial(app.userSerial))) add(Entry.Dynamic(!menu.hideNew))
        add(Entry.Add)
        if (now.shown.isNotEmpty()) add(Entry.Label(R.string.shortcuts_in_menu))
        now.shown.forEachIndexed { at, row ->
            if (at == PopupShortcuts.MAX_SHORTCUTS) add(Entry.Label(R.string.shortcuts_under_more))
            add(Entry.One(row))
        }
        if (now.hidden.isNotEmpty()) add(Entry.Label(R.string.shortcuts_hidden))
        now.hidden.forEach { add(Entry.One(it)) }
    }

    // said: the bar that says so, whose Undo takes it back; 0 for none.
    private fun change(next: ShortcutMenu, @StringRes said: Int = 0, name: String = "") {
        val before = menu
        bar?.dismiss()
        redraw(next)
        store()
        if (said == 0) return
        bar = UndoBar.make(binding.root, context.getString(said, name)) {
            redraw(before)
            store()
        }.apply { show() }
    }

    private fun redraw(next: ShortcutMenu) {
        menu = next
        val was = rows
        rows = entries()
        DiffUtil.calculateDiff(Changes(was, rows)).dispatchUpdatesTo(adapter)
        // A row's corners and hairline come from the rows beside it.
        binding.shortcutList.post(::paint)
        showReset()
    }

    private fun store() {
        val stored = menu
        viewModel.editShortcutMenu(app.userSerial, app.packageName) { stored }
        onChange(ShortcutRows.of(menu, published.map { it.id to labelOf(it) }))
    }

    private fun paint() {
        for (i in 0 until binding.shortcutList.childCount) {
            val child = binding.shortcutList.getChildAt(i)
            paint(child, binding.shortcutList.getChildAdapterPosition(child))
        }
    }

    private fun paint(row: View, at: Int) {
        val entry = rows.getOrNull(at)
        // Dynamic shortcuts and Add shortcut are each a card of its own.
        val alone = entry is Entry.Dynamic || entry == Entry.Add
        if (entry !is Entry.One && !alone) return
        val first = alone || rows.getOrNull(at - 1) !is Entry.One
        val last = alone || rows.getOrNull(at + 1) !is Entry.One
        row.background = look.row(first, last, look.card, lined = !first)
    }

    // Among the shown ones alone, across the fold's label as if it weren't there.
    private fun move(id: String, delta: Int): Boolean {
        val shown = rows.mapNotNull { (it as? Entry.One)?.row }.filter { it.shown }.map { it.id }
        val moved = ListMoveActions.moved(shown, id, delta) ?: return false
        bar?.dismiss()
        redraw(menu.reordered(moved))
        return true
    }

    private sealed interface Entry {
        data object Note : Entry
        data class Label(@StringRes val text: Int) : Entry
        data class One(val row: ShortcutRows.Row) : Entry
        data class Dynamic(val on: Boolean) : Entry
        data object Add : Entry
    }

    private class Changes(private val was: List<Entry>, private val now: List<Entry>) : DiffUtil.Callback() {
        override fun getOldListSize() = was.size
        override fun getNewListSize() = now.size
        override fun areContentsTheSame(old: Int, new: Int) = was[old] == now[new]
        override fun areItemsTheSame(old: Int, new: Int): Boolean {
            val (from, to) = was[old] to now[new]
            return when {
                from is Entry.One && to is Entry.One -> from.row.id == to.row.id
                else -> from == to || (from is Entry.Dynamic && to is Entry.Dynamic)
            }
        }
    }

    private class Holder(val views: ViewBinding) : RecyclerView.ViewHolder(views.root)

    private inner class Rows : RecyclerView.Adapter<Holder>() {
        override fun getItemCount(): Int = rows.size

        override fun getItemViewType(position: Int): Int = when (rows[position]) {
            is Entry.One -> ONE
            is Entry.Dynamic -> DYNAMIC
            Entry.Add -> ADD
            else -> LABEL
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val inflater = LayoutInflater.from(parent.context)
            return Holder(
                when (viewType) {
                    ONE -> ItemShortcutBinding.inflate(inflater, parent, false)
                    DYNAMIC -> ItemShortcutDynamicBinding.inflate(inflater, parent, false)
                    ADD -> ItemShortcutAddBinding.inflate(inflater, parent, false)
                    else -> ItemShortcutLabelBinding.inflate(inflater, parent, false)
                }
            )
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val views = holder.views
            when (val entry = rows[position]) {
                is Entry.One -> bindOne(holder, views as ItemShortcutBinding, entry.row)
                is Entry.Dynamic -> bindDynamic(views as ItemShortcutDynamicBinding, entry.on)
                Entry.Add -> views.root.setOnClickListener { addOne() }
                Entry.Note -> (views as ItemShortcutLabelBinding).label(
                    context.getString(R.string.shortcuts_scope, app.label), heading = false
                )
                is Entry.Label -> (views as ItemShortcutLabelBinding).label(
                    context.getString(entry.text, context.getString(R.string.popup_more_shortcuts)), heading = true
                )
            }
            paint(views.root, position)
        }

        private fun ItemShortcutLabelBinding.label(text: String, heading: Boolean) {
            shortcutNote.isVisible = !heading
            shortcutHeading.isVisible = heading
            (if (heading) shortcutHeading else shortcutNote).text = text
        }

        @SuppressLint("ClickableViewAccessibility") // The handle only starts the drag.
        private fun bindOne(holder: Holder, views: ItemShortcutBinding, row: ShortcutRows.Row) {
            val own = byId[row.id]
            views.shortcutIcon.setImageDrawable(
                row.target?.ifEmpty { null }?.let { AddedShortcuts.icon(context, viewModel, it)?.ownCopy() }
                    ?: own?.let { catalog.shortcutIcon(it, standIn = { catalog.iconFor(app) }) }
                    ?: catalog.iconFor(app)
            )
            views.shortcutName.text = row.label
            views.shortcutGone.isVisible = own == null && row.target == null
            val alpha = if (row.shown) 1f else HIDDEN_ALPHA
            views.shortcutIcon.alpha = alpha
            views.shortcutName.alpha = alpha
            if (row.target == null) bindEye(views, row) else bindRemove(views, row)
            // Its room stays, so the eyes stand in one line.
            views.shortcutHandle.isInvisible = !row.shown
            views.shortcutHandle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) reorder.startDrag(holder)
                false
            }
            // The same moves for a screen reader, which cannot drag.
            MoveActions.set(views.shortcutHandle) { delta -> move(row.id, delta).also { if (it) store() } }
        }

        private fun bindEye(views: ItemShortcutBinding, row: ShortcutRows.Row) {
            views.shortcutEye.setImageResource(if (row.shown) R.drawable.ic_menu_show else R.drawable.ic_menu_hide)
            views.shortcutEye.contentDescription =
                context.getString(if (row.shown) R.string.shortcut_hide else R.string.shortcut_show, row.label)
            views.shortcutEye.setOnClickListener {
                if (row.shown) {
                    change(menu.hiding(HiddenShortcut(row.id, row.label)), R.string.shortcut_hidden_done, row.label)
                } else {
                    change(menu.showing(row.id))
                }
            }
        }

        private fun bindRemove(views: ItemShortcutBinding, row: ShortcutRows.Row) {
            views.shortcutEye.setImageResource(R.drawable.ic_menu_remove_item)
            views.shortcutEye.contentDescription = context.getString(R.string.list_favorite_remove, row.label)
            views.shortcutEye.setOnClickListener { change(menu.dropping(row.id), R.string.item_removed) }
        }

        private fun bindDynamic(views: ItemShortcutDynamicBinding, shown: Boolean) {
            views.shortcutDynamicSwitch.setOnCheckedChangeListener(null)
            // On to begin with; what is stored is that it was turned off.
            views.shortcutDynamicSwitch.isChecked = shown
            views.shortcutDynamicSwitch.setOnCheckedChangeListener { _, on ->
                change(menu.hidingNew(!on, published.map { it.id }))
            }
            views.root.setOnClickListener { views.shortcutDynamicSwitch.toggle() }
        }
    }

    private inner class Reorder : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
        private fun shownAt(at: Int) = (rows.getOrNull(at) as? Entry.One)?.row?.takeIf { it.shown }

        override fun isLongPressDragEnabled() = false

        override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int =
            if (shownAt(viewHolder.bindingAdapterPosition) == null) 0
            else super.getMovementFlags(recyclerView, viewHolder)

        override fun canDropOver(
            recyclerView: RecyclerView,
            current: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ): Boolean {
            val at = target.bindingAdapterPosition
            return shownAt(at) != null || rows.getOrNull(at) == Entry.Label(R.string.shortcuts_under_more)
        }

        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ): Boolean {
            val from = viewHolder.bindingAdapterPosition
            val to = target.bindingAdapterPosition
            val id = shownAt(from)?.id ?: return false
            // How many shown ones it passes; the fold's label stands for the one past it.
            val passed = (minOf(from, to)..maxOf(from, to)).count { it != from && shownAt(it) != null }.coerceAtLeast(1)
            return move(id, if (to > from) passed else -passed)
        }

        // Stored once, as the row is let go.
        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)
            paint()
            store()
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit
    }

    companion object {
        private const val LABEL = 0
        private const val ONE = 1
        private const val DYNAMIC = 2
        private const val ADD = 3
        private const val HIDDEN_ALPHA = 0.5f

        fun labelOf(shortcut: ShortcutInfo): String =
            (shortcut.shortLabel ?: shortcut.longLabel ?: shortcut.id).toString()
    }
}
