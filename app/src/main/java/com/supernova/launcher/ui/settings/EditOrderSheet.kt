package com.supernova.launcher.ui.settings

import android.content.Context
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.appcompat.content.res.AppCompatResources
import com.supernova.launcher.R
import com.supernova.launcher.databinding.SheetEditOrderBinding
import com.supernova.launcher.modes.EditAction
import com.supernova.launcher.modes.EditBar
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.MoveActions
import com.supernova.launcher.ui.SettingsContext
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.editHomeScreens
import com.supernova.launcher.ui.settings.groups.DockCardInks
import com.supernova.launcher.ui.settings.groups.DockCardViews
import com.supernova.launcher.ui.settings.groups.RowDrag

// Nebula: edit mode's buttons dragged into order, from its settings page,
// whose preview over the sheet follows each drop. The top row is the bar's
// first button. Each move is stored as it is made.
internal class EditOrderSheet private constructor(
    private val card: LinearLayout,
    private val viewModel: LauncherViewModel
) {
    private val context get() = card.context

    // Kept here: what a move stores comes back only once it is written.
    private var bar = EditBar.of(viewModel.state.value.prefs)

    private fun draw() {
        val views = DockCardViews(context, DockCardInks.SHEET)
        val actions = bar.actions
        val rows = actions.map { views.row(context.getString(it.label), icon(it)).apply { addView(views.handle(), 0) } }
        card.removeAllViews()
        rows.forEach(card::addView)
        rows.forEachIndexed { index, row ->
            val handle = row.getChildAt(0)
            val name = context.getString(actions[index].label)
            handle.contentDescription = context.getString(R.string.edit_order_drag, name)
            RowDrag(row, rows, index, context.getColor(DockCardInks.SHEET.plate)) { to -> move(actions[index], to) }
                .attach(handle)
            // The same moves for a screen reader, which cannot drag.
            MoveActions.set(handle) { delta ->
                val to = index + delta
                (to in actions.indices).also { moves -> if (moves) move(actions[index], to) }
            }
        }
    }

    private fun move(action: EditAction, to: Int) {
        bar = bar.withMoved(action, to)
        viewModel.editHomeScreens { prefs -> EditBar.edited(prefs) { copy(order = bar.order) } }
        draw()
    }

    // The bar's icons are drawn white: in the ink of the sheet's text.
    private fun icon(action: EditAction) = AppCompatResources.getDrawable(context, action.icon)?.mutate()
        ?.apply { setTint(context.getColor(DockCardInks.SHEET.text)) }

    companion object {
        fun show(context: Context, viewModel: LauncherViewModel) {
            val colors = SettingsContext.of(context, viewModel.state.value.prefs)
            val binding = SheetEditOrderBinding.inflate(LayoutInflater.from(colors))
            EditOrderSheet(binding.editOrder, viewModel).draw()
            Sheets.open(colors).apply { setContentView(binding.root) }.show()
        }
    }
}
