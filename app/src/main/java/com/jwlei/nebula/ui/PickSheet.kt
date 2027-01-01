package com.jwlei.nebula.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.CheckedTextView
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.jwlei.nebula.R
import com.jwlei.nebula.databinding.SheetPickBinding

// Nebula: a short list to pick from, on a sheet in the settings colours
// (PickerLook), in place of a plain dialog: one, which a tap picks, or any
// number, kept until Save. With icons, each row shows its own beside its
// label (a null keeps the room, so the labels line up). With headings, by the
// row each stands over, the rows below one are a card of their own.
class PickSheet(
    private val look: PickerLook,
    private val title: CharSequence,
    private val labels: List<CharSequence>,
    private val icons: List<PickIcon?> = emptyList(),
    private val headings: Map<Int, CharSequence> = emptyMap()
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
            // Nebula: marked as ChoiceMenu marks it: label in the accent, a tick at
            // the end. Every row keeps the tick's room, so the labels wrap alike.
            label(row).apply {
                setCheckMarkDrawable(R.drawable.ic_check)
                checkMarkTintList = ColorStateList.valueOf(if (chosen) look.accent else Color.TRANSPARENT)
                if (chosen) setTextColor(look.accent)
            }
            row.setOnClickListener {
                sheet.dismiss()
                onPick(index)
            }
        }
        sheet.setOnCancelListener { onCancel() }
        show(sheet)
    }

    // ticked is left as it is; Save hands over the ticks as they are then.
    // Nebula: confirm, the button's word where Save isn't it (Next);
    // needsOne, no going on with nothing ticked. note: a line under the title,
    // about the ticks as they are.
    fun many(
        ticked: BooleanArray,
        @StringRes confirm: Int = R.string.save,
        needsOne: Boolean = false,
        note: ((BooleanArray) -> CharSequence?)? = null,
        onSave: (BooleanArray) -> Unit
    ) {
        val sheet = Sheets.open(context)
        val ticks = ticked.copyOf()
        fun allowSave() {
            val allowed = !needsOne || ticks.any { it }
            views.pickSave.isEnabled = allowed
            views.pickSave.alpha = if (allowed) 1f else DISABLED_ALPHA
        }
        // Once there, its room stays, so the rows don't move back and forth.
        fun say() {
            val said = note?.invoke(ticks)
            views.pickNote.text = said
            if (said != null) views.pickNote.isVisible = true
        }
        views.pickNote.setTextColor(look.muted)
        say()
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
                allowSave()
                say()
            }
        }
        views.pickButtons.isVisible = true
        views.pickCancel.setTextColor(look.accent)
        views.pickCancel.setOnClickListener { sheet.dismiss() }
        views.pickSave.setText(confirm)
        views.pickSave.setTextColor(look.onAccent)
        views.pickSave.backgroundTintList = ColorStateList.valueOf(look.accent)
        allowSave()
        views.pickSave.setOnClickListener {
            sheet.dismiss()
            onSave(ticks)
        }
        show(sheet)
        Sheets.guardEdits(sheet)
    }

    private fun heading(text: CharSequence) {
        val view = LayoutInflater.from(context).inflate(R.layout.item_pick_heading, views.pickList, false) as TextView
        view.text = text
        view.setTextColor(look.muted)
        views.pickList.addView(view)
    }

    private fun row(index: Int, fill: Int): View {
        headings[index]?.let(::heading)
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
            maxLines = MOST_LINES
            setTextColor(look.ink)
        }
        val first = index == 0 || index in headings
        row.background = look.row(first, index == labels.lastIndex || index + 1 in headings, fill, lined = !first)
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

        // Two of a name, and two of what is said under it.
        const val MOST_LINES = 4
        const val DISABLED_ALPHA = 0.38f
    }
}
