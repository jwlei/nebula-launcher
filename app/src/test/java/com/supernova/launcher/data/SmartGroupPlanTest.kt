package com.supernova.launcher.data

import com.supernova.launcher.ui.settings.groups.SmartIconStrip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: what Smart folders would make, as its sheet shows it and as a pass
// makes it, and what the sheet's Confirm sends to the store.
class SmartGroupPlanTest {

    private val names = SmartCategory.entries.associate { it.key to it.key }

    private fun apps(category: SmartCategory, vararg keys: String) = keys.map { it to category }

    private fun plan(
        apps: List<Pair<String, SmartCategory?>>,
        groups: List<DrawerGroup> = emptyList(),
        dismissed: Set<String> = emptySet()
    ) = SmartGroupPlan.proposals(apps, groups, dismissed, names, minApps = 3)

    private fun smart(category: SmartCategory, type: DrawerGroupType, vararg members: String) =
        DrawerGroup(category.key, members.toSet(), type = type, smart = true, id = category.key)

    private val games = apps(SmartCategory.GAMES, "g1", "g2", "g3")
    private val news = apps(SmartCategory.NEWS, "n1", "n2")

    @Test
    fun aCategoryIsTickedFromTheLeastNumberOfAppsAndShownWithFewer() {
        val made = plan(games + news + ("x" to null))
        assertEquals(listOf(SmartCategory.GAMES, SmartCategory.NEWS), made.map { it.category })
        assertEquals(listOf(true, false), made.map { it.ticked })
        assertEquals(listOf("g1", "g2", "g3"), made.first().apps)
    }

    @Test
    fun oneInTheDrawerStaysTickedWithFewerAndADeletedOneIsNot() {
        val made = plan(games + news, listOf(smart(SmartCategory.NEWS, DrawerGroupType.FOLDER, "n1")), setOf("Games"))
        assertFalse(made.first { it.category == SmartCategory.GAMES }.ticked)
        val kept = made.first { it.category == SmartCategory.NEWS }
        assertTrue(kept.exists && kept.ticked)
    }

    @Test
    fun anAppInTheUsersOwnFolderStaysThereAndOneInTheirTabDoesNot() {
        val folder = DrawerGroup("Mine", setOf("g1"), type = DrawerGroupType.FOLDER)
        val tab = DrawerGroup("Play", setOf("g2"), type = DrawerGroupType.TAB)
        assertEquals(listOf("g2", "g3"), plan(games, listOf(folder, tab)).single().apps)
    }

    @Test
    fun aCategoryNamedAsAGroupOfTheUsersIsNotOffered() {
        val mine = DrawerGroup("Games", setOf("z"), type = DrawerGroupType.TAB, id = "#1")
        assertEquals(listOf(SmartCategory.NEWS), plan(games + news, listOf(mine)).map { it.category })
    }

    @Test
    fun aPassMakesTheTickedOnesAsTheKindChosen() {
        val folders = SmartGroupPlan.pass(plan(games + news), SmartKind.FOLDERS)
        val made = folders.groups.single()
        assertEquals(DrawerGroup("Games", setOf("g1", "g2", "g3"), type = DrawerGroupType.FOLDER, smart = true), made)
        assertNull(made.keepInMain)
        val tab = SmartGroupPlan.pass(plan(games + news), SmartKind.TABS).groups.single()
        assertEquals(DrawerGroupType.TAB, tab.type)
        // A tab's apps stay in the main list too.
        assertEquals(true, tab.keepInMain)
        assertTrue(tab.smart)
    }

    @Test
    fun aNewInstallLeavesTheBigOnesOutAsDeleted() {
        val social = apps(SmartCategory.SOCIAL, "s1", "s2", "s3", "s4", "s5")
        val made = SmartGroupPlan.pass(plan(games + social), SmartKind.FOLDERS, maxApps = 4)
        assertEquals(listOf("Games"), made.groups.map { it.id })
        assertEquals(setOf("Social"), made.dismiss)
    }

    @Test
    fun confirmMakesExactlyTheTickedOnesAndDeletesTheRest() {
        val shown = plan(games + news, dismissed = setOf("News"))
        // News, deleted before and under the least number, is ticked; Games is not.
        val made = SmartGroupPlan.confirmed(shown, setOf(SmartCategory.NEWS), SmartKind.TABS)
        assertEquals(listOf("News"), made.groups.map { it.id })
        assertEquals(setOf("n1", "n2"), made.groups.single().members)
        assertEquals(setOf("Games"), made.dismiss)
        assertEquals(setOf("News"), made.revive)
    }

    @Test
    fun turningOnForgetsEveryCategoryDeletedBeforeButTheOnesNotTicked() {
        val made = SmartGroupPlan.confirmed(plan(games + news), setOf(SmartCategory.GAMES), SmartKind.FOLDERS, true)
        assertEquals(setOf("News"), made.dismiss)
        assertEquals(SmartCategory.entries.map { it.key }.toSet() - "News", made.revive)
    }

