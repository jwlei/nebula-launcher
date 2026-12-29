package com.supernova.launcher.ui.settings

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.NestedScrollView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PartWrite
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.databinding.SheetPickBinding
import com.supernova.launcher.search.CustomSearchChip
import com.supernova.launcher.search.SearchChip
import com.supernova.launcher.ui.MoveActions
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.groups.RowDrag

// Keep both lists local until Save so Cancel also undoes additions, edits and removals.
// Nebula: a sheet like the other lists of ticks (PickSheet) instead of a plain
// dialog: the launcher's own providers on one card, the user's on another,
// which are dragged into order by their handles.
internal class SearchChipsEditor(private val context: Context, private val prefs: LauncherPrefs) {
    private val selected = SearchChip.decode(prefs.searchChips).toMutableSet()
    private val custom = SearchBarConfig.decode(prefs.searchBarConfig).providers.toMutableList()
    private val look = PickerLook.of(context, prefs)
    private val views = SheetPickBinding.inflate(LayoutInflater.from(context))
    private val rows = SearchChipRows(look, views.pickList)

    fun show(save: (List<PrefWrite<*>>) -> Unit) {
        val sheet = Sheets.open(context)
        views.pickTitle.setText(R.string.search_with_sites)
        views.pickTitle.setTextColor(look.ink)
        views.pickButtons.isVisible = true
        views.pickCancel.setTextColor(look.accent)
        views.pickCancel.setOnClickListener { sheet.dismiss() }
        views.pickSave.setTextColor(look.onAccent)
        views.pickSave.backgroundTintList = ColorStateList.valueOf(look.accent)
        views.pickSave.setOnClickListener {
            sheet.dismiss()
            save(
                listOf(
                    PrefWrite(Pref.searchChips, SearchChip.encode(SearchChip.entries.filter { it in selected })),
                    PartWrite.searchBars(prefs) { copy(providers = custom.toList()) }
                )
            )
        }
        draw()
        sheet.setContentView(views.root)
        look.sheet(sheet)
        sheet.show()
        Sheets.guardEdits(sheet)
    }

    private fun draw() {
        views.pickList.removeAllViews()
        SearchChip.entries.forEachIndexed { index, chip ->
            val last = index == SearchChip.entries.lastIndex
            val row = rows.add(context.getString(EnumLabels.of(chip)), first = index == 0, last = last)
            rows.tick(row, chip in selected) { checked -> if (checked) selected.add(chip) else selected.remove(chip) }
        }
        val own = custom.mapIndexed(::ownRow)
        own.forEachIndexed { index, row ->
            val handle = row.getChildAt(0)
            RowDrag(row, own, index, look.card) { to -> move(index, to) }.attach(handle)
            // The same moves for a screen reader, which cannot drag.
            MoveActions.set(handle) { delta ->
                val to = index + delta
                (to in custom.indices).also { moves -> if (moves) move(index, to) }
            }
        }
        val add = addRow()
        // The user's own start a card of their own.
        (own.firstOrNull() ?: add).updateLayoutParams<LinearLayout.LayoutParams> { topMargin = context.dp(GAP_DP) }
    }

    private fun ownRow(index: Int, chip: CustomSearchChip): LinearLayout {
        val row = rows.add(chip.name, first = index == 0, last = false)
        rows.tick(row, chip.enabled) { custom[index] = custom[index].copy(enabled = it) }
        rows.handle(row, context.getString(R.string.edit_order_drag, chip.name))
        rows.editButton(row, context.getString(R.string.search_chip_edit, chip.name)) { edit(index) }
        return row
    }

    private fun addRow(): View {
        val row = rows.add(context.getString(R.string.search_chip_add), first = custom.isEmpty(), last = true)
        rows.action(row, R.drawable.ic_menu_add) { edit(null) }
        return row
    }

    private fun move(from: Int, to: Int) {
        custom.add(to, custom.removeAt(from))
        draw()
    }

    // A new provider goes last, which a long list has out of sight.
    private fun showEnd() {
        val scroll = views.pickList.parent as NestedScrollView
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun edit(index: Int?) = SearchChipDialog.show(
        context, index?.let(custom::get),
        onRemove = {
            index?.let(custom::removeAt)
            draw()
        }
    ) { chip ->
        if (index == null) custom.add(chip) else custom[index] = chip
        draw()
        if (index == null) showEnd()
    }

    private companion object {
        const val GAP_DP = 12
    }
}
