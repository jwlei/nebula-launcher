package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.BadgePrefs
import com.jwlei.nebula.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: a row that others hang under comes before them in the settings
// search's results (SearchHeads). The pages are made the way the real index
// makes them (SettingsSearchIndex.rows), from rows nested and waiting as the
// catalogue's are.
class SearchHeadsTest {

    private val titles = mapOf(
        PAGE to "Icons and labels", OTHER to "Dock", 10 to "Icon size", 11 to "Notification badges",
        12 to "Badge style", 13 to "Badge color", 14 to "Badge number color", 15 to "Badge corner radius",
        16 to "Badge position", 17 to "Test notification badge", 18 to "Badges", 20 to "Show dock",
        21 to "Dock background", 22 to "Dock rows", 23 to "Dock pages", 24 to "Dock corner radius",
        25 to "Icon labels", 26 to "Custom labels", 27 to "Label size", 28 to "Label font", 29 to "Layout",
        30 to "System", 31 to "Hide status bar", 32 to "Transparent status bar", 33 to "Status bar icon color",
        WORDS to "badge number, notification count"
    )

    private fun toggle(title: Int) = SettingItem.Toggle(title, get = { false }, set = {})

    // As on Icons and labels: the switch, then its rows, each one step in and
    // waiting on it.
    private val badges: List<SettingItem> = listOf(
        toggle(10),
        SettingItem.Header(18),
        toggle(11).searchableBy(WORDS)
    ) + (12..16).map { toggle(it).waitsOn(11) { !it.badge.badges }.nested() } +
        toggle(17).waitsOn(11) { !it.badge.badges }

    // As on Dock: every row waits on the page's switch, none is nested under it.
    private val dock: List<SettingItem> = listOf(toggle(20)) +
        (21..24).map { toggle(it).waitsOn(20) { !it.dock.dockEnabled } } + listOf(
            SettingItem.Header(29),
            toggle(25).waitsOn(20) { !it.dock.dockEnabled },
            toggle(26).nested(),
            toggle(27).nested(2),
            toggle(28).nested(2),
            SettingItem.Header(30),
            toggle(31),
            toggle(32).waitsOn(31) { it.screen.hideStatusBar },
            toggle(33).waitsOn(32) { false }.nested()
        )

    private val index = SettingsSearchIndex(
        listOf(PAGE to badges, OTHER to dock)
            .flatMap { (page, rows) -> SettingsSearchIndex.rows(page, rows, titles::getValue) }
    )

    private fun found(query: String, prefs: LauncherPrefs = LauncherPrefs()) =
        index.search(query, prefs).map { it.entry.itemLabel }

    @Test
    fun aRowHangsUnderTheLessDeepRowsBeforeItInItsGroup() {
        val over = SearchHeads.over(dock)
        fun under(title: Int) = over[dock.first { it.title == title }].orEmpty().map { it.title }

        assertEquals(emptyList(), under(21))
        assertEquals(listOf(25), under(26))
        assertEquals(listOf(25, 26), under(27))
        assertEquals(listOf(25, 26), under(28))
        // A label starts a group: the switch after it hangs under nothing before it.
        assertEquals(emptyList(), under(25))
        assertEquals(emptyList(), SearchHeads.over(badges)[badges[2]].orEmpty())
    }

    // The rows that start with the word ranked first, and four fill a page's
    // list: the switch they all need was behind "more".
    @Test
    fun aSwitchComesBeforeTheRowsUnderIt() {
        val shown = found("badges")

        assertEquals("Notification badges", shown.first())
        assertEquals(
            listOf("Badge style", "Badge color", "Badge number color", "Badge corner radius", "Badge position"),
            shown.subList(1, 6)
        )
        assertEquals(shown.toSet(), found("badges", LauncherPrefs(badge = BadgePrefs(badges = true))).toSet())
        assertEquals("Notification badges", found("badges", LauncherPrefs(badge = BadgePrefs(badges = true))).first())
    }

    @Test
    fun aPagesOwnSwitchComesBeforeTheRowsThatWaitOnIt() {
        assertEquals(listOf("Show dock", "Dock background", "Dock rows", "Dock pages"), found("dock").take(4))
    }

    // Under Icon labels are Custom labels and, under that, the size and font.
    @Test
    fun eachRowComesBeforeItsOwn() {
        assertEquals(listOf("Icon labels", "Custom labels", "Label size", "Label font"), found("labels").take(4))
    }

    // The third waits on the second, which waits on the first: by rank they
    // were the other way round.
    @Test
    fun aRowMovedIsFollowedByTheOneOverIt() {
        assertEquals(
            listOf("Hide status bar", "Transparent status bar", "Status bar icon color"), found("status bar")
        )
    }

    // "badge number" names Badge number color. The switch is found too, by
    // its other words, and stays after it.
    @Test
    fun aRowFoundByItsOtherWordsStaysWhereItsRankPutIt() {
        assertEquals(listOf("Badge number color", "Notification badges"), found("badge number"))
        assertEquals(listOf("Notification badges"), found("notification count"))
    }

    // A row the query doesn't find is not brought in, and rows of another
    // page are not moved by a switch that isn't theirs.
    @Test
    fun onlyAFoundRowIsMovedAndOnlyOverItsOwnPagesRows() {
        assertEquals(listOf("Badge color", "Badge number color"), found("badge color"))
        assertEquals(listOf("Dock corner radius", "Badge corner radius"), found("corner radius"))
        assertEquals(listOf("Icon size"), found("icon size"))
    }

    private companion object {
        const val PAGE = 1
        const val OTHER = 2
        const val WORDS = 3
    }
}
