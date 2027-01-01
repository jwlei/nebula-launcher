package com.jwlei.nebula.data

import com.jwlei.nebula.ui.DrawerTabBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Where a newly installed app goes, and what counts as moved out of New.
class NewAppsTest {

    private val shown = LauncherPrefs(drawer = DrawerPrefs(drawerTabBar = DrawerTabBar.TOP))
    private val hidden = shown.withDrawer { copy(drawerHideAllTab = true) }
    private val tabs = listOf("games", "work")

    private fun LauncherPrefs.to(target: String) = DrawerExtras.with(this) { copy(newAppsTo = target) }

    private fun app(name: String, installed: Long) =
        LaunchableApp(packageName = name, className = "Main", label = name, userSerial = 0, installTime = installed)

    @Test
    fun newAppsAreOnlyInAllUntilItIsHidden() {
        assertNull(NewApps.target(shown, tabs))
        assertEquals(NewApps.NEW_TAB, NewApps.target(hidden, tabs))
        assertEquals(NewApps.NEW_TAB, NewApps.target(shown.to(NewApps.NEW_TAB), emptyList()))
    }

    @Test
    fun aPickedTabTakesThemUntilItIsDeleted() {
        assertEquals("games", NewApps.target(hidden.to("games"), tabs))
        assertEquals(NewApps.NEW_TAB, NewApps.target(hidden.to("games"), listOf("work")))
        assertNull(NewApps.target(shown.to("games"), listOf("work")))
    }

    @Test
    fun withTheTabBarOffThereIsNoTabToGoTo() {
        assertNull(NewApps.target(hidden.to("games").withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }, tabs))
    }

    @Test
    fun theFirstScanFindsNoneNewAndTheNextOnlyLaterInstalls() {
        val before = listOf(app("a", 10), app("b", 20))
        assertEquals(emptyList<LaunchableApp>(), NewApps.since(null, before))
        val until = NewApps.latest(null, before)
        assertEquals(listOf("c"), NewApps.since(until, before + app("c", 30)).map { it.packageName })
        assertEquals(20L, NewApps.latest(until, listOf(app("a", 10))))
    }

    @Test
    fun aTabOrAFolderTheDrawerShowsMovesAnAppOut() {
        val loose = DrawerGroup("loose", setOf("0/a/Main"), type = DrawerGroupType.FOLDER)
        val held = DrawerGroup("held", setOf("0/b/Main"), type = DrawerGroupType.FOLDER)
        val smart = DrawerGroup("smart", setOf("0/c/Main"), type = DrawerGroupType.FOLDER, smart = true)
        val tab = DrawerGroup("games", setOf("0/d/Main", TabFolders.keyOf("held")))
        val groups = listOf(loose, held, smart, tab)
        val apps = listOf("0/a/Main", "0/b/Main", "0/c/Main", "0/d/Main")
        assertEquals(listOf("0/a/Main", "0/b/Main", "0/d/Main"), apps.filter { it in NewApps.placed(groups, false) })
        assertEquals(listOf("0/b/Main", "0/d/Main"), apps.filter { it in NewApps.placed(groups, true) })
    }

    @Test
    fun anUninstalledPackageLeavesAlone() {
        val keys = setOf("0/com.a/Main", "0/com.a/Other", "10/com.a/Main", "0/com.ab/Main")
        assertEquals(setOf("10/com.a/Main", "0/com.ab/Main"), NewApps.without(keys, "com.a", 0))
    }

    @Test
    fun aNewAppHasADotUntilItIsOpenedOrItsTimeHasPassed() {
        val hour = 60L * 60 * 1000
        val marks = NewApps.marked(emptySet(), listOf(app("a", 1), app("b", 1)), now = hour)
        assertEquals(setOf("0/a/Main=$hour", "0/b/Main=$hour"), marks)
        assertEquals(setOf("0/b/Main=$hour"), NewApps.opened(marks, setOf("0/a/Main")))
        val both = setOf("0/a/Main", "0/b/Main")
        mapOf(NewAppDot.HOUR to 1, NewAppDot.DAY to 24, NewAppDot.WEEK to 7 * 24).forEach { (fades, hours) ->
            val badge = BadgePrefs(newAppDotFades = fades)
            val end = hour + hours * hour
            assertEquals("$fades", both, NewApps.dotted(marks, badge, now = end - 1))
            assertEquals("$fades", emptySet<String>(), NewApps.dotted(marks, badge, now = end))
        }
        assertEquals(both, NewApps.dotted(marks, BadgePrefs(newAppDotFades = NewAppDot.NEVER), now = 9000 * hour))
    }

    @Test
    fun turnedOffNoneHasADotAndOnAgainTheUnopenedOnesDo() {
        val marks = NewApps.marked(setOf("0/a/Main=5"), listOf(app("b", 6)), now = 6)
        assertEquals(emptySet<String>(), NewApps.dotted(marks, BadgePrefs(newAppDot = false), now = 7))
        assertEquals(setOf("0/a/Main", "0/b/Main"), NewApps.dotted(marks, BadgePrefs(), now = 7))
    }

    // The setting can be made longer later, so a mark past its time stays.
    @Test
    fun aLongerTimeBringsBackTheDotOfAnAppStillUnopened() {
        val later = NewAppDot.DAY.ms + 5
        val marks = NewApps.marked(setOf("0/a/Main=5"), listOf(app("b", later)), now = later)
        assertEquals(setOf("0/b/Main"), NewApps.dotted(marks, BadgePrefs(newAppDotFades = NewAppDot.DAY), now = later))
        val week = BadgePrefs(newAppDotFades = NewAppDot.WEEK)
        assertEquals(setOf("0/a/Main", "0/b/Main"), NewApps.dotted(marks, week, now = later))
    }

    @Test
    fun installedAgainItsDotStartsOverAndAPrivateSpaceAppHasNone() {
        val again = NewApps.marked(setOf("0/a/Main=5"), listOf(app("a", 9)), now = 9)
        assertEquals(setOf("0/a/Main=9"), again)
        assertEquals(emptySet<String>(), NewApps.marked(emptySet(), listOf(app("p", 9).copy(privateSpace = true)), 9))
    }

    @Test
    fun aShortcutAddedToTheDrawerIsSortedAsANewAppIs() {
        val site = DrawerShortcuts.entry(DrawerShortcut(0, "browser", "https://a.b", "Site", 1))
        assertEquals(listOf(site), NewApps.sorted(listOf(site), shown))
        val work = shown.withDrawer { copy(drawerWorkTab = true) }
        assertEquals(emptyList<LaunchableApp>(), NewApps.sorted(listOf(site.copy(work = true)), work))
    }

    @Test
    fun theMarksFromBeforeADayAgoAreTheOnesDropped() {
        val day = 24 * 60 * 60 * 1000L
        val marks = setOf("0/a/Main=5", "0/b/Main=$day", "odd")
        assertEquals(setOf("0/b/Main=$day"), NewAppDot.DAY.still(marks, now = day + 5))
    }
}
