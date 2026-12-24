package com.supernova.launcher.ui.settings.groups

import com.supernova.launcher.R
import com.supernova.launcher.data.AllTab
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// What a drag or a screen reader's step may do on the Drawer groups page, and
// the orders the page then stores (LauncherViewModel.arrangeGroups).
class GroupCardsTest {

    private fun group(id: String, type: DrawerGroupType) = GroupListRow.Group(
        DrawerGroup(id, emptySet(), type = type), members = emptyList(), folders = 0, kept = true, isDefault = false
    )

    private val all = GroupListRow.All(AllTab(), "All", hidden = false, isDefault = true)
    private val games = group("Games", DrawerGroupType.TAB)
    private val social = group("Social", DrawerGroupType.TAB)
    private val tools = group("Tools", DrawerGroupType.FOLDER)
    private val newTab = GroupListRow.Add(DrawerGroupType.TAB)
    private val newFolder = GroupListRow.Add(DrawerGroupType.FOLDER)
    private val preview = GroupListRow.Preview(
        all = "All", allAt = 0, work = null, tabs = listOf("Games", "Social"), tabIds = listOf("Games", "Social"),
        defaultTab = "", apps = emptyList(), barHidden = false
    )

    private fun page(tabs: List<GroupListRow>, folders: List<GroupListRow>): List<GroupListRow> =
        listOf(preview, GroupListRow.Header(R.string.group_tabs_header)) + tabs + newTab +
            GroupListRow.DefaultTab("All", waits = null) + GroupListRow.Caption(R.string.group_tab_hint) +
            GroupListRow.Header(R.string.group_folders_header) + folders + newFolder

    private val rows = page(listOf(all, games, social), listOf(tools))

    private fun canDrop(row: GroupListRow, over: GroupListRow, on: List<GroupListRow> = rows) =
        GroupCards.canDrop(on, on.indexOf(row), on.indexOf(over))

    private fun drag(row: GroupListRow, over: GroupListRow, on: List<GroupListRow> = rows) =
        GroupCards.moved(on, on.indexOf(row), on.indexOf(over))

    private fun tabs(on: List<GroupListRow>) = GroupCards.ids(on, DrawerGroupType.TAB)
    private fun folders(on: List<GroupListRow>) = GroupCards.ids(on, DrawerGroupType.FOLDER)

    @Test
    fun allMovesAmongTheTabsAndNeverToTheFolders() {
        assertTrue(canDrop(all, over = games))
        assertTrue(canDrop(all, over = social))
        assertFalse(canDrop(all, over = tools))
        assertFalse(canDrop(all, over = newFolder))
        assertFalse(canDrop(all, over = newTab))
        // The New row is the way onto a card with nothing on it.
        assertFalse(canDrop(all, over = newFolder, on = page(listOf(all, games), emptyList())))
    }

    @Test
    fun groupsPassAllAndCrossCardsAsBefore() {
        assertTrue(canDrop(games, over = all))
        assertTrue(canDrop(games, over = tools))
        assertTrue(canDrop(games, over = newFolder))
        assertTrue(canDrop(tools, over = all))
        assertTrue(canDrop(tools, over = newTab))
        // Its own card's New row stays at the foot.
        assertFalse(canDrop(games, over = newTab))
        assertFalse(canDrop(tools, over = newFolder))
    }

    @Test
    fun nothingLandsOnTheOtherRowsAndTheyDoNotMove() {
        val others = rows.filter { it !is GroupListRow.Movable && it !is GroupListRow.Add }
        assertEquals(5, others.size)
        others.forEach {
            assertFalse("$it", canDrop(tools, over = it))
            assertFalse("$it", canDrop(it, over = games))
        }
        assertFalse(canDrop(newTab, over = tools))
        // A row on its way out has no position.
        assertFalse(GroupCards.canDrop(rows, -1, 3))
        assertFalse(GroupCards.canDrop(rows, 3, -1))
    }

    @Test
    fun theTabsAreStoredWithAllInItsPlace() {
        assertEquals(listOf(AllTab.ID, "Games", "Social"), tabs(rows))
        assertEquals(listOf("Games", AllTab.ID, "Social"), tabs(drag(all, over = games)))
        assertEquals(listOf("Games", "Social", AllTab.ID), tabs(drag(all, over = social)))
        assertEquals(listOf("Games", AllTab.ID, "Social"), tabs(drag(games, over = all)))
        assertEquals(listOf("Tools"), folders(drag(all, over = social)))
    }

    @Test
    fun aFolderDraggedUpGoesInOnEitherSideOfAll() {
        val atFoot = drag(tools, over = newTab)
        assertEquals(listOf(AllTab.ID, "Games", "Social", "Tools"), tabs(atFoot))
        assertEquals(emptyList<String>(), folders(atFoot))
        assertEquals(listOf("Tools", AllTab.ID, "Games", "Social"), tabs(drag(tools, over = all, on = atFoot)))
    }

    @Test
    fun aFolderCanJoinATabsCardWithOnlyAllOnIt() {
        val onlyAll = page(listOf(all), listOf(tools))
        assertTrue(canDrop(tools, over = newTab, on = onlyAll))
        assertEquals(listOf(AllTab.ID, "Tools"), tabs(drag(tools, over = newTab, on = onlyAll)))
    }

    @Test
    fun aTabDraggedDownLeavesAllAmongTheTabs() {
        val moved = drag(social, over = tools)
        assertEquals(listOf(AllTab.ID, "Games"), tabs(moved))
        assertEquals(listOf("Social", "Tools"), folders(moved))
        val noFolder = page(listOf(all, social), emptyList())
        assertEquals(listOf("Social"), folders(drag(social, over = newFolder, on = noFolder)))
    }

    @Test
    fun thePreviewsBarFollowsTheDrag() {
        val moved = drag(all, over = games).first() as GroupListRow.Preview
        assertEquals(listOf("Games", "All", "Social"), moved.labels)
        assertEquals(1, moved.selected)
        assertEquals(listOf("All", "Games"), (drag(social, over = tools).first() as GroupListRow.Preview).labels)
    }

    @Test
    fun aStepPassesAllAsAnyOtherTab() {
        val bar = tabs(rows)
        assertEquals(listOf("Games", AllTab.ID, "Social"), GroupCards.stepped(bar, "Games", -1))
        assertEquals(listOf("Games", AllTab.ID, "Social"), GroupCards.stepped(bar, AllTab.ID, 1))
        assertEquals(listOf(AllTab.ID, "Social", "Games"), GroupCards.stepped(bar, "Games", 1))
        assertNull(GroupCards.stepped(bar, AllTab.ID, -1))
        assertNull(GroupCards.stepped(bar, "Social", 1))
        assertNull(GroupCards.stepped(bar, "Tools", 1))
    }
}
