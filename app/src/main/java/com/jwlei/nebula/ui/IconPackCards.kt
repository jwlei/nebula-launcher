package com.jwlei.nebula.ui

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.databinding.ItemIconPackCardBinding

// Nebula: Change icon's cards, one on each line so that a pack's name has the
// room it needs. They are only ever added after the last one, so none moves from
// under a finger while the packs are still being read.
internal class IconPackCards(
    private val column: LinearLayout,
    private val look: PickerLook,
    private val inflater: LayoutInflater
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

    fun add(card: Card) {
        column.addView(viewOf(card))
        column.isVisible = true
    }

    private fun viewOf(card: Card): View {
        val views = ItemIconPackCardBinding.inflate(inflater, column, false)
        views.root.background = look.row(first = true, last = true, fill = look.card, lined = false)
        views.cardName.text = card.name
        views.cardNote.text = card.note
        views.cardNote.isVisible = card.note != null
        views.cardIcon.setImageDrawable(card.icon)
        views.cardIcon.isVisible = card.icon != null
        views.root.contentDescription = listOfNotNull(card.name, card.note).joinToString()
        views.root.setOnClickListener { card.run() }
        views.cardAll.isVisible = card.openAll != null
        views.cardAll.contentDescription = inflater.context.getString(R.string.icon_pack_all_icons, card.name)
        views.cardAll.setOnClickListener { card.openAll?.invoke() }
        return views.root
    }
}
