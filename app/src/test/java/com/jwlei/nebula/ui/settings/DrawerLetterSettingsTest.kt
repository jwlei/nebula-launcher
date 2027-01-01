package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.AllTab
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.AllFolders
import com.jwlei.nebula.ui.DrawerFolderPlace
import com.jwlei.nebula.ui.DrawerLetters
import com.jwlei.nebula.ui.DrawerScrollStyle
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerTabOrder
import com.jwlei.nebula.ui.LetterPlace
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// The App drawer page's rows about its letters and folders: when each shows,
// and that a write or a reset of one leaves the rest of the drawer's JSON
// (the dock, the tabs' orders, the other letter settings) as it was.
class DrawerLetterSettingsTest {

    // The rest of the JSON, which no row here may touch.
    private val others = DrawerExtras(
        dock = DrawerDock(enabled = true, radiusDp = 7), orders = mapOf("tab" to listOf("a", "b")), locked = true
    )
    private val fresh = LauncherPrefs()
    private val store = MutableStateFlow(fresh)
    private var asked: Choice? = null
    private var tabs = true
    private val rows = DrawerLetterSettings(
        prefs = { store.value },
        write = { store.value = LauncherPreferences.applied(store.value, it) },
        pickChoice = { asked = it },
        text = { "$it" },
        sp = { "$it sp" },
        besideTabs = { tabs }
    )
    private val all = rows.order() + rows.hiding() + rows.column()

    private fun row(title: Int) = all.single { it.title == title }
    private fun toggle(title: Int) = row(title) as SettingItem.Toggle
    private fun slider(title: Int) = row(title) as SettingItem.Slider

    private fun prefs(
        letters: DrawerLetters = DrawerLetters(),
        sort: DrawerSort = DrawerSort.ALPHA,
        style: DrawerStyle = DrawerStyle.VERTICAL_LIST,
        foldersFirst: Boolean = true
    ) = LauncherPrefs(
        drawer = DrawerPrefs(
            drawerExtras = others.copy(letters = letters).encode(),
            drawerSort = sort,
            drawerStyle = style,
            drawerFoldersFirst = foldersFirst
        )
    )

    private fun shown(prefs: LauncherPrefs) = rows.order().filter { it.shownIn(prefs) }.map { it.title }

    private fun pickPlace(place: Int) {
        (row(R.string.folder_place) as SettingItem.Row).onClick()
        val choice = assertNotNull(asked)
        choice.onPick(choice.labels.indexOf("$place"))
    }

    @Test
    fun theRowsUnderGroupByLetterComeWithIt() {
        val folders = R.string.folder_place
        val group = R.string.drawer_group_letters
        val on = DrawerLetters(grouped = true)

        assertEquals(listOf(group, folders), shown(prefs()))
        assertEquals(listOf(group, R.string.letter_heading_size, folders), shown(prefs(on)))
        // How many rows go first is for a sort by use or date alone.
        assertEquals(
            listOf(group, R.string.letter_heading_size, R.string.letter_first, folders),
            shown(prefs(on, DrawerSort.MOST_USED))
        )
        // The line is for a number of them: after All there is no rest.
        assertEquals(
            listOf(group, R.string.letter_heading_size, R.string.letter_first, R.string.letter_line, folders),
            shown(prefs(on.copy(first = 2), DrawerSort.MOST_USED))
        )
        assertFalse(R.string.letter_line in shown(prefs(on.copy(first = 2))))
        // Pages have no headings.
        assertEquals(listOf(folders), shown(prefs(on, style = DrawerStyle.PAGED_GRID)))
    }

    // Grouped by letter in the other tabs alone, the headings are there to set.
    @Test
    fun theHeadingsRowsComeWithTheOtherTabsOwnOrderToo() {
        val heading = R.string.letter_heading_size
        fun others(sort: DrawerSort, own: Boolean = true) =
            DrawerTabOrder.with(prefs()) { copy(own = own, sort = sort, grouped = true) }

        assertFalse(heading in shown(others(DrawerSort.ALPHA, own = false)))
        assertTrue(heading in shown(others(DrawerSort.ALPHA)))
        assertFalse(R.string.letter_first in shown(others(DrawerSort.ALPHA)))
        assertTrue(R.string.letter_first in shown(others(DrawerSort.MOST_USED)))
    }

    @Test
    fun aCustomOrderSaysWhyItIsNotByLetter() {
        val custom = prefs(DrawerLetters(grouped = true), DrawerSort.CUSTOM)

        assertEquals(R.string.needs_sort_not_custom, toggle(R.string.drawer_group_letters).blockedBy(custom))
        assertEquals(listOf(R.string.drawer_group_letters, R.string.folder_place), shown(custom))
        assertNull(toggle(R.string.drawer_group_letters).blockedBy(prefs()))
    }

