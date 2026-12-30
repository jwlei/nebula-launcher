package com.jwlei.nebula.ui.settings

import android.content.Context
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import com.jwlei.nebula.R
import com.jwlei.nebula.databinding.SheetEditOrderBinding
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.MoveActions
import com.jwlei.nebula.ui.SettingsContext
import com.jwlei.nebula.ui.Sheets
import com.jwlei.nebula.ui.settings.groups.DockCardInks
import com.jwlei.nebula.ui.settings.groups.DockCardViews
import com.jwlei.nebula.ui.settings.groups.RowDrag

// Nebula: a sheet with a few things of a fixed kind dragged into order (edit
// mode's buttons, the drawer's bars), over a settings page whose preview
// follows each drop.
internal class OrderRows<T>(
    private val card: LinearLayout,
    private val label: (T) -> Int,
    private val icon: (T) -> Int,
    // The item let go at a place: stores it and says how they stand now.
    private val move: (T, Int) -> List<T>
) {
    private val context get() = card.context

    fun draw(items: List<T>) {
        val views = DockCardViews(context, DockCardInks.SHEET)
        val rows = items.map { item ->
            views.row(context.getString(label(item)), sign(icon(item))).apply { addView(views.handle(), 0) }
        }
        card.removeAllViews()
        rows.forEach(card::addView)
        rows.forEachIndexed { index, row ->
            val handle = row.getChildAt(0)
            handle.contentDescription =
                context.getString(R.string.edit_order_drag, context.getString(label(items[index])))
            RowDrag(row, rows, index, context.getColor(DockCardInks.SHEET.plate)) { to -> draw(move(items[index], to)) }
                .attach(handle)
            // The same moves for a screen reader, which cannot drag.
            MoveActions.set(handle) { delta ->
                val to = index + delta
                (to in items.indices).also { moves -> if (moves) draw(move(items[index], to)) }
            }
        }
    }

    // The icons are drawn white: in the ink of the sheet's text.
    private fun sign(@DrawableRes id: Int) = AppCompatResources.getDrawable(context, id)?.mutate()
        ?.apply { setTint(context.getColor(DockCardInks.SHEET.text)) }

    companion object {
        // rows: made for the card its sheet has for them, and drawn.
        fun show(
            context: Context,
            viewModel: LauncherViewModel,
            @StringRes title: Int,
            @StringRes note: Int = 0,
            rows: (LinearLayout) -> Unit
        ) {
            val colors = SettingsContext.of(context, viewModel.state.value.prefs)
            val binding = SheetEditOrderBinding.inflate(LayoutInflater.from(colors))
            binding.orderTitle.setText(title)
            rows(binding.editOrder)
            if (note != 0) binding.root.getChildAt(0).let { it as LinearLayout }
                .addView(DockCardViews(colors, DockCardInks.SHEET).hint(note))
            Sheets.open(colors).apply { setContentView(binding.root) }.show()
        }
    }
}
