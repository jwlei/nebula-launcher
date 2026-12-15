package com.supernova.launcher.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.CheckedTextView
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.R
import com.supernova.launcher.databinding.SheetPickBinding

// Nebula: a short list to pick from, on a sheet in the settings colours
// (PickerLook), in place of a plain dialog: one, which a tap picks, or any
// number, kept until Save. With icons, each row shows its own beside its
// label (a null keeps the room, so the labels line up).
class PickSheet(
    private val look: PickerLook,
    private val title: CharSequence,
    private val labels: List<CharSequence>,
    private val icons: List<PickIcon?> = emptyList()
) {

    // A row's icon: as drawn (an app's own icon), or a glyph in the sheet's
    // ink, set in from the edges to sit at a glyph's size.
    class PickIcon(val drawable: Drawable, val glyph: Boolean = false)

    private val context = look.context
    private val views = SheetPickBinding.inflate(LayoutInflater.from(context))

    // selected: the one in force, marked; -1 for none. onCancel: closed
    // without a pick.
    fun one(selected: Int = -1, onCancel: () -> Unit = {}, onPick: (Int) -> Unit) {
        val sheet = Sheets.open(context)
        labels.indices.forEach { index ->
            val chosen = index == selected
            val row = row(index, if (chosen) look.tinted else look.card)
            row.isSelected = chosen
            label(row).checkMarkDrawable = null
            row.setOnClickListener {
                sheet.dismiss()
                onPick(index)
            }
        }
        sheet.setOnCancelListener { onCancel() }
        show(sheet)
    }

    // ticked is left as it is; Save hands over the ticks as they are then.
    fun many(ticked: BooleanArray, onSave: (BooleanArray) -> Unit) {
        val sheet = Sheets.open(context)
        val ticks = ticked.copyOf()
        labels.indices.forEach { index ->
            val row = row(index, look.card)
            val label = label(row)
            label.checkMarkTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(look.accent, look.muted)
            )
            label.isChecked = ticks[index]
            row.setOnClickListener {
                ticks[index] = !ticks[index]
                label.isChecked = ticks[index]
            }
        }
        views.pickButtons.isVisible = true
        views.pickCancel.setTextColor(look.ink)
        views.pickCancel.backgroundTintList = ColorStateList.valueOf(look.card)
        views.pickCancel.setOnClickListener { sheet.dismiss() }
        views.pickSave.setTextColor(look.onAccent)
        views.pickSave.backgroundTintList = ColorStateList.valueOf(look.accent)
        views.pickSave.setOnClickListener {
            sheet.dismiss()
            onSave(ticks)
        }
        show(sheet)
    }

    private fun row(index: Int, fill: Int): View {
        val row = LayoutInflater.from(context).inflate(R.layout.row_folder_check, views.pickList, false)
        val iconView = row.findViewById<ImageView>(R.id.folderCheckIcon)
        iconView.isVisible = icons.isNotEmpty()
        icons.getOrNull(index)?.let { icon ->
            if (icon.glyph) {
                iconView.setPadding(context.dp(GLYPH_INSET_DP))
                iconView.imageTintList = ColorStateList.valueOf(look.ink)
            }
            iconView.setImageDrawable(icon.drawable)
        }
        label(row).apply {
            text = labels[index]
            maxLines = 2
            setTextColor(look.ink)
        }
        row.background = look.row(index == 0, index == labels.lastIndex, fill, lined = index > 0)
        views.pickList.addView(row)
        return row
    }

    private fun label(row: View): CheckedTextView = row.findViewById(R.id.folderCheckLabel)

    private fun show(sheet: BottomSheetDialog) {
        views.pickTitle.text = title
        views.pickTitle.setTextColor(look.ink)
        sheet.setContentView(views.root)
        look.sheet(sheet)
        sheet.show()
    }

    private companion object {
        const val GLYPH_INSET_DP = 8
    }
}
