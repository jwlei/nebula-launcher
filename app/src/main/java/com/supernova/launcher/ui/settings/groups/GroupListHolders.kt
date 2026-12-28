package com.supernova.launcher.ui.settings.groups

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import androidx.core.view.updatePaddingRelative
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.databinding.ItemGroupAddBinding
import com.supernova.launcher.databinding.ItemGroupAppBinding
import com.supernova.launcher.databinding.ItemGroupCaptionBinding
import com.supernova.launcher.databinding.ItemGroupEmptyBinding
import com.supernova.launcher.databinding.ItemGroupPreviewBinding
import com.supernova.launcher.databinding.ItemGroupRowBinding
import com.supernova.launcher.databinding.ItemSettingGroupLabelBinding
import com.supernova.launcher.databinding.ItemSettingGroupRowBinding
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.NeededRow

// The Drawer groups list's rows.

// The tab bar preview: a chip per tab, the one the drawer opens on picked
// out, over that tab's first apps in equal cells. With the bar hidden, a
// notice saying so, and a tap goes to the setting that shows it (#556).
internal class GroupPreviewHolder(
    private val binding: ItemGroupPreviewBinding,
    private val icons: GroupIcons,
    private val listener: GroupListAdapter.Listener
) : RecyclerView.ViewHolder(binding.root) {

    init {
        // Read out as a button while it is one.
        ViewCompat.setAccessibilityDelegate(binding.root, object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                if (host.isClickable) info.className = Button::class.java.name
            }
        })
    }

    fun bind(row: GroupListRow.Preview) {
        binding.previewNotice.isVisible = row.barHidden
        if (row.barHidden) {
            binding.root.setOnClickListener { listener.showTabBarSetting() }
        } else {
            binding.root.setOnClickListener(null)
            binding.root.isClickable = false
        }
        // The ripple keeps to the card's rounded corners; the chips, which
        // scroll out to its edges, aren't clipped.
        binding.root.clipToOutline = row.barHidden
        binding.previewScroll.isVisible = !row.barHidden
        binding.previewApps.isVisible = !row.barHidden && row.apps.isNotEmpty()
        // A picture of the tab bar: one stop for a screen reader, "Preview",
        // not a tab and five apps that take no tap.
        binding.previewScroll.contentDescription = binding.root.context.getString(R.string.a11y_preview)
        binding.previewTabs.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        binding.previewApps.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        if (row.barHidden) return
        val inflater = LayoutInflater.from(binding.root.context)
        binding.previewTabs.removeAllViews()
        row.labels.forEachIndexed { index, label ->
            val chip = inflater.inflate(R.layout.item_group_chip, binding.previewTabs, false) as TextView
            chip.text = label
            chip.isSelected = index == row.selected
            binding.previewTabs.addView(chip)
        }
        // The picked tab is in view, however many come before it.
        binding.previewScroll.post {
            binding.previewTabs.getChildAt(row.selected)?.let { binding.previewScroll.scrollTo(it.left, 0) }
        }
        binding.previewApps.removeAllViews()
        repeat(APP_SLOTS) { index ->
            val cell = ItemGroupAppBinding.inflate(inflater, binding.previewApps, false)
            val app = row.apps.getOrNull(index)
            if (app == null) {
                cell.root.visibility = View.INVISIBLE
            } else {
                cell.appIcon.setImageDrawable(icons.app(app))
                cell.appLabel.text = app.label
            }
            binding.previewApps.addView(
                cell.root, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
    }

    private companion object {
        const val APP_SLOTS = 5
    }
}

internal class GroupHeaderHolder(private val binding: ItemSettingGroupLabelBinding) :
    RecyclerView.ViewHolder(binding.root) {
    fun bind(row: GroupListRow.Header) {
        binding.settingHeader.setText(row.title)
    }
}

// A tab or folder, or All among the tabs: a tap opens its page, its handle
// (or a hold on the row) drags it, and a screen reader gets Move up and Move
// down instead.
internal class GroupRowHolder(
    private val binding: ItemGroupRowBinding,
    private val icons: GroupIcons,
    private val listener: GroupListAdapter.Listener
) : RecyclerView.ViewHolder(binding.root) {

    private var moveActions = emptyList<Int>()

    fun bind(row: GroupListRow.Group) {
        val group = row.group
        val tag = when {
            row.isDefault -> R.string.group_default_tag
            group.smart -> R.string.group_smart_tag
            else -> 0
        }
        bindText(group.name, tag, summary(row))
        bindPicture(if (group.type == DrawerGroupType.FOLDER) icons.folder(group) else icons.tab(row.members))
        bindMoves(row)
    }

    // Nebula: All's picture is its tab's icon: its apps are most of the
    // phone's, and the first three of them would say nothing.
    fun bind(row: GroupListRow.All) {
        val resources = binding.root.resources
        val about = listOfNotNull(R.string.group_shown_in_list, R.string.group_all_hidden.takeIf { row.hidden })
            .joinToString(resources.getString(R.string.separator)) { resources.getString(it) }
        bindText(row.name, if (row.isDefault) R.string.group_default_tag else 0, about)
        bindPicture(icons.allTab(row.tab), glyph = !row.tab.hasCustomIcon)
        bindMoves(row)
    }

    private fun bindText(name: String, tag: Int, summary: String) {
        binding.groupName.text = name
        binding.groupTag.isVisible = tag != 0
        if (tag != 0) binding.groupTag.setText(tag)
        // Default wears the accent; Smart is a quiet note.
        binding.groupTag.isSelected = tag == R.string.group_default_tag
        binding.groupSummary.text = summary
    }

    // glyph: one drawn in the text's colour, set in from the edges to stand
    // at a glyph's size where the others' app icons fill the space.
    private fun bindPicture(picture: Drawable?, glyph: Boolean = false) {
        binding.groupIcon.setPadding(if (glyph) binding.root.dp(GLYPH_INSET_DP) else 0)
        binding.groupIcon.imageTintList =
            if (glyph) ColorStateList.valueOf(binding.groupName.currentTextColor) else null
        binding.groupIcon.setImageDrawable(picture)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun bindMoves(row: GroupListRow.Movable) {
        binding.root.setOnClickListener { listener.open(row.id) }
        binding.groupHandle.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) listener.startDrag(this)
            false
        }
        moveActions.forEach { ViewCompat.removeAccessibilityAction(binding.root, it) }
        val resources = binding.root.resources
        moveActions = listOf(R.string.move_up to -1, R.string.move_down to 1).map { (label, delta) ->
            ViewCompat.addAccessibilityAction(binding.root, resources.getString(label)) { _, _ ->
                listener.step(row.id, delta)
                true
            }
        }
    }

    // "8 apps · 1 folder · also in main list", or "Empty".
    private fun summary(row: GroupListRow.Group): String {
        val resources = binding.root.resources
        val held = buildList {
            val apps = row.members.size
            if (apps > 0) add(resources.getQuantityString(R.plurals.group_apps_count, apps, apps))
            if (row.folders > 0) {
                add(resources.getQuantityString(R.plurals.group_folders_count, row.folders, row.folders))
            }
        }
        if (held.isEmpty()) return resources.getString(R.string.group_empty)
        val kept = if (row.kept) listOf(resources.getString(R.string.group_in_list_too)) else emptyList()
        return (held + kept).joinToString(resources.getString(R.string.separator))
    }

    private companion object {
        const val GLYPH_INSET_DP = 8
    }
}

