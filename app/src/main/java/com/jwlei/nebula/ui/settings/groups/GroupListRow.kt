package com.jwlei.nebula.ui.settings.groups

import androidx.annotation.StringRes
import com.jwlei.nebula.data.AllTab
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.LaunchableApp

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

    // Nebula: Drawer opens on, a card of its own over the tabs: the
    // tab's name, and why it has no say now (GroupWaits), null while it has.
    data class DefaultTab(val value: String, @StringRes val waits: Int?) : GroupListRow() {
        override val key: String get() = "default"
    }

    // Nebula: the way to the Tab bar page, last, with how the bar is set.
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
