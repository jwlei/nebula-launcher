package com.supernova.launcher.ui.settings

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.widget.CheckedTextView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.PressScale
import com.supernova.launcher.ui.dp

// Nebula: the rows of the "Search with" sheet (SearchChipsEditor), drawn as
// PickSheet's: each its slice of a card, with a tick at its end.
internal class SearchChipRows(private val look: PickerLook, private val list: LinearLayout) {
    private val context = look.context

    fun add(title: String, first: Boolean, last: Boolean): LinearLayout {
        val row = LayoutInflater.from(context).inflate(R.layout.row_folder_check, list, false) as LinearLayout
        icon(row).isVisible = false
        label(row).apply {
            text = title
            maxLines = 2
            setTextColor(look.ink)
        }
        row.background = look.row(first, last, look.card, lined = !first)
        list.addView(row)
        return row
    }

    fun tick(row: View, checked: Boolean, change: (Boolean) -> Unit) {
        val label = label(row)
        label.checkMarkTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(look.accent, look.muted)
        )
        label.isChecked = checked
        row.setOnClickListener {
            label.isChecked = !label.isChecked
            change(label.isChecked)
        }
    }

    // A row that does something instead: its sign, and no tick.
    fun action(row: View, @DrawableRes sign: Int, onClick: () -> Unit) {
        icon(row).apply {
            isVisible = true
            glyph(sign)
        }
        label(row).checkMarkDrawable = null
        row.setOnClickListener { onClick() }
    }

    // What a row is dragged by, its first view.
    fun handle(row: LinearLayout, spoken: String) {
        val handle = ImageView(context).apply {
            glyph(R.drawable.ic_drag_handle)
            contentDescription = spoken
        }
        row.addView(handle, 0, touchSize().apply { marginStart = -context.dp(OUT_DP) })
    }

    fun editButton(row: LinearLayout, spoken: String, onClick: () -> Unit) {
        val button = ImageButton(context).apply {
            glyph(R.drawable.ic_menu_edit)
            background = PressScale.borderlessRipple(context)
            contentDescription = spoken
            setOnClickListener { onClick() }
        }
        row.addView(button, touchSize().apply { marginEnd = -context.dp(OUT_DP) })
    }

    private fun ImageView.glyph(@DrawableRes sign: Int) {
        setImageResource(sign)
        imageTintList = ColorStateList.valueOf(look.muted)
        scaleType = ImageView.ScaleType.CENTER
    }

    private fun touchSize() = LinearLayout.LayoutParams(context.dp(TOUCH_DP), context.dp(TOUCH_DP))

    private fun icon(row: View): ImageView = row.findViewById(R.id.folderCheckIcon)

    private fun label(row: View): CheckedTextView = row.findViewById(R.id.folderCheckLabel)

    private companion object {
        // How far a button's touch size reaches into the row's own margins.
        const val OUT_DP = 12
        const val TOUCH_DP = 48
    }
}