    // What the store then holds (LauncherPreferences.confirmSmartGroups).
    private fun stored(before: List<DrawerGroup>, outcome: SmartGroupPlan.Outcome): List<DrawerGroup> {
        val encoded = before.map { it.encode() }.toSet()
        val made = LauncherPreferences.withSmartGroups(encoded, outcome.groups, outcome.dismiss)
        val gone = SmartGroupPlan.foldersGone(before, made.mapNotNull(DrawerGroup::decode), outcome.dismiss)
        return SmartGroupPlan.withoutFolders(made, gone).mapNotNull(DrawerGroup::decode)
    }

    @Test
    fun theOtherKindTurnsTheSmartGroupsIntoItWithTheirAppsAndLeavesTheUsersAlone() {
        val folder = smart(SmartCategory.GAMES, DrawerGroupType.FOLDER, "g1", "g2", "g3").copy(order = 2)
        val mine = DrawerGroup("Mine", setOf("m", TabFolders.keyOf("Games")), type = DrawerGroupType.TAB, id = "#1")
        val before = listOf(folder, mine)
        val shown = plan(games, before)
        val after = stored(before, SmartGroupPlan.confirmed(shown, setOf(SmartCategory.GAMES), SmartKind.TABS))
        val tab = after.first { it.id == "Games" }
        assertEquals(DrawerGroupType.TAB, tab.type)
        assertEquals(setOf("g1", "g2", "g3"), tab.members)
        assertEquals(2, tab.order)
        assertTrue(tab.smart)
        // The tab that held the folder doesn't hold a tab.
        assertEquals(mine.copy(members = setOf("m")), after.first { it.id == "#1" })
    }

    @Test
    fun aSmartGroupKeepsTheFoldersItHolds() {
        val held = TabFolders.keyOf("#9")
        val tab = smart(SmartCategory.GAMES, DrawerGroupType.TAB, "g1", held)
        val made = SmartGroupPlan.pass(plan(games, listOf(tab)), SmartKind.TABS).groups.single()
        assertEquals(setOf("g1", "g2", "g3", held), made.members)
        assertEquals(3, plan(games, listOf(tab)).single().apps.size)
    }

    @Test
    fun onlyAFolderTakenAwayForGoodLeavesWhatHeldIt() {
        val games = smart(SmartCategory.GAMES, DrawerGroupType.FOLDER, "g1")
        val news = smart(SmartCategory.NEWS, DrawerGroupType.FOLDER, "n1")
        // Games not ticked; News left out by a pass, its category empty for now.
        assertEquals(setOf("Games"), SmartGroupPlan.foldersGone(listOf(games, news), emptyList(), setOf("Games")))
    }

    private val tools = apps(SmartCategory.TOOLS, "t1", "t2", "t3")
    private val shops = apps(SmartCategory.SHOPPING, "s1", "s2", "s3")

    @Test
    fun aPassMakesNoNewerCategoryThatWasNotTickedInTheSheet() {
        fun made(confirmed: Set<String>) =
            SmartGroupPlan.pass(plan(games + tools + shops), SmartKind.FOLDERS, confirmed = confirmed)
        assertEquals(listOf("Games"), made(emptySet()).groups.map { it.id })
        assertEquals(listOf("Games", "Tools"), made(setOf("Tools")).groups.map { it.id })
        // Not deleted either: the sheet still suggests it.
        assertEquals(emptySet<String>(), made(emptySet()).dismiss)
    }

    @Test
    fun theSheetSuggestsTheNewerCategoriesAsItDoesTheOthers() {
        val few = apps(SmartCategory.HEALTH, "h1")
        val shown = plan(tools + shops + few, dismissed = setOf("Shopping"))
        val ticks = shown.associate { it.category to it.ticked }
        assertEquals(
            mapOf(SmartCategory.SHOPPING to false, SmartCategory.HEALTH to false, SmartCategory.TOOLS to true), ticks
        )
    }

    @Test
    fun confirmKeepsTheNewerOnesTickedAndThoseItDidNotShow() {
        val made = SmartGroupPlan.confirmed(
            plan(games + tools + shops), setOf(SmartCategory.GAMES, SmartCategory.TOOLS), SmartKind.FOLDERS
        )
        assertEquals(setOf("Games", "Tools"), SmartGroupPlan.confirmedAfter(emptySet(), made))
        assertEquals(
            setOf("Games", "Tools", "Health"), SmartGroupPlan.confirmedAfter(setOf("Health", "Shopping"), made)
        )
    }

    @Test
    fun theStripShowsWhatFitsAndLeavesAPlaceForTheRest() {
        assertEquals(3, SmartIconStrip.shown(apps = 3, places = 6))
        assertEquals(6, SmartIconStrip.shown(apps = 6, places = 6))
        assertEquals(5, SmartIconStrip.shown(apps = 9, places = 6))
        assertEquals(0, SmartIconStrip.shown(apps = 9, places = 0))
    }
}
