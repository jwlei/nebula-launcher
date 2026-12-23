package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckedTextView
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.R
import com.supernova.launcher.databinding.SheetAppTrayBinding
import com.supernova.launcher.search.AppMatcher

// Every app checklist (Select apps for home, dock and drawer folders, a
// drawer group's apps and folders, Hidden apps, Badged apps). Nebula: a
// full page in the settings pages' colours, with a tray of what is picked over
// the search field and the rows, so a pick is in sight wherever the list is
// and whatever it is cut down to. checked is indexed as apps is.
class AppChecklist<T>(
    private val look: PickerLook,
    private val apps: List<T>,
    private val checked: BooleanArray,
    private val iconFor: (T) -> Drawable?,
    private val labelOf: (T) -> String,
    // The choice of a shorter list than all the apps; null for none.
    private val filter: ChecklistFilter<T>? = null
) {
    private val context = look.context
    private val out: Set<Int> =
        filter?.let { by -> apps.indices.filter { !checked[it] && by.hides(apps[it]) }.toSet() }.orEmpty()
    private var short = out.isNotEmpty() && (filter?.remembered != true || ChecklistFilter.readShort(context))
    private var query: String? = null

    // Indices into apps: the rows listed, and the picks in the order made.
    private var rows: List<Int> = arrange()
    private val picked = apps.indices.filter { checked[it] }.toMutableList()
    private val adapter = RowAdapter()
    private val views = SheetAppTrayBinding.inflate(LayoutInflater.from(context))

    // Nebula: set by showLive, for ticks that apply as they are made.
    private var live: Live<T>? = null

    // Nebula: a tick applied at once (`apply`, with the app and its new
    // tick), said in a bar (`said`) whose Undo ticks it back.
    class Live<T>(val apply: (T, Boolean) -> Unit, val said: (T, Boolean) -> CharSequence)

    // With Save and Cancel. Ticks are kept until Save, which hands them
    // over; Cancel or Back drops them. Nothing else closes it: not a tap
    // outside, nor a drag, as a long list is scrolled with one.
    fun show(title: CharSequence, onSave: (BooleanArray) -> Unit) {
        views.appTrayTitle.text = title
        open { onSave(checked) }
    }

    // The same, with the title a field: a drawer group's name, typed over
    // in place and handed to Save with the ticks (trimmed, maybe empty).
    // The keyboard waits for a tap: the search field is what most opens are for.
    fun showRenamable(title: String, onSave: (BooleanArray, String) -> Unit) {
        views.appTrayTitle.isVisible = false
        views.appTrayPencil.isVisible = true
        views.appTrayName.isVisible = true
        views.appTrayName.setText(title)
        LabelLimit.apply(views.appTrayName)
        open { onSave(checked, views.appTrayName.text.toString().trim()) }
    }

    // Nebula: the private and hidden apps' lists. Each tick applies at once
    // and says so in a bar with Undo; no Save, as there is nothing to keep
    // back, and Back or Done only closes the list. Returns the list's
    // dialog, for one that must also close by itself; null with no apps.
    fun showLive(title: CharSequence, live: Live<T>): BottomSheetDialog? {
        this.live = live
        views.appTrayTitle.text = title
        views.appTraySave.isVisible = false
        views.appTrayCancel.setText(R.string.picker_done)
        return open {}
    }

    private fun open(onSave: () -> Unit): BottomSheetDialog? {
        if (apps.isEmpty()) return null
        val dialog = Sheets.open(context)
        fill()
        views.appTrayCancel.setOnClickListener { dialog.dismiss() }
        views.appTraySave.setOnClickListener {
            dialog.dismiss()
            onSave()
        }
        AppTraySheet.show(dialog, views, look)
        return dialog
    }

    private fun fill() {
        views.appTrayList.layoutManager = LinearLayoutManager(context)
        views.appTrayList.adapter = adapter
        views.appTrayList.itemAnimator = null
        views.appTray.onTap = { index -> picked.getOrNull(index)?.let { toggle(it) } }
        views.appTraySearch.doAfterTextChanged { text ->
            query = text?.toString()?.takeIf { it.isNotBlank() }
            relist()
        }
        views.appTrayChoice.isVisible = out.isNotEmpty()
        views.appTrayFew.text = filter?.label
        views.appTrayFew.setOnClickListener { choose(few = true) }
        views.appTrayAll.setOnClickListener { choose(few = false) }
        AppTraySheet.mark(views, look, short)
        showPicked()
    }

    private fun choose(few: Boolean) {
        short = few
        if (filter?.remembered == true) ChecklistFilter.writeShort(context, few)
        AppTraySheet.mark(views, look, short)
        relist()
    }

    // The rows stay where they are: an app taken out in the shorter list
    // goes from it only once the list is made anew.
    // Nebula: in a live list (showLive) the tick applies at once, and
    // unless it is an Undo, a bar says so with Undo, the last for the last.
    private fun toggle(index: Int, undoing: Boolean = false) {
        checked[index] = !checked[index]
        if (checked[index]) picked.add(index) else picked.remove(index)
        val row = rows.indexOf(index)
        if (row >= 0) adapter.notifyItemChanged(row)
        showPicked()
        val now = live ?: return
        now.apply(apps[index], checked[index])
        if (undoing) return
        UndoBar.make(views.root, now.said(apps[index], checked[index]), anchor = views.appTrayCancel) {
            toggle(index, undoing = true)
        }.show()
    }

    private fun showPicked() {
        views.appTrayEmpty.isVisible = picked.isEmpty()
        views.appTray.show(
            picked.map { index ->
                val label = labelOf(apps[index])
                val takeOut = context.getString(R.string.tray_take_out, label)
                IconTray.Item(label, { iconFor(apps[index]) }, takeOut = takeOut)
            }
        )
        views.appTraySave.text = context.getString(R.string.tray_save, context.getString(R.string.save), picked.size)
    }

    @SuppressLint("NotifyDataSetChanged") // A search can change every row.
    private fun relist() {
        rows = arrange()
        adapter.notifyDataSetChanged()
        views.appTrayList.scrollToPosition(0)
        // A search that found nothing says so, as the widget sheet's does.
        val asked = query
        views.appTrayNoMatches.isVisible = asked != null && rows.isEmpty()
        if (asked != null) views.appTrayNoMatches.text = context.getString(R.string.widget_search_no_matches, asked)
    }

    private fun arrange(): List<Int> {
        val all = apps.indices.toList()
        val shown = if (short) ChecklistFilter.kept(all, out) { checked[it] } else all
        val asked = query ?: return shown
        return AppMatcher.filter(shown, asked) { labelOf(apps[it]) }
    }

    private class Holder(row: View) : RecyclerView.ViewHolder(row) {
        val icon: ImageView = row.findViewById(R.id.folderCheckIcon)
        val label: CheckedTextView = row.findViewById(R.id.folderCheckLabel)
    }

    private inner class RowAdapter : RecyclerView.Adapter<Holder>() {
        override fun getItemCount() = rows.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val row = LayoutInflater.from(context).inflate(R.layout.row_folder_check, parent, false)
            val holder = Holder(row)
            holder.label.setTextColor(look.ink)
            holder.label.checkMarkTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(look.accent, look.muted)
            )
            row.setOnClickListener { rows.getOrNull(holder.bindingAdapterPosition)?.let { toggle(it) } }
            return holder
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val index = rows[position]
            holder.icon.setImageDrawable(iconFor(apps[index]))
            holder.label.text = labelOf(apps[index])
            holder.label.isChecked = checked[index]
            // A row reused for another app shows its tick at once: the
            // box's own animation would play the old app's untick.
            if (holder.label.tag != index) holder.label.jumpDrawablesToCurrentState()
            holder.label.tag = index
            holder.itemView.background =
                look.row(position == 0, position == rows.lastIndex, look.card, lined = position > 0)
        }
    }
}
