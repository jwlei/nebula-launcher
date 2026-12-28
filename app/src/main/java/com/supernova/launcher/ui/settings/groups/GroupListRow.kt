package com.supernova.launcher.ui.settings.groups

import androidx.annotation.StringRes
import com.supernova.launcher.data.AllTab
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.DrawerTabSet
import com.supernova.launcher.ui.DrawerTabSlot

// One line of the Drawer groups page's list. Each keeps one key for as long
// as it is on the page, so a change moves and rebinds rows rather than
// redrawing the list.
sealed class GroupListRow {
    abstract val key: String

    // Nebula: a row that can be dragged or stepped to another place, by its
    // id in the order of its card (GroupCards).
    sealed interface Movable {
        val id: String
        val isDefault: Boolean
    }

    // The drawer's tab bar as the groups make it, in the drawer's order
    // (DrawerTabSlot): the groups' tabs with All in its place among them,
    // then Work, with the tab the drawer opens on picked out over a few of
    // its apps. all and work: those tabs' labels, null while they are off.
    // allAt: how many of the groups' tabs come before All. barHidden: the
    // bar is off, and says so instead.
    data class Preview(
        val all: String?,
        val allAt: Int,
        val work: String?,
        val tabs: List<String>,
        // The tabs' group ids, and the default tab's (Pref.drawerDefaultTab).
        val tabIds: List<String>,
        val defaultTab: String,
        val apps: List<LaunchableApp>,
        val barHidden: Boolean
    ) : GroupListRow() {
        override val key: String get() = "preview"

        private val slots: List<DrawerTabSlot<Int>>
            get() = DrawerTabSlot.order(all != null, tabs.indices.toList(), work != null, private = false, allAt)

        val labels: List<String>
            get() = slots.map { slot ->
                when (slot) {
                    is DrawerTabSlot.Group -> tabs[slot.group]
                    DrawerTabSlot.Work -> work.orEmpty()
                    else -> all.orEmpty()
                }
            }

        val selected: Int
            get() = DrawerTabSet.opensOn(slots, defaultTab) { tabIds[it] }

        // Nebula: the bar with the Tabs card's rows as a drag has them now.
        fun inOrder(order: List<Movable>): Preview {
            val groups = order.filterIsInstance<Group>().map { it.group }
            return copy(
                allAt = order.indexOfFirst { it is All }.coerceAtLeast(0),
                tabs = groups.map { it.name },
                tabIds = groups.map { it.id }
            )
        }
    }

    data class Header(@StringRes val title: Int) : GroupListRow() {
        override val key: String get() = "header:$title"
    }

    // A tab or a folder: its apps (a tab's first few are its picture), the
    // drawer folders a tab holds, whether its apps stay in the main tab too,
    // and whether the drawer opens on it.
    data class Group(
        val group: DrawerGroup,
        val members: List<LaunchableApp>,
        val folders: Int,
        val kept: Boolean,
        override val isDefault: Boolean
    ) : GroupListRow(), Movable {
        override val key: String get() = "group:${group.id}"
        override val id: String get() = group.id
    }

    // Nebula: the All tab among the group tabs. It is no group, so it has no
    // apps to count and never leaves the Tabs card; hidden: Hide the All tab
    // keeps it out of the bar.
    data class All(
        val tab: AllTab,
        val name: String,
        val hidden: Boolean,
        override val isDefault: Boolean
    ) : GroupListRow(), Movable {
        override val key: String get() = "all"
        override val id: String get() = AllTab.ID
    }

    // New tab / New folder, the last of its card's rows.
    data class Add(val type: DrawerGroupType) : GroupListRow() {
        override val key: String get() = "add:$type"
    }

    // Nebula: the Default tab setting at the foot of the Tabs card: the
    // tab's name, and why it has no say now (GroupWaits), null while it has.
    data class DefaultTab(val value: String, @StringRes val waits: Int?) : GroupListRow() {
        override val key: String get() = "default"
    }

    // Nebula: the way to the Tab bar page, with how the bar is set.
    data class TabBar(val value: String) : GroupListRow() {
        override val key: String get() = "bar"
    }

    // A line of help: under a card, or opening the empty page.
    data class Caption(@StringRes val text: Int) : GroupListRow() {
        override val key: String get() = "caption:$text"
    }

    // The empty page's card for one kind of group: what it is, and its
    // New button.
    data class Empty(val type: DrawerGroupType) : GroupListRow() {
        override val key: String get() = "empty:$type"
    }
}