    // The folders go where they were dragged, once the main list was.
    @Test
    fun aDraggedListSaysWhyFoldersHaveNoPlaceOfTheirOwn() {
        val folders = row(R.string.folder_place)
        fun LauncherPrefs.dragged(tab: String?) =
            withDrawer { copy(drawerExtras = DrawerExtras.of(this@dragged).withOrder(tab, listOf("b", "a")).encode()) }
        val custom = prefs(sort = DrawerSort.CUSTOM)

        assertNull(folders.blockedBy(custom))
        assertNull(folders.blockedBy(custom.dragged("other")))
        assertEquals(R.string.needs_sort_not_custom, folders.blockedBy(custom.dragged(null)))
        assertNull(folders.blockedBy(prefs().dragged(null)))
    }

    // The letters' rows show exactly while the drawer has the letters.
    @Test
    fun theLettersRowsShowWhileThereAreLetters() {
        for (style in DrawerStyle.entries) for (sort in DrawerSort.entries) for (grouped in listOf(true, false)) {
            val now = prefs(DrawerLetters(grouped = grouped), sort, style)
                .withDrawer { copy(drawerScrollStyle = DrawerScrollStyle.ALPHABET) }
            val letters = style != DrawerStyle.PAGED_GRID && DrawerLetters.lettered(now)
            assertEquals(letters, row(R.string.letters_marks).shownIn(now), "$style $sort $grouped")
        }
        assertFalse(row(R.string.letters_marks).shownIn(prefs()))
    }

    // The heading rows show exactly while the drawer has headings.
    @Test
    fun theHeadingSizeShowsWhileThereAreHeadings() {
        for (style in DrawerStyle.entries) for (sort in DrawerSort.entries) for (grouped in listOf(true, false)) {
            val now = prefs(DrawerLetters(grouped = grouped), sort, style)
            assertEquals(
                DrawerLetters.headed(now), row(R.string.letter_heading_size).shownIn(now), "$style $sort $grouped"
            )
        }
    }

    @Test
    fun hidingIsForEitherScrollbarAndNeedsOne() {
        val hide = toggle(R.string.scroller_hide)

        com.jwlei.nebula.ui.DrawerScrollStyle.entries.forEach {
            assertTrue(hide.shownIn(prefs().withDrawer { copy(drawerScrollStyle = it) }), it.name)
        }
        assertFalse(hide.shownIn(prefs().withDrawer { copy(drawerFastScroller = false) }))
        assertFalse(hide.shownIn(prefs(style = DrawerStyle.PAGED_GRID)))

        hide.set(true)
        assertTrue(store.value.drawer.drawerAlphabetAutoHide)
    }

    @Test
    fun theLettersRoomIsAskedAboutOnlyWhileTheyHide() {
        val keep = toggle(R.string.letters_room)
        val hidden = prefs().withDrawer {
            copy(drawerScrollStyle = DrawerScrollStyle.ALPHABET, drawerAlphabetAutoHide = true)
        }

        assertTrue(keep.shownIn(hidden))
        assertFalse(keep.shownIn(hidden.withDrawer { copy(drawerAlphabetAutoHide = false) }))
        assertFalse(keep.shownIn(hidden.withDrawer { copy(drawerScrollStyle = DrawerScrollStyle.SCROLLBAR) }))
    }

    @Test
    fun aPickedPlaceIsTheLetters() {
        store.value = prefs()
        (row(R.string.letter_place) as SettingItem.Row).onClick()
        val choice = assertNotNull(asked)
        choice.onPick(choice.labels.indexOf("${R.string.letter_place_middle}"))
        assertEquals(prefs(DrawerLetters(place = LetterPlace.CENTER)), store.value)
    }

    @Test
    fun aFolderPlaceWritesBothPrefsAndNothingElse() {
        val letters = DrawerLetters(grouped = true, first = 3, headingSp = 22, marks = false)
        store.value = prefs(letters)

        pickPlace(R.string.folder_place_letter_first)
        assertEquals(prefs(letters.copy(foldersLead = true), foldersFirst = false), store.value)

        pickPlace(R.string.folder_place_letter_sorted)
        assertEquals(prefs(letters, foldersFirst = false), store.value)

        pickPlace(R.string.folder_place_top)
        assertEquals(prefs(letters), store.value)
    }

    @Test
    fun withNoLettersAFolderIsAboveTheAppsOrAfterThem() {
        val none = prefs(DrawerLetters(foldersLead = true), DrawerSort.MOST_USED, foldersFirst = false)
        val place = row(R.string.folder_place) as SettingItem.Row
        store.value = none

        assertEquals("${R.string.folder_place_after}", place.subtitle(none))
        assertEquals("${R.string.folder_place_top}", place.subtitle(prefs(sort = DrawerSort.MOST_USED)))
        place.onClick()
        assertEquals(
            listOf("${R.string.folder_place_top}", "${R.string.folder_place_after}"), assertNotNull(asked).labels
        )
        assertEquals(1, asked?.selected)

        // Picked again, the place at a letter is the one it was, for when
        // the list has its letters back.
        pickPlace(R.string.folder_place_after)
        assertEquals(none, store.value)
        assertEquals(
            "${R.string.folder_place_letter_first}",
            place.subtitle(DrawerLetters.with(none) { copy(grouped = true) })
        )
    }

