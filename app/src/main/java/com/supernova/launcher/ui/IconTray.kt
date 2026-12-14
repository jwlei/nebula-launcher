package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.databinding.ItemIconTrayBinding

// Nebula: the row of icons at the top of both pickers: the apps picked so
// far, each with a cross (AppChecklist), or the apps that have widgets, the
// chosen one tinted (WidgetAppTray).
class IconTray @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : RecyclerView(context, attrs) {

    class Item(
        val label: String,
        val icon: () -> Drawable?,
        val chosen: Boolean = false,
        // What a screen reader says of one that a tap takes out; null: no cross.
        val takeOut: String? = null
    )

    var look: PickerLook? = null
    var onTap: (Int) -> Unit = {}
    private var items: List<Item> = emptyList()

    init {
        layoutManager = LinearLayoutManager(context, HORIZONTAL, false)
        adapter = Icons()
        itemAnimator = null
        clipToPadding = false
        val side = context.dp(SIDE_DP)
        setPadding(side, 0, side, 0)
        // A sheet drags by its first child that scrolls: that is its list.
        isNestedScrollingEnabled = false
    }

    @SuppressLint("NotifyDataSetChanged") // A tap can change several.
    fun show(next: List<Item>) {
        val grew = items.isNotEmpty() && next.size == items.size + 1
        items = next
        adapter?.notifyDataSetChanged()
        if (grew) scrollToPosition(next.lastIndex)
    }

    private class Holder(val views: ItemIconTrayBinding) : ViewHolder(views.root)

    private inner class Icons : Adapter<Holder>() {
        override fun getItemCount() = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val holder = Holder(ItemIconTrayBinding.inflate(LayoutInflater.from(parent.context), parent, false))
            holder.itemView.setOnClickListener {
                val at = holder.bindingAdapterPosition
                if (at != NO_POSITION) onTap(at)
            }
            return holder
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            val colors = look ?: return
            holder.views.trayIcon.setImageDrawable(item.icon())
            holder.views.trayLabel.text = item.label
            holder.views.trayLabel.setTextColor(colors.ink)
            holder.views.trayCross.isVisible = item.takeOut != null
            holder.views.trayCross.background = colors.plate(colors.ink, CROSS_RADIUS_DP)
            holder.views.trayCross.imageTintList = ColorStateList.valueOf(colors.page)
            holder.itemView.background =
                colors.plate(if (item.chosen) colors.tinted else Color.TRANSPARENT, CHOSEN_RADIUS_DP)
            holder.itemView.isSelected = item.chosen
            holder.itemView.contentDescription = item.takeOut ?: item.label
        }
    }

    private companion object {
        const val SIDE_DP = 12
        const val CROSS_RADIUS_DP = 10
        const val CHOSEN_RADIUS_DP = 16
    }
}
