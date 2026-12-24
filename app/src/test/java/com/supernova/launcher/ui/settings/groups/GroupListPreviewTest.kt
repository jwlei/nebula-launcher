package com.supernova.launcher.ui.settings.groups

import org.junit.Assert.assertEquals
import org.junit.Test

class GroupListPreviewTest {

    private fun preview(all: String? = "All", work: String? = "Work", defaultTab: String = "", allAt: Int = 0) =
        GroupListRow.Preview(
            all = all,
            allAt = allAt,
            work = work,
            tabs = listOf("Games", "Social"),
            tabIds = listOf("g", "s"),
            defaultTab = defaultTab,
            apps = emptyList(),
            barHidden = false
        )

    @Test
    fun workChipFollowsTheGroupTabs() {
        assertEquals(listOf("All", "Games", "Social", "Work"), preview().labels)
    }

    @Test
    fun defaultTabIsPickedOutWhereverItSits() {
        assertEquals(2, preview(defaultTab = "s").selected)
        assertEquals(1, preview(all = null, defaultTab = "s").selected)
    }

    @Test
    fun noDefaultPicksAllOrWithItHiddenTheFirstChip() {
        assertEquals(0, preview().selected)
        assertEquals(0, preview(all = null).selected)
        assertEquals(listOf("Games", "Social"), preview(all = null, work = null).labels)
    }

    @Test
    fun allMovedIsShownAndPickedInItsPlace() {
        val moved = preview(all = "Everything", allAt = 1)
        assertEquals(listOf("Games", "Everything", "Social", "Work"), moved.labels)
        assertEquals(1, moved.selected)
        assertEquals(2, moved.copy(defaultTab = "s").selected)
    }
}
