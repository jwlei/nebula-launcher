package com.jwlei.nebula.modes

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.LauncherUiState
import com.jwlei.nebula.ui.LetterGroups
import com.jwlei.nebula.ui.LetterPlace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeListTest {

    private fun app(name: String, activity: String = "Main") = LaunchableApp("com.$name", activity, name)
    private fun key(name: String) = "0/com.$name/Main"

    private val apps = listOf(app("Maps"), app("Camera"), app("Mail"), app("Clock"))
    private val rows = ListRows(apps) { it.take(1) }

    private fun favorites(vararg items: ListRow) = listOf<ListRow>(ListRow.Favorites(items.toList()))

    // Smooth scrolling between letters: the mark follows the rows passing by.
    @Test
    fun everyLetterIsOneScrollAndEachRowKnowsItsLetter() {
        val all = rows.allLetters
        assertEquals(rows.letters.flatMap(rows::letter), all)
        assertEquals("C", ListRows.letterAt(all, 0))
        val second = all.indexOf(ListRow.Letter("M"))
        assertEquals("C", ListRows.letterAt(all, second - 1))
        assertEquals("M", ListRows.letterAt(all, second))
        assertEquals("M", ListRows.letterAt(all, all.lastIndex))
    }

    @Test
    fun theGridIsTheDefaultAndStoresNothing() {
        assertEquals(LauncherMode.GRID, HomeScreens.mode(LauncherPrefs()))
        assertEquals("", HomeScreens().encode())
    }

    // Desktop previews open as a grid until its button is used, and stay as it
    // was left. What an earlier version stored says nothing of it.
    @Test
    fun thePreviewsAreAGridUntilTheRowIsPicked() {
        assertEquals(false, HomeScreens.of(LauncherPrefs()).previewsInRow)
        assertEquals(false, HomeScreens.decode("""{"mode":"LIST"}""").previewsInRow)
        val row = HomeScreens.withPreviewsInRow(LauncherPrefs(), true)
        assertEquals(true, HomeScreens.of(row).previewsInRow)
        assertEquals("", HomeScreens.withPreviewsInRow(row, false).home.homeScreens)
    }

    // What was stored before the setting came opens as it was left.
    @Test
    fun thePreviewsOpenAsLeftUnlessOneIsPicked() {
        assertEquals(false, HomeScreens().previewsOpenInRow)
        assertEquals(true, HomeScreens.decode("""{"previewsInRow":true}""").previewsOpenInRow)
        val row = HomeScreens.withPreviewsInRow(LauncherPrefs(), true)
        val grid = HomeScreens.withPreviewsOpen(row, PreviewsOpen.GRID)
        assertEquals(false, HomeScreens.of(grid).previewsOpenInRow)
        assertEquals(false, HomeScreens.of(HomeScreens.withPreviewsInRow(grid, true)).previewsOpenInRow)
        assertEquals(true, HomeScreens.of(HomeScreens.withPreviewsOpen(grid, PreviewsOpen.LAST)).previewsOpenInRow)
    }

    // A pick stands whatever the overview's own buttons were last left on.
    @Test
    fun thePreviewsAlwaysOpenAsTheRowOncePicked() {
        val picked = HomeScreens.withPreviewsOpen(LauncherPrefs(), PreviewsOpen.ROW)
        assertEquals(PreviewsOpen.ROW, HomeScreens.of(picked).previewsOpen)
        assertEquals(true, HomeScreens.of(HomeScreens.withPreviewsInRow(picked, false)).previewsOpenInRow)
        assertEquals("", HomeScreens.withPreviewsOpen(picked, PreviewsOpen.LAST).home.homeScreens)
    }

    // The switch this was, turned off, opened them as the grid.
    @Test
    fun theOldSwitchTurnedOffIsTheGrid() {
        val stored = HomeScreens.decode("""{"previewsInRow":true,"previewsRemembered":false}""")
        assertEquals(PreviewsOpen.GRID, stored.previewsOpen)
        assertEquals(false, stored.previewsOpenInRow)
    }

    @Test
    fun whatIsStoredReadsBack() {
        val screens = HomeScreens(
            experimental = true, mode = LauncherMode.LIST, list =
            HomeList(
                favorites = listOf(Favorite(app = key("Maps")), Favorite(folder = "Work", apps = listOf(key("Mail")))),
                letters = LettersLook(plate = true), swipeLeft = RowSwipe.HIDE
            )
        )
        assertEquals(screens, HomeScreens.decode(screens.encode()))
    }

    // A backup from a later version, with a swipe this one doesn't know.
    @Test
    fun anUnknownValueFallsBackWithoutLosingTheRest() {
        val read = HomeScreens.decode("""{"mode":"LIST","list":{"swipeRight":"JUMP","marginSide":40}}""")
        assertEquals(LauncherMode.LIST, read.mode)
        assertEquals(HomeList(marginSide = 40), read.list)
    }

    // Work is open, and Maps before it is removed: the place Work had is the
    // next folder's now.
    @Test
    fun theOpenFolderIsFollowedAsTheFavoritesChange() {
        val maps = Favorite(app = key("Maps"))
        val work = Favorite(folder = "Work", apps = listOf(key("Mail")))
        val games = Favorite(folder = "Games", apps = listOf(key("Clock")))
        val all = listOf(maps, work, games)
        assertEquals(0, ListRows.followed(all, listOf(work, games), 1))
        assertEquals(1, ListRows.followed(listOf(work, games), all, 0))
        assertEquals(1, ListRows.followed(all, listOf(games, work), 1))
        // Edited or renamed it is the same folder; removed, it is none.
        val more = work.copy(apps = work.apps + key("Camera"))
        assertEquals(0, ListRows.followed(all, listOf(more, games), 1))
        assertEquals(1, ListRows.followed(all, listOf(maps, work.copy(folder = "Office"), games), 1))
        assertEquals(null, ListRows.followed(all, listOf(maps, games), 1))
        // Two alike: the one where it was.
        assertEquals(1, ListRows.followed(listOf(work, work), listOf(work, work), 1))
    }

    // Labs' switch off brings the grid back and forgets no choice.
    @Test
    fun aModeShowsOnlyWhileTheExperimentIsOn() {
        fun prefs(on: Boolean) =
            LauncherPrefs(
                home = HomePrefs(homeScreens = HomeScreens(experimental = on, mode = LauncherMode.INDEX).encode())
            )
        assertEquals(LauncherMode.INDEX, HomeScreens.mode(prefs(on = true)))
        assertEquals(LauncherMode.GRID, HomeScreens.mode(prefs(on = false)))
        assertEquals(LauncherMode.INDEX, HomeScreens.of(prefs(on = false)).mode)
        assertFalse(HomeScreens.onHome(prefs(on = true)).dock.dockEnabled)
        assertTrue(HomeScreens.onHome(prefs(on = false)).dock.dockEnabled)
    }

    // The list has a dock when it is given one, whatever the grid has.
    @Test
    fun theListsDockIsItsOwnSwitch() {
        fun home(dock: Boolean) = HomeScreens.onHome(
            LauncherPrefs(
                dock = DockPrefs(
                    dockEnabled = !dock
                ),
                home = HomePrefs(
                    homeScreens = HomeScreens(true, LauncherMode.LIST, HomeList(dock = dock)).encode()
                )
            )
        )
        assertTrue(home(dock = true).dock.dockEnabled)
        assertFalse(home(dock = false).dock.dockEnabled)
    }

    @Test
    fun everyAppFollowsTheFavoritesUnderItsLetter() {
        val list = HomeList(favorites = listOf(Favorite(app = key("Maps"))))
        val expected = listOf(
            ListRow.Favorites(listOf(ListRow.Fav(app("Maps")))),
            ListRow.Letter("C"), ListRow.App(app("Camera")), ListRow.App(app("Clock")),
            ListRow.Letter("M"), ListRow.App(app("Mail")), ListRow.App(app("Maps"))
        )
        assertEquals(expected, rows.home(list, openFolder = null))
        assertEquals(listOf("C", "M"), rows.letters)
    }

    @Test
    fun eachPieceCanGo() {
        val bare = HomeList(headers = false)
        assertTrue(rows.home(bare, null).all { it is ListRow.App })
        assertEquals(emptyList(), rows.home(HomeList(allApps = false), null))
    }

    @Test
    fun aLetterShowsOnlyItsApps() {
        val expected = listOf(ListRow.Letter("M"), ListRow.App(app("Mail")), ListRow.App(app("Maps")))
        assertEquals(expected, rows.letter("M"))
        assertEquals(emptyList(), rows.letter("Z"))
    }

    @Test
    fun aSwipeGoesToTheLetterBesideAndStopsAtTheEnds() {
        assertEquals("M", rows.beside("C", next = true))
        assertEquals("C", rows.beside("M", next = false))
        assertEquals(null, rows.beside("M", next = true))
        assertEquals(null, rows.beside("C", next = false))
    }

    @Test
    fun aLettersTilesShareLinesUnderIt() {
        assertEquals(listOf(0, 1, 2, 2, 3), listOf(0, 1, 2, 5, 6).map { ListRows.lines(it, columns = 4) })
        assertEquals(3, ListRows.lines(3, columns = 1))
    }

    // An open letter is set in its place again when its rows can have moved,
    // and not as a swipe makes an app a favorite.
    @Test
    fun onlyTheListsOwnLookMovesAnOpenLetter() {
        val list = HomeList(letterPlace = LetterPlace.BOTTOM)
        assertTrue(list.copy(favorites = listOf(Favorite(app = key("Maps")))).standsAs(list))
        assertFalse(list.copy(letterPlace = LetterPlace.CENTER).standsAs(list))
        assertFalse(list.copy(headingSp = list.headingSp + 1).standsAs(list))
        assertFalse(list.copy(appRows = AppRowLook(iconSize = 60)).standsAs(list))
        assertFalse(list.copy(letterScroll = LetterScroll.SMOOTH).standsAs(list))
    }

    // The pages beside it are attached too: the list took their swipes.
    @Test
    fun aPieceIsInViewOnItsOwnPageAlone() {
        val piece = LauncherItem(
            "list", ItemType.WIDGET, ContainerType.WORKSPACE, page = 1, widgetProvider = HomePiece.LIST.provider
        )
        val state = LauncherUiState(LauncherModel(items = listOf(piece), pageCount = 3))
        assertEquals(listOf(false, true, false), (0..2).map { state.copy(currentPage = it).pageHas(HomePiece.LIST) })
        assertFalse(state.copy(currentPage = 1).pageHas(HomePiece.INDEX))
    }

    // Home pressed on the first page, with a list left scrolled on the
    // second: the list goes back up unseen, and the press still does its own.
    @Test
    fun aPieceOnAnotherPageGoesBackWithoutTakingThePress() {
        val piece = LauncherItem(
            "list", ItemType.WIDGET, ContainerType.WORKSPACE, page = 1, widgetProvider = HomePiece.LIST.provider
        )
        val state = LauncherUiState(LauncherModel(items = listOf(piece), pageCount = 2))
        val seen = mutableListOf<Boolean>()
        fun press(page: Int, wasScrolled: Boolean) =
            state.copy(currentPage = page).wentBack(HomePiece.LIST, animate = true) { seen += it; wasScrolled }

        assertFalse(press(page = 0, wasScrolled = true))
        assertTrue(press(page = 1, wasScrolled = true))
        assertFalse(press(page = 1, wasScrolled = false))
        assertEquals(listOf(false, true, true), seen)
    }

    // The letters in name order, the apps under each as they are sorted, and
    // the favorites as they were put.
    @Test
    fun aLettersAppsHaveAnOrderOfTheirOwn() {
        val byUse = listOf(app("Maps"), app("Clock"), app("Mail"), app("Camera"))
        val sorted = ListRows(apps, byUse) { it.take(1) }
        val list = HomeList(favorites = listOf(Favorite(app = key("Camera")), Favorite(app = key("Maps"))))
        val expected = listOf(
            ListRow.Favorites(listOf(ListRow.Fav(app("Camera")), ListRow.Fav(app("Maps")))),
            ListRow.Letter("C"), ListRow.App(app("Clock")), ListRow.App(app("Camera")),
            ListRow.Letter("M"), ListRow.App(app("Maps")), ListRow.App(app("Mail"))
        )
        assertEquals(expected, sorted.home(list, openFolder = null))
        assertEquals(expected.drop(4), sorted.letter("M"))
        assertEquals(rows.letters, sorted.letters)
    }

    @Test
    fun onlySoManyRowsOfALettersAppsGoByItsOrder() {
        val more = apps + app("Music")
        val byUse = listOf(app("Music"), app("Maps"), app("Mail"), app("Clock"), app("Camera"))
        fun under(columns: Int) = ListRows(more, byUse, LetterGroups.First(1, columns)) { it.take(1) }
            .letter("M").mapNotNull { it.app?.label }
        assertEquals(listOf("Music", "Mail", "Maps"), under(columns = 1))
        assertEquals(listOf("Music", "Maps", "Mail"), under(columns = 2))
    }

    // Where the line goes: over the first app past them, under each letter.
    @Test
    fun theRestOfALettersAppsIsMarkedWhereItBegins() {
        val more = apps + app("Music")
        val byUse = listOf(app("Music"), app("Maps"), app("Mail"), app("Clock"), app("Camera"))
        fun lined(columns: Int, shown: ListRows.() -> List<ListRow>) =
            ListRows(more, byUse, LetterGroups.First(1, columns)) { it.take(1) }.shown()
                .mapIndexedNotNull { index, row -> index.takeIf { (row as? ListRow.App)?.startsRest == true } }
        // C, Clock, Camera, M, Music, Mail, Maps.
        assertEquals(listOf(2, 5), lined(columns = 1) { home(HomeList(), null) })
        assertEquals(listOf(2, 5), lined(columns = 1) { allLetters })
        assertEquals(listOf(2), lined(columns = 1) { letter("M") })
        // Two to a line: C has no rest, M's is Mail.
        assertEquals(listOf(6), lined(columns = 2) { home(HomeList(), null) })
        // No letters: tiles run on from C's to M's, and rows still end.
        assertEquals(emptyList(), lined(columns = 2) { home(HomeList(headers = false), null) })
        assertEquals(listOf(1, 3), lined(columns = 1) { home(HomeList(headers = false), null) })
    }

    // At the size it comes with a letter has a line's room, as it always had.
    @Test
    fun aBigLetterTakesTheRoomItNeedsOverItsApps() {
        assertEquals(54 * 4, ListRows.height(4, columns = 1, line = 54, letter = 43))
        assertEquals(54 * 4, ListRows.height(4, columns = 1, line = 54, letter = 37))
        assertEquals(88 + 54 * 3, ListRows.height(4, columns = 1, line = 54, letter = 88))
        assertEquals(88 + 54, ListRows.height(5, columns = 4, line = 54, letter = 88))
        assertEquals(0, ListRows.height(0, columns = 1, line = 54, letter = 88))
    }

    @Test
    fun theLettersOrderAndSizeAreStoredWithTheList() {
        val set = HomeScreens.withList(LauncherPrefs()) {
            copy(
                headingSp = 30, letterSort = DrawerSort.MOST_USED, letterFirst = 3, letterLine = false,
                letterPlace = LetterPlace.CENTER
            )
        }
        assertEquals(
            HomeList(
                headingSp = 30, letterSort = DrawerSort.MOST_USED, letterFirst = 3, letterLine = false,
                letterPlace = LetterPlace.CENTER
            ),
            HomeScreens.list(set)
        )
        assertEquals("", HomeScreens.withList(set) { HomeList() }.home.homeScreens)
    }

    @Test
    fun anOpenFolderShowsItsAppsUnderIt() {
        val folder = Favorite(folder = "Both", apps = listOf(key("Mail"), key("Gone"), key("Maps")))
        val list = HomeList(
            favorites = listOf(folder), allApps = false
        )
        val held = listOf(app("Mail"), app("Maps"))
        assertEquals(favorites(ListRow.Folder(0, "Both", held, open = false)), rows.home(list, null))
        assertEquals(
            favorites(ListRow.Folder(0, "Both", held, open = true), ListRow.Member(held[0]), ListRow.Member(held[1])),
            rows.home(list, openFolder = 0)
        )
    }

    @Test
    fun anAppWhoseActivityWasRenamedIsStillFound() {
        assertEquals(listOf(apps[0]), AppKeys.resolve(listOf("0/com.Maps/OldMain"), apps))
        assertEquals(emptyList(), AppKeys.resolve(listOf("10/com.Maps/Main"), apps))
    }

    @Test
    fun theFirstFavoritesAreTheDockThenTheDefaultPage() {
        fun item(name: String, container: ContainerType, rank: Int = 0, page: Int = 0, folder: String? = null) =
            LauncherItem(
                id = name, itemType = ItemType.APP, container = container, page = page, rank = rank,
                packageName = "com.$name", className = "Main", folderId = folder
            )
        val model = LauncherModel(
            items = listOf(
                item("Clock", ContainerType.WORKSPACE, page = 1), item("Elsewhere", ContainerType.WORKSPACE),
                item("Maps", ContainerType.DOCK, rank = 1), item("Mail", ContainerType.DOCK),
                LauncherItem("f", ItemType.FOLDER, ContainerType.DOCK, rank = 2, label = "Photos"),
                item("Camera", ContainerType.FOLDER, folder = "f")
            ),
            pageCount = 2, defaultPage = 1
        )
        val expected = listOf(
            Favorite(app = key("Mail")), Favorite(app = key("Maps")),
            Favorite(folder = "Photos", apps = listOf(key("Camera"))), Favorite(app = key("Clock"))
        )
        assertEquals(expected, Favorites.seed(model))
    }

    @Test
    fun pickingAppsKeepsTheOrderAndWhatWasNotOffered() {
        val hidden = Favorite(app = key("Hidden"))
        val folder = Favorite(folder = "F", apps = listOf(key("Mail")))
        val before = listOf(Favorite(app = key("Maps")), hidden, folder, Favorite(app = key("Clock")))
        val after = Favorites.picked(before, apps.map(AppKeys::of), listOf(key("Camera"), key("Clock")))
        assertEquals(listOf(hidden, folder, Favorite(app = key("Clock")), Favorite(app = key("Camera"))), after)
    }

    // A folder of hidden apps alone went when it was saved.
    @Test
    fun savingAFolderKeepsWhatWasNotOffered() {
        val offered = apps.map(AppKeys::of)
        val held = listOf(key("Clock"), key("Hidden"), key("Mail"))
        assertEquals(held, Favorites.pickedInFolder(held, offered, listOf(key("Mail"), key("Clock"))))
        assertEquals(
            listOf(key("Clock"), key("Hidden"), key("Camera")),
            Favorites.pickedInFolder(held, offered, listOf(key("Camera"), key("Clock")))
        )
        assertEquals(listOf(key("Hidden")), Favorites.pickedInFolder(held, offered, emptyList()))
    }

    // So the picker shows it ticked, and can take it out.
    @Test
    fun anAppWhoseActivityWasRenamedHasItsNewKey() {
        val held = listOf("0/com.Mail/Old", key("Gone"), key("Mail"), key("Maps"))
        assertEquals(listOf(key("Mail"), key("Gone"), key("Maps")), AppKeys.current(held, apps))
    }

    // Undo, after Remove from favorites.
    @Test
    fun aFavoriteIsPutBackWhereItWas() {
        val three = listOf("a", "b", "c").map { Favorite(app = it) }
        val left = Favorites.toggled(three, "b")
        assertEquals(three, FavoriteToggle.putBack(left, "b", 1))
        assertEquals(listOf("a", "b"), FavoriteToggle.putBack(left.take(1), "b", 2).map { it.app })
        assertEquals(three, FavoriteToggle.putBack(three, "b", 0))
    }

    @Test
    fun favoritesAreEditedInPlace() {
        val two = Favorites.toggled(Favorites.toggled(emptyList(), "a"), "b")
        assertEquals(listOf("b", "a"), Favorites.moved(two, 0, 1).map { it.app })
        assertEquals(two, Favorites.moved(two, 0, 5))
        assertEquals(listOf("b"), Favorites.toggled(two, "a").map { it.app })
        val folder = Favorites.withFolder(two, null, "F", listOf("c"))
        assertEquals("G", Favorites.withFolder(folder, 2, "G", listOf("c")).last().folder)
        assertEquals(two, Favorites.withFolder(folder, 2, "F", emptyList()))
    }
}
