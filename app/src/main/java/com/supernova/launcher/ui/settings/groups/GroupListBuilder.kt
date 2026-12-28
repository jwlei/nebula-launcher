package com.supernova.launcher.ui.settings.groups

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.LabelOrder
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.TabFolders
import com.supernova.launcher.ui.DrawerFolderPlace
import com.supernova.launcher.ui.DrawerLetters
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.DrawerTabSet
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.DefaultTabPick
import com.supernova.launcher.ui.settings.TabBarPage

// The Drawer groups page's list from what is stored: the tab bar preview,
// the Tabs card (All among them), the Folders card, each with its New row;
// or, with no group yet, what tabs and folders are.
class GroupListBuilder(private val context: Context, private val viewModel: LauncherViewModel) {

    fun rows(): List<GroupListRow> {
        val groups = viewModel.drawerGroups()
        if (groups.isEmpty()) {
            return listOf(
                GroupListRow.Caption(R.string.groups_intro),
                GroupListRow.Empty(DrawerGroupType.TAB),
                GroupListRow.Empty(DrawerGroupType.FOLDER)
            )
        }
        val apps = LabelOrder.sorted(viewModel.visibleApps()) { it.label }
        val tabs = groups.filter { it.type == DrawerGroupType.TAB }
        val folders = groups.filter { it.type == DrawerGroupType.FOLDER }
        val prefs = viewModel.state.value.prefs
        val tabRows = tabs.map { row(it, apps, TabFolders.inTab(it, folders).size, it.id == prefs.drawerDefaultTab) }
        return buildList {
            if (tabs.isNotEmpty()) add(preview(tabs, apps))
            val noTabs = tabs.isEmpty() && !viewModel.hasWorkApps()
            add(GroupListRow.TabBar(TabBarPage.state(context, prefs, noTabs)))
            add(GroupListRow.Header(R.string.group_tabs_header))
            addAll(tabsCard(prefs, tabRows, context::getString))
            // Nebula: with one tab there is All to put it before or after.
            if (tabs.isNotEmpty()) add(GroupListRow.Caption(R.string.group_tab_hint))
            add(GroupListRow.Header(R.string.group_folders_header))
            folders.forEach { add(row(it, apps, 0, false)) }
            add(GroupListRow.Add(DrawerGroupType.FOLDER))
            if (folders.isNotEmpty()) add(GroupListRow.Caption(folderHint(prefs)))
            // Nebula: what Smart on a folder or a tab means, and what stops them.
            if (groups.any { it.smart }) add(GroupListRow.Caption(R.string.group_smart_hint))
        }
    }

    // "3 tabs · 2 folders", the Drawer groups row's value on the App drawer
    // page; null with no group.
    fun summary(): CharSequence? {
        val groups = viewModel.drawerGroups()
        val tabs = groups.count { it.type == DrawerGroupType.TAB }
        val folders = groups.size - tabs
        val resources = context.resources
        return listOfNotNull(
            tabs.takeIf { it > 0 }?.let { resources.getQuantityString(R.plurals.group_tabs_count, it, it) },
            folders.takeIf { it > 0 }?.let { resources.getQuantityString(R.plurals.group_folders_count, it, it) }
        ).joinToString(context.getString(R.string.separator)).ifEmpty { null }
    }

    private fun row(group: DrawerGroup, apps: List<LaunchableApp>, folders: Int, isDefault: Boolean) =
        GroupListRow.Group(
            group = group,
            members = apps.filter { viewModel.hiddenKey(it) in group.members },
            folders = folders,
            kept = !viewModel.leavesMainList(group),
            isDefault = isDefault
        )

    // The bar's tabs as the drawer builds them (DrawerController.rebuildTabs):
    // the groups with All in its place among them unless it is hidden, then
    // Work while the work tab is on.
    private fun preview(tabs: List<DrawerGroup>, apps: List<LaunchableApp>): GroupListRow.Preview {
        val prefs = viewModel.state.value.prefs
        val work = viewModel.workTabActive()
        // With All hidden the bar starts on the first group tab.
        val opensOn = tabs.firstOrNull { it.id == prefs.drawerDefaultTab }
            ?: tabs.first().takeIf { prefs.drawerHideAllTab }
        val shown = opensOn?.let { tab -> apps.filter { viewModel.hiddenKey(it) in tab.members } }
            ?: mainList(apps, work)
        return GroupListRow.Preview(
            all = DrawerTabSet.allName(context, prefs).takeUnless { prefs.drawerHideAllTab },
            allAt = DrawerExtras.of(prefs).allTab.placeAmong(tabs.map { it.id }),
            work = context.getString(R.string.drawer_work).takeIf { work },
            tabs = tabs.map { it.name },
            tabIds = tabs.map { it.id },
            defaultTab = prefs.drawerDefaultTab,
            apps = shown.take(PREVIEW_APPS),
            barHidden = prefs.drawerTabBar == DrawerTabBar.NONE
        )
    }

    // The All list: without the apps a tab took out of it, and without the
    // work apps while they have a tab of their own.
    private fun mainList(apps: List<LaunchableApp>, work: Boolean): List<LaunchableApp> {
        val isolated = viewModel.isolatedTabKeys()
        return apps.filter { viewModel.hiddenKey(it) !in isolated && !(work && it.work) }
    }

    internal companion object {
        private const val PREVIEW_APPS = 5

        // Nebula: the Tabs card: the tabs with All in its place among them,
        // New tab, and, once there is a tab to pick, Default tab.
        fun tabsCard(
            prefs: LauncherPrefs,
            tabs: List<GroupListRow.Group>,
            text: (Int) -> String
        ): List<GroupListRow> {
            val pick = DefaultTabPick(prefs, tabs.map { it.group }, text)
            val allTab = DrawerExtras.of(prefs).allTab
            val all = GroupListRow.All(
                tab = allTab,
                name = DrawerTabSet.allName(prefs, text),
                hidden = DrawerTabSet.hidesAll(prefs, groups = tabs.isNotEmpty()),
                isDefault = tabs.isNotEmpty() && pick.onAll
            )
            return buildList {
                addAll(tabs)
                add(allTab.placeAmong(tabs.map { it.id }), all)
                add(GroupListRow.Add(DrawerGroupType.TAB))
                val picked = GroupListRow.DefaultTab(pick.label(pick.current), GroupWaits.defaultTab(prefs))
                if (tabs.isNotEmpty()) add(picked)
            }
        }

        // Nebula: the folders keep this page's order in the drawer's list
        // unless Folder placement puts each at its letter there.
        fun folderHint(prefs: LauncherPrefs): Int {
            val atLetters = DrawerFolderPlace.of(prefs) != DrawerFolderPlace.TOP &&
                DrawerLetters.lettered(prefs) && prefs.drawerSort != DrawerSort.CUSTOM
            return if (atLetters) R.string.group_folder_letter_hint else R.string.group_folder_hint
        }
    }
}
