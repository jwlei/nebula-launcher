package com.supernova.launcher.ui.settings.groups

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.databinding.ItemGroupAddBinding
import com.supernova.launcher.databinding.ItemGroupCaptionBinding
import com.supernova.launcher.databinding.ItemGroupEmptyBinding
import com.supernova.launcher.databinding.ItemGroupPreviewBinding
import com.supernova.launcher.databinding.ItemGroupRowBinding
import com.supernova.launcher.databinding.ItemSettingGroupLabelBinding
import com.supernova.launcher.databinding.ItemSettingGroupRowBinding
import com.supernova.launcher.ui.settings.NeededRow

// The Drawer groups page's list. A drag moves a row here first, with the tab
// bar preview following, and the page stores the order (and any group moved
// to the other card) when it is dropped.
class GroupListAdapter(
    private val icons: GroupIcons,
    private val listener: Listener
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    interface Listener {
        // A row's own page: a group's, or All's (AllTab.ID).
        fun open(id: String)
        fun add(type: DrawerGroupType)
        // A step up or down on its card, for a screen reader, which cannot
        // drag.
        fun step(id: String, delta: Int)
        // A press on a row's handle.
        fun startDrag(holder: RecyclerView.ViewHolder)
        // The Tab bar page: a tap on the preview's hidden-tab-bar notice, or on
        // the row that leads there.
        fun showTabBarSetting()
        fun pickDefaultTab()
        // The setting a greyed row needs.
        fun showNeeded(needed: NeededRow)
    }

    // As the list shows them now, a drag under way included (GroupCards).
    var rows: List<GroupListRow> = emptyList()
        private set

    // The colour of the cards that are views of their own (the empty page's).
    var cardColor = 0

    fun row(position: Int): GroupListRow? = rows.getOrNull(position)

    fun submit(next: List<GroupListRow>) {
        val diff = DiffUtil.calculateDiff(RowDiff(rows, next))
        rows = next
        diff.dispatchUpdatesTo(this)
    }

    // A dragged row passing another (GroupCards), and the preview's tabs
    // following.
    fun move(from: Int, to: Int) {
        val at = GroupCards.landing(rows, from, to)
        val next = GroupCards.moved(rows, from, to)
        val preview = next.indexOfFirst { it is GroupListRow.Preview }
        val redraw = preview >= 0 && next[preview] != rows[preview]
        rows = next
        notifyItemMoved(from, at)
        if (redraw) notifyItemChanged(preview)
    }

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int = when (rows[position]) {
        is GroupListRow.Preview -> R.layout.item_group_preview
        is GroupListRow.Header -> R.layout.item_setting_group_label
        is GroupListRow.Group, is GroupListRow.All -> R.layout.item_group_row
        is GroupListRow.Add -> R.layout.item_group_add
        is GroupListRow.DefaultTab, is GroupListRow.TabBar -> R.layout.item_setting_group_row
        is GroupListRow.Caption -> R.layout.item_group_caption
        is GroupListRow.Empty -> R.layout.item_group_empty
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            R.layout.item_group_preview ->
                GroupPreviewHolder(ItemGroupPreviewBinding.inflate(inflater, parent, false), icons, listener)
            R.layout.item_setting_group_label ->
                GroupHeaderHolder(ItemSettingGroupLabelBinding.inflate(inflater, parent, false))
            R.layout.item_group_row ->
                GroupRowHolder(ItemGroupRowBinding.inflate(inflater, parent, false), icons, listener)
            R.layout.item_group_add -> GroupAddHolder(ItemGroupAddBinding.inflate(inflater, parent, false), listener)
            R.layout.item_setting_group_row ->
                GroupSettingHolder(ItemSettingGroupRowBinding.inflate(inflater, parent, false), listener)
            R.layout.item_group_caption ->
                GroupCaptionHolder(ItemGroupCaptionBinding.inflate(inflater, parent, false))
            else -> GroupEmptyHolder(ItemGroupEmptyBinding.inflate(inflater, parent, false), listener)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is GroupListRow.Preview -> (holder as GroupPreviewHolder).bind(row)
            is GroupListRow.Header -> (holder as GroupHeaderHolder).bind(row)
            is GroupListRow.Group -> (holder as GroupRowHolder).bind(row)
            is GroupListRow.All -> (holder as GroupRowHolder).bind(row)
            is GroupListRow.Add -> (holder as GroupAddHolder).bind(row)
            is GroupListRow.DefaultTab -> (holder as GroupSettingHolder).bind(row)
            is GroupListRow.TabBar -> (holder as GroupSettingHolder).bind(row)
            is GroupListRow.Caption -> (holder as GroupCaptionHolder).bind(row)
            is GroupListRow.Empty -> (holder as GroupEmptyHolder).bind(row, cardColor)
        }
    }

    private class RowDiff(
        private val old: List<GroupListRow>,
        private val new: List<GroupListRow>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = old.size
        override fun getNewListSize(): Int = new.size
        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            old[oldItemPosition].key == new[newItemPosition].key

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            old[oldItemPosition] == new[newItemPosition]
    }
}
