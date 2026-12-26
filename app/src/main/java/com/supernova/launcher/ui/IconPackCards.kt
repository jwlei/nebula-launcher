package com.supernova.launcher.ui

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ItemIconPackCardBinding

// Nebula: Change icon's cards, side by side in lines of `across`. They are only
// ever added after the last one, so none moves from under a finger while the
// packs are still being read.
internal class IconPackCards(
    private val column: LinearLayout,
    private val look: PickerLook,
    private val inflater: LayoutInflater,
    private val across: Int
) {
    // icon: none for a pack without one for the app. A tap is `run`; the arrow,
    // where there is a pack to open, opens all its icons.
    class Card(
        val name: CharSequence,
        val note: CharSequence? = null,
        val icon: Drawable? = null,
        val run: () -> Unit,
        val openAll: (() -> Unit)? = null
    )

    private var count = 0

    fun add(card: Card) {
        val line = if (count % across == 0) newLine() else column.getChildAt(column.childCount - 1) as LinearLayout
        val place = count % across
        line.removeViewAt(place)
        line.addView(viewOf(card, line), place)
        count++
        column.isVisible = true
    }

    private fun newLine() = LinearLayout(column.context).apply {
        orientation = LinearLayout.HORIZONTAL
        // Its places held, so a lone last card is as wide as the others.
        repeat(across) {
            addView(ItemIconPackCardBinding.inflate(inflater, this, false).root.apply { isInvisible = true })
        }
        column.addView(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun viewOf(card: Card, line: ViewGroup): View {
        val views = ItemIconPackCardBinding.inflate(inflater, line, false)
        views.root.background = look.row(first = true, last = true, fill = look.card, lined = false)
        views.cardName.text = card.name
        views.cardNote.text = card.note
        views.cardNote.isVisible = card.note != null
        views.cardIcon.setImageDrawable(card.icon)
        views.cardIcon.isVisible = card.icon != null
        views.root.contentDescription = listOfNotNull(card.name, card.note).joinToString()
        views.root.setOnClickListener { card.run() }
        views.cardAll.isInvisible = card.openAll == null
        views.cardAll.contentDescription = inflater.context.getString(R.string.icon_pack_all_icons, card.name)
        views.cardAll.setOnClickListener { card.openAll?.invoke() }
        return views.root
    }

    companion object {
        private const val WIDE_ENOUGH_DP = 170
        private const val MOST = 4

        // How many go side by side: fewer with large text or a narrow window.
        fun across(widthDp: Int, fontScale: Float): Int =
            (widthDp / (WIDE_ENOUGH_DP * fontScale.coerceAtLeast(1f))).toInt().coerceIn(1, MOST)
    }
}
