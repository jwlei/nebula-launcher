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
    // icon: none for a pack without one for the app. pick: that icon put on,
    // by a tap on it alone; a tap anywhere else on the card is `run`. opens:
    // there is a pack to open, which the arrow says.
    class Card(
        val name: CharSequence,
        val note: CharSequence? = null,
        val icon: Drawable? = null,
        val opens: Boolean = true,
        val pick: Pick? = null,
        val run: () -> Unit
    )

    // spoken: the icon as a screen reader names it.
    class Pick(val spoken: String, val run: () -> Unit)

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
        card.pick?.let { pick ->
            views.cardIcon.contentDescription = pick.spoken
            views.cardIcon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            views.cardIcon.setBackgroundResource(R.drawable.ripple_icon)
            views.cardIcon.setOnClickListener { pick.run() }
        }
        val name = if (card.opens) inflater.context.getString(R.string.icon_pack_all_icons, card.name) else card.name
        views.root.contentDescription = listOfNotNull(name, card.note).joinToString()
        views.root.setOnClickListener { card.run() }
        views.cardAll.isVisible = card.opens
        return views.root
    }
}
