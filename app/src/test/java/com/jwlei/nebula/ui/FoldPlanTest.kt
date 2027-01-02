package com.jwlei.nebula.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Add to in the long-press menu, for the groups the menus can hand it.
class FoldPlanTest {

    private fun row(label: String, full: String = label) =
        NebulaPopupMenu.Fold.Row(label, full, icon = 0, locked = false) {}

    private val pin = row("Pin to favorites")
    private val home = row("Home", "Add to Home")
    private val existing = row("Existing folder", "Add to existing folder")
    private val tab = row("Tab", "Move to tab")
    private val newFolder = row("New folder")
    private val groups = row("Manage tabs and folders")

    private fun under(rows: List<NebulaPopupMenu.Fold.Row>, icons: Boolean) =
        FoldPlan.of(rows, icons).let { plan ->
            assertNull(plan.alone)
            plan.under.map { "${plan.words(it)}" }
        }

    private fun alone(row: NebulaPopupMenu.Fold.Row, icons: Boolean) =
        FoldPlan.of(listOf(row), icons).let { plan ->
            assertEquals(emptyList(), plan.under)
            plan.alone?.let { "${plan.words(it)}" }
        }

    // Held in the drawer's list.
    @Test
    fun asIconsADrawerAppsAreAllUnderOne() {
        assertEquals(
            listOf(
                "Pin to favorites", "Add to Home", "Add to existing folder", "Move to tab", "New folder",
                "Manage tabs and folders"
            ),
            under(listOf(pin, home, existing, tab, newFolder, groups), icons = true)
        )
    }

    // Held in search or in a drawer folder, which offer no new folder.
    @Test
    fun asIconsFewerAreStillUnderOne() {
        assertEquals(listOf("Add to Home", "Move to tab"), under(listOf(home, tab), icons = true))
    }

    @Test
    fun asTextTheyKeepTheirShortNamesUnderAddTo() {
        assertEquals(
            listOf("Home", "Existing folder", "Tab", "New folder", "Manage tabs and folders"),
            under(listOf(home, existing, tab, newFolder, groups), icons = false)
        )
    }

    // A drawer with no tabs or folders, or a tab's menu.
    @Test
    fun oneAloneIsAnActionByItsWholeName() {
        listOf(true, false).forEach { icons -> assertEquals("Add to Home", alone(home, icons)) }
    }

    // A home app's Add to with no folder on the home screen yet.
    @Test
    fun oneAloneIsStillUnderAGroupThatIsAlwaysThere() {
        listOf(true, false).forEach { icons ->
            val plan = FoldPlan.of(listOf(newFolder), icons, always = true)
            assertNull(plan.alone)
            assertEquals(listOf("New folder"), plan.under.map { "${plan.words(it)}" })
        }
    }

    // A locked home screen and drawer.
    @Test
    fun noneLeavesNothing() {
        listOf(true, false).forEach { icons ->
            val plan = FoldPlan.of(emptyList(), icons)
            assertNull(plan.alone)
            assertEquals(emptyList(), plan.under)
        }
    }
}