internal class GroupAddHolder(
    private val binding: ItemGroupAddBinding,
    private val listener: GroupListAdapter.Listener
) : RecyclerView.ViewHolder(binding.root) {
    fun bind(row: GroupListRow.Add) {
        binding.groupAdd.setText(
            if (row.type == DrawerGroupType.TAB) R.string.new_tab else R.string.new_folder_group
        )
        binding.groupAdd.setOnClickListener { listener.add(row.type) }
    }
}

// Nebula: a settings row on this page: Default tab, under the tabs' New row,
// the tab's name at its end or, greyed, why it has no say now; and the way to
// the Tab bar page, with how the bar is set.
internal class GroupSettingHolder(
    private val binding: ItemSettingGroupRowBinding,
    private val listener: GroupListAdapter.Listener
) : RecyclerView.ViewHolder(binding.root) {

    init {
        binding.groupRowIcon.isVisible = false
    }

    fun bind(row: GroupListRow.DefaultTab) {
        // Text only, starting where the rows' names start, as New tab's does.
        show(R.string.drawer_default_tab, row.value, startDp = TEXT_START_DP, waits = row.waits)
        val needed = row.waits?.let(NeededRow::forReason)
        binding.root.isEnabled = row.waits == null || needed != null
        binding.root.setOnClickListener { needed?.let(listener::showNeeded) ?: listener.pickDefaultTab() }
    }

    fun bind(row: GroupListRow.TabBar) {
        show(R.string.group_tab_bar, row.value, startDp = ROW_START_DP)
        binding.root.setOnClickListener { listener.showTabBarSetting() }
    }

    private fun show(@StringRes title: Int, value: String, startDp: Int, @StringRes waits: Int? = null) {
        binding.root.updatePaddingRelative(start = binding.root.dp(startDp))
        binding.settingTitle.setText(title)
        binding.groupRowValue.text = value
        binding.groupRowValue.isVisible = waits == null
        waits?.let(binding.settingSubtitle::setText)
        binding.settingSubtitle.isVisible = waits != null
        val alpha = if (waits == null) 1f else WAITING_ALPHA
        binding.settingTitle.alpha = alpha
        binding.groupRowChevron.alpha = alpha
        binding.root.isEnabled = true
    }

    private companion object {
        const val TEXT_START_DP = 72
        const val ROW_START_DP = 16
    }
}

internal class GroupCaptionHolder(private val binding: ItemGroupCaptionBinding) :
    RecyclerView.ViewHolder(binding.root) {
    fun bind(row: GroupListRow.Caption) {
        binding.groupCaption.setText(row.text)
    }
}

// The empty page's card for tabs or for folders: its picture, what it is,
// and its New button.
internal class GroupEmptyHolder(
    private val binding: ItemGroupEmptyBinding,
    private val listener: GroupListAdapter.Listener
) : RecyclerView.ViewHolder(binding.root) {
    fun bind(row: GroupListRow.Empty, cardColor: Int) {
        val tab = row.type == DrawerGroupType.TAB
        binding.root.backgroundTintList = ColorStateList.valueOf(cardColor)
        binding.emptyArtTabs.isVisible = tab
        binding.emptyArtFolders.isVisible = !tab
        // The picked tab and the folder tile wear the accent.
        binding.emptyArtTab.isSelected = true
        binding.emptyArtFolder.isSelected = true
        binding.emptyTitle.setText(if (tab) R.string.group_tabs_header else R.string.group_folders_header)
        binding.emptyBody.setText(if (tab) R.string.groups_tabs_blurb else R.string.groups_folders_blurb)
        binding.emptyAdd.setText(if (tab) R.string.new_tab else R.string.new_folder_group)
        binding.emptyAdd.setOnClickListener { listener.add(row.type) }
    }
}