    @Test
    fun aListWithLettersOffersEveryFolderPlace() {
        val grouped = DrawerLetters(grouped = true)

        fun offered(prefs: LauncherPrefs) = DrawerLetterSettings.placesOffered(prefs)

        assertEquals(DrawerFolderPlace.entries, offered(prefs()))
        assertEquals(DrawerFolderPlace.entries, offered(prefs(grouped, DrawerSort.MOST_USED)))
        // Its pages have no headings, so a sort by use has no letters there.
        assertEquals(
            listOf(DrawerFolderPlace.TOP, DrawerFolderPlace.LETTER_SORTED),
            offered(prefs(grouped, DrawerSort.MOST_USED, DrawerStyle.PAGED_GRID))
        )
    }

    @Test
    fun theLastStepPutsEveryAppFirst() {
        val first = slider(R.string.letter_first)

        first.set(first.max)
        assertEquals(DrawerLetters().first, DrawerLetters.of(store.value).first)
        assertEquals("${R.string.letter_first_all}", first.display(first.get(store.value)))

        first.set(4)
        assertEquals(4, DrawerLetters.of(store.value).first)
        assertEquals("4", first.display(first.get(store.value)))
    }

    @Test
    fun theSizeBarMovesThePreviewsHeadings() {
        val drawn = assertNotNull(slider(R.string.letter_heading_size).preview)(prefs(), 30)

        assertEquals(prefs(DrawerLetters(headingSp = 30)), drawn)
    }

    private val changed = DrawerLetters(
        grouped = true, first = 3, line = false, headingSp = 22, foldersLead = true, marks = false,
        place = LetterPlace.CENTER, keepRoom = true, fadeOthers = true
    )

    @Test
    fun resettingOneLetterSettingLeavesTheOthers() = runTest {
        val before = prefs(changed, foldersFirst = false)
        val after = mapOf(
            R.string.drawer_group_letters to prefs(changed.copy(grouped = false), foldersFirst = false),
            R.string.letter_heading_size to
                prefs(changed.copy(headingSp = DrawerLetters.HEADING_SP), foldersFirst = false),
            R.string.letter_first to prefs(changed.copy(first = DrawerLetters().first), foldersFirst = false),
            R.string.letter_line to prefs(changed.copy(line = true), foldersFirst = false),
            R.string.letters_marks to prefs(changed.copy(marks = true), foldersFirst = false),
            R.string.letter_place to prefs(changed.copy(place = LetterPlace.TOP), foldersFirst = false),
            R.string.letters_room to prefs(changed.copy(keepRoom = false), foldersFirst = false),
            R.string.letters_fade to prefs(changed.copy(fadeOthers = false), foldersFirst = false),
            R.string.folder_place to prefs(changed.copy(foldersLead = false))
        )
        for ((title, expected) in after) {
            store.value = before

            assertEquals(1, RowReset.toDefaults(listOf(row(title)), fresh, { store.value }, store))
            assertEquals(expected, store.value)
        }
    }

    @Test
    fun resettingThePageTakesEveryRowBackAndAnUndoPutsThemAsTheyWere() = runTest {
        val before = prefs(changed, foldersFirst = false).withDrawer { copy(drawerAlphabetAutoHide = true) }
        store.value = before
        val off = RowReset.changed(all, before, fresh)
        assertEquals(all, off)

        RowReset.toDefaults(off, fresh, { store.value }, store)
        assertEquals(prefs(), store.value)
        assertEquals(emptyList(), RowReset.changed(all, store.value, fresh))

        RowReset.run(off, before, { store.value }, store)
        assertEquals(before, store.value)
    }

    @Test
    fun eachRowIsNestedUnderTheSwitchItNeeds() {
        assertEquals(emptyList(), orphanNests(rows.order()))
        assertEquals(listOf(0, 1), rows.hiding().map { it.nestLevel })
    }

    @Test
    fun theFolderPlaceSaysNotAllOnlyWhereAllHasItsOwn() {
        val hidden = LauncherPrefs(
            drawer = DrawerPrefs(
                drawerExtras = others.copy(allTab = AllTab(folders = AllFolders.HIDDEN)).encode()
            )
        )
        val place = row(R.string.folder_place) as SettingItem.Row
        val said = { "${R.string.folder_place_not_all}" in "${place.subtitle(hidden)}" }
        assertTrue(said())
        // With no tabs the drawer is that one list, which has them all.
        tabs = false
        assertFalse(said())
    }
}
