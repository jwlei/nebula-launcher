package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.ui.theme.SurfaceId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsSearchIndexTest {

    private fun entry(label: String, row: SettingItem, description: String = "") = SettingsSearchIndex.Entry(
        sectionTitleRes = 1, row = row, sectionLabel = "Dock", itemLabel = label,
        haystack = "${label.lowercase()} dock", description = description
    )

    private fun toggle(visibleIf: (LauncherPrefs) -> Boolean = { true }) =
        SettingItem.Toggle(2, get = { false }, set = {}, visibleIf = visibleIf)

    @Test
    fun aRowASettingHidesIsStillFoundWithThatSetting() {
        val dockOff = SettingItem.HiddenBy(3, SettingItem.HiddenBy.Needs.ON)
        val index = SettingsSearchIndex(listOf(entry("Dock pages", toggle().hiddenWhen { dockOff })))

        val hit = index.search("pages", LauncherPrefs()).single().entry

        assertEquals(dockOff, hit.hiddenBy(LauncherPrefs()))
    }

    @Test
    fun aRowNoSettingCanBringBackIsLeftOut() {
        val index = SettingsSearchIndex(
            listOf(entry("Themed icons", toggle(visibleIf = { false })), entry("Icon pack", toggle()))
        )

        assertEquals(listOf("Icon pack"), index.search("icon", LauncherPrefs()).map { it.entry.itemLabel })
    }

    @Test
    fun aRowIsShownOnlyWhileNothingHidesIt() {
        val row = toggle()
        assertNull(row.hiddenBy(LauncherPrefs()))
        assertTrue(row.shownIn(LauncherPrefs()))

        row.hiddenWhen { SettingItem.HiddenBy(3, SettingItem.HiddenBy.Needs.OFF) }
        assertFalse(row.shownIn(LauncherPrefs()))
    }

    private val shadow = entry("Show shadow", toggle(), "A soft shade behind the status bar and the dock")
    private val shadeless = entry("Shade colour", toggle())

    @Test
    fun aWordOnlyInTheDescriptionFindsTheRow() {
        val hit = SettingsSearchIndex(listOf(shadow)).search("shade", LauncherPrefs()).single()

        assertEquals("Show shadow", hit.entry.itemLabel)
        assertTrue(hit.byDescription)
    }

    @Test
    fun titleHitsComeBeforeDescriptionHits() {
        val hits = SettingsSearchIndex(listOf(shadow, shadeless)).search("shade", LauncherPrefs())

        assertEquals(listOf("Shade colour", "Show shadow"), hits.map { it.entry.itemLabel })
        assertEquals(listOf(false, true), hits.map { it.byDescription })
    }

    @Test
    fun aTitleHitIsNotMarkedAsADescriptionHit() {
        assertFalse(SettingsSearchIndex(listOf(shadow)).search("shadow", LauncherPrefs()).single().byDescription)
    }

    @Test
    fun descriptionWordsMatchFromTheirStart() {
        val index = SettingsSearchIndex(listOf(shadow))

        assertEquals(1, index.search("stat", LauncherPrefs()).size)
        assertTrue(index.search("hade", LauncherPrefs()).isEmpty())
    }

    @Test
    fun shortAndFillerWordsDoNotMatchDescriptions() {
        val index = SettingsSearchIndex(listOf(shadow))

        assertTrue(index.search("the", LauncherPrefs()).isEmpty())
        assertTrue(index.search("be", LauncherPrefs()).isEmpty())
    }

    @Test
    fun wordsCanMixTitleAndDescription() {
        val index = SettingsSearchIndex(listOf(shadow))

        assertEquals(1, index.search("dock shade", LauncherPrefs()).size)
        assertTrue(index.search("dock lamp", LauncherPrefs()).isEmpty())
    }

    @Test
    fun theLimitKeepsTitleHits() {
        val hits = SettingsSearchIndex(listOf(shadow, shadeless)).search("shade", LauncherPrefs(), limit = 1)

        assertEquals(listOf("Shade colour"), hits.map { it.entry.itemLabel })
    }

    @Test
    fun accentsAndSharpSDoNotStopAMatch() {
        val index = SettingsSearchIndex(listOf(entry("Symbolgröße", toggle(), "Größe der Symbole auf dem Écran")))

        assertEquals(1, index.search("GROSSE", LauncherPrefs()).size)
        assertEquals(1, index.search("größe", LauncherPrefs()).size)
        assertTrue(index.search("ecran", LauncherPrefs()).single().byDescription)
    }

    // The marks of other scripts are no accents: が is not か.
    @Test
    fun marksThatAreLettersStay() {
        listOf("が" to "か", "ปี" to "ปุ", "की" to "कि").forEach { (written, other) ->
            val index = SettingsSearchIndex(listOf(entry(written, toggle())))
            assertEquals(1, index.search(written, LauncherPrefs()).size, written)
            assertEquals(0, index.search(other, LauncherPrefs()).size, other)
        }
        // Typed as a letter and its mark apart, it is the same letter.
        assertEquals("が", SettingsSearchIndex.fold("か\u3099"))
        assertEquals("ecran й".replace("й", "и"), SettingsSearchIndex.fold("Écran Й"))
    }

    private val shown = entry("画面の設定", toggle())
    private val pageOnly = SettingsSearchIndex.Entry(1, toggle(), "画面", "明るさ", "明るさ 画面")

    @Test
    fun aJapaneseRowIsFoundByItsReading() {
        val index = SettingsSearchIndex(listOf(entry("壁紙", toggle()), shown))
        listOf("がめん", "ガメン", "ｶﾞﾒﾝ", "gamen", "gamen settei", "がめん\u3000せってい", "画面 settei").forEach {
            assertEquals(listOf("画面の設定"), index.search(it, LauncherPrefs()).map { hit -> hit.entry.itemLabel }, it)
            assertNull(index.find(it, LauncherPrefs()).corrected, it)
        }
        assertFalse(index.search("gamen", LauncherPrefs()).single().byDescription)
        assertTrue(index.search("おんがく", LauncherPrefs()).isEmpty())
        assertTrue(SearchMatch.finds("settei", "変更した設定"))
    }

    @Test
    fun aReadingComesAfterEveryDirectMatch() {
        val greyed = entry("がめん", toggle().waitsOn(3) { true })
        val mentioned = entry("Shade", toggle(), "がめん の明るさ")
        val index = SettingsSearchIndex(listOf(pageOnly, shown, mentioned, greyed))
        assertEquals(
            listOf("がめん", "Shade", "画面の設定", "明るさ"),
            index.search("がめん", LauncherPrefs()).map { it.entry.itemLabel }
        )
        val ruledOut = SettingsSearchIndex(listOf(entry("画面", toggle(visibleIf = { false }))))
        assertTrue(ruledOut.search("gamen", LauncherPrefs()).isEmpty())
    }

    @Test
    fun whatWasReadIsMarked() {
        assertEquals(listOf(3..4), SearchMatch.marks("画面の設定", SearchMatch.words("settei")))
        assertEquals(listOf(0..1, 3..4), SearchMatch.marks("画面の設定", SearchMatch.words("gamen 設定")))
    }

    // Nebula: å is a letter of its own, typed whole or as a with a ring.
    @Test
    fun aWithARingIsNotAnA() {
        val index = SettingsSearchIndex(listOf(entry("Lås oppsettet", toggle()), entry("Plassering", toggle())))

        assertEquals(listOf("Lås oppsettet"), index.search("LÅS", LauncherPrefs()).map { it.entry.itemLabel })
        assertEquals(listOf("Lås oppsettet"), index.search("la\u030As", LauncherPrefs()).map { it.entry.itemLabel })
        assertEquals(listOf("Plassering"), index.search("las", LauncherPrefs()).map { it.entry.itemLabel })
        assertEquals(listOf(0..2), SearchMatch.marks("Lås oppsettet", SearchMatch.words("lås")))
    }

    // Nebula: the synonyms are in more than one language; a typo is put
    // right only to one that finds something in this one's texts.
    @Test
    fun aTypoIsNotPutRightToAnotherLanguagesWord() {
        assertNull(pages.find("vibrasjom", LauncherPrefs()).corrected)
        val norwegian = SettingsSearchIndex(listOf(on("Bevegelser", "Vibrer ved sveip ned")))
        assertEquals("vibrasjon", norwegian.find("vibrasjom", LauncherPrefs()).corrected)
    }

    // Nebula: words matched on their own, their synonyms too, and the hits
    // ranked by their title (U25, U18, C2).
    private fun on(page: String, label: String, keywords: String = "") = SettingsSearchIndex.Entry(
        sectionTitleRes = 1, row = toggle(), sectionLabel = page, itemLabel = label,
        haystack = "${label.lowercase()} ${page.lowercase()} $keywords"
    )

    private fun SettingsSearchIndex.labels(query: String) =
        search(query, LauncherPrefs()).map { "${it.entry.sectionLabel}: ${it.entry.itemLabel}" }

    private val pages = SettingsSearchIndex(
        listOf(
            on("App drawer", "Icon size"),
            on("Drawer dock", "Show drawer dock"),
            on("Dock", "Show dock"),
            on("Dock", "Dock background"),
            on("Dock", "Icon size"),
            on("Dock", "Corner radius"),
            on("Hidden and private apps", "Choose hidden apps", keywords = "hidden apps"),
            on("Hidden and private apps", "Choose private apps", keywords = "private apps"),
            on("Private apps", "Relock automatically"),
            on("Folders", "Automatically close"),
            on("Backup", "Automatic backups"),
            on("Backup", "Import backup")
        )
    )

    @Test
    fun everydayWordsFindTheSettingsWords() {
        assertEquals(listOf("Dock: Dock background"), pages.labels("transparent dock"))
        assertEquals(listOf("App drawer: Icon size", "Dock: Icon size"), pages.labels("bigger icons"))
        assertEquals(
            listOf(
                "Hidden and private apps: Choose hidden apps", "Hidden and private apps: Choose private apps",
                "Private apps: Relock automatically"
            ),
            pages.labels("hide app")
        )
        assertEquals(listOf("Backup: Automatic backups", "Backup: Import backup"), pages.labels("restore"))
    }

    @Test
    fun aPluralFindsItsSingularAndAWordBeingTypedFindsItsSynonyms() {
        assertEquals(listOf("Dock: Corner radius"), pages.labels("dock corners"))
        assertEquals(listOf("Dock: Dock background"), pages.labels("transp dock"))
    }

    // Nebula: one typo a word is put right, only when nothing is found as typed.
    private fun SettingsSearchIndex.found(query: String) = find(query, LauncherPrefs()).let { found ->
        found.corrected to found.hits.map { "${it.entry.sectionLabel}: ${it.entry.itemLabel}" }
    }

    @Test
    fun oneTypoIsPutRightAndTheResultSaysSo() {
        assertEquals("corner" to listOf("Dock: Corner radius"), pages.found("cornr"))
        assertEquals("backup" to listOf("Backup: Automatic backups", "Backup: Import backup"), pages.found("bakcup"))
        // A synonym misspelt, beside a word that is right.
        assertEquals("transparent dock" to listOf("Dock: Dock background"), pages.found("transparant dock"))
        // A word still being typed.
        assertEquals("automatic" to pages.labels("automatic"), pages.found("autonat"))
    }

    // Changed settings and Launcher style are on no page of the index: their
    // names were taken for typos ("changed" for the "change" of a row).
    @Test
    fun aRowBesideTheIndexIsFoundAndItsNamePutRight() {
        val index = SettingsSearchIndex(listOf(entry("Pages change on swipe", toggle())))
        val beside = listOf("Launcher style Grid List Index", "Changed settings")
        fun found(query: String) = index.find(query, LauncherPrefs(), beside)

        assertEquals("change", index.find("changed", LauncherPrefs()).corrected)
        assertNull(found("changed").corrected)
        assertTrue(found("changed").hits.isEmpty())
        assertEquals("changed settings", found("chagned settings").corrected)
        assertEquals("launcher style", found("launcher stile").corrected)
        // A word of theirs beside one that isn't: a typo for the row's after all.
        assertEquals("change dock", found("changed dock").corrected)
        assertEquals(1, found("changed dock").hits.size)
        // What is on neither is still nothing.
        assertNull(found("zebra").corrected)
    }

    @Test
    fun aWordThatFindsNothingAndTheFillersAreLeftOut() {
        assertEquals("dock corner" to listOf("Dock: Corner radius"), pages.found("dock corner zebra"))
        assertEquals("icon size" to pages.labels("icon size"), pages.found("change the icon size"))
        // A typo beside them is put right as well.
        assertEquals("corner" to listOf("Dock: Corner radius"), pages.found("change cornr"))
        // The switch's word stays as long as it leads somewhere.
        assertEquals("hide app" to pages.labels("hide app"), pages.found("hide app zebra"))
    }

    // Nothing left that names a thing: no search for all that can be hidden.
    @Test
    fun aSentenceAboutNothingHereFindsNothing() {
        assertEquals(null to emptyList(), pages.found("hide zebra"))
        assertEquals(null to emptyList(), pages.found("how to"))
        assertEquals(null to emptyList(), pages.found("zebra giraffe"))
    }

    @Test
    fun aRowBesideTheIndexIsFoundByASentenceToo() {
        val found = pages.find("change launcher style", LauncherPrefs(), listOf("Launcher style Grid List Index"))

        assertEquals("launcher style", found.corrected)
        assertTrue(found.hits.isEmpty())
    }

    @Test
    fun aQueryThatFindsSomethingIsLeftAsTyped() {
        assertEquals(null to pages.labels("dock"), pages.found("dock"))
        assertEquals(null to pages.labels("automat"), pages.found("automat"))
    }

    @Test
    fun twoTyposAShortWordOrAWrongFirstLetterFindNothing() {
        assertEquals(null to emptyList(), pages.found("bakcpu"))
        assertEquals(null to emptyList(), pages.found("dck"))
        assertEquals(null to emptyList(), pages.found("sock"))
        assertEquals(null to emptyList(), pages.found("zzzz"))
    }

    @Test
    fun theLettersAHitWasFoundByAreMarked() {
        assertEquals(listOf(0..3), SearchMatch.marks("Icon size", SearchMatch.words("icon")))
        assertEquals(listOf(5..8, 0..3), SearchMatch.marks("Dock icon size", SearchMatch.words("icons dock")))
        // By the settings' word for the one typed.
        assertEquals(listOf(11..17), SearchMatch.marks("Background opacity", SearchMatch.words("opaque")))
        assertEquals(emptyList(), SearchMatch.marks("Größe", SearchMatch.words("grosse")))
    }

    @Test
    fun hitsGoUnderTheirPagesInTheOrderOfTheirBestHit() {
        val index = SettingsSearchIndex(
            listOf(
                on("Folders", "Folder icon"),
                on("Dock", "Icon size"),
                on("Folders", "Icon size"),
                entry("Reshape", toggle(), "Fit the icon to the shape")
            )
        )
        val layout = SearchGroups.of(index.search("icon", LauncherPrefs()))

        assertEquals(listOf("Dock", "Folders"), layout.pages.map { it.label })
        assertEquals(listOf("Icon size", "Folder icon"), layout.pages[1].hits.map { it.entry.itemLabel })
        assertEquals(listOf("Reshape"), layout.mentions.map { it.entry.itemLabel })
    }

    @Test
    fun aPageShowsItsFirstRowsUntilOpenedUnlessOnlyOneWouldHide() {
        fun page(rows: Int) = SearchGroups.of(
            SettingsSearchIndex(List(rows) { on("Dock", "Icon $it") }).search("icon", LauncherPrefs())
        ).pages.single()

        assertEquals(SearchGroups.PAGE_ROWS, page(8).shown(open = false).size)
        assertEquals(8, page(8).shown(open = true).size)
        assertEquals(5, page(5).shown(open = false).size)
    }

    @Test
    fun theNewEverydayWordsFindTheSettingsWords() {
        val index = SettingsSearchIndex(
            listOf(on("Gestures", "Vibrate on swipe down"), on("Dock", "Border"), on("Badges", "Badge color"))
        )
        assertEquals(listOf("Gestures: Vibrate on swipe down"), index.labels("haptics"))
        assertEquals(listOf("Dock: Border"), index.labels("outline"))
        assertEquals(listOf("Badges: Badge color"), index.labels("dots"))
    }

    @Test
    fun aTitleThatStartsWithTheQueryComesFirstThenOneThatHoldsIt() {
        assertEquals(
            listOf("Backup: Automatic backups", "Folders: Automatically close", "Private apps: Relock automatically"),
            pages.labels("automatic")
        )
    }

    @Test
    fun aTitleHitComesBeforeAPageHitAndTheNamedPageBeforeAnother() {
        assertEquals(
            listOf(
                "Dock: Dock background", "Dock: Show dock", "Drawer dock: Show drawer dock",
                "Dock: Icon size", "Dock: Corner radius"
            ),
            pages.labels("dock")
        )
    }

    // #37: the Dock page itself before any row, and the Dock page's rows
    // before the drawer dock's, also where both match as well.
    @Test
    fun aLinkToAPageNamedByTheQueryComesFirstThenThatPagesRows() {
        val link = SettingItem.SectionLink(7, icon = 0, onClick = {})
        val index = SettingsSearchIndex(
            listOf(
                on("Drawer dock", "Dock background", keywords = "transparent"),
                on("Dock", "Dock background", keywords = "transparent"),
                SettingsSearchIndex.Entry(
                    sectionTitleRes = 1, row = SettingItem.SectionLink(8, icon = 0, onClick = {}),
                    sectionLabel = "App drawer", itemLabel = "Drawer dock",
                    haystack = "drawer dock app drawer"
                ),
                SettingsSearchIndex.Entry(
                    sectionTitleRes = 1, row = link, sectionLabel = "Theme", itemLabel = "Dock",
                    haystack = "dock theme"
                )
            )
        )
        assertEquals(
            listOf(
                "Theme: Dock", "Dock: Dock background", "Drawer dock: Dock background", "App drawer: Drawer dock"
            ),
            index.labels("dock")
        )
        assertEquals(
            listOf("Dock: Dock background", "Drawer dock: Dock background"),
            index.labels("transparent dock")
        )
    }

    // N2: the page itself, which a tap opens, before a link of the same words
    // and every row; a part's row on Theme after the part's own page.
    @Test
    fun aPageOfTheMainListIsAHitOfItsOwnAndLeads() {
        fun page(name: String, blurb: String) = SettingsSearchIndex.Entry(
            sectionTitleRes = 1, row = MainPages.row(name.length, 9), sectionLabel = name, itemLabel = name,
            haystack = name.lowercase(), description = blurb
        ).asPage()
        val part = SettingItem.StyleTarget(3, SurfaceId.DOCK, onClick = {})
        val index = SettingsSearchIndex(
            listOf(
                page("Dock", "Icons, background and pages"), page("App drawer", "Layout, tabs and dock"),
                SettingsSearchIndex.Entry(1, part, "Theme", "Dock", "dock theme"), on("Dock", "Dock background")
            )
        )
        val hits = index.search("dock", LauncherPrefs())

        assertEquals(listOf("Dock", "Dock background", "Dock", "App drawer"), hits.map { it.entry.itemLabel })
        assertEquals(listOf("Dock", "Dock", "Theme", "App drawer"), hits.map { it.entry.sectionLabel })
        assertEquals(listOf(true, false, false, false), hits.map { it.leads })
        assertEquals("App drawer", index.search("drawer", LauncherPrefs()).first { it.leads }.entry.itemLabel)
        assertTrue(index.search("background", LauncherPrefs()).first { it.entry.isPage }.byDescription)
    }

    // N4: by its own words or older name, a row comes before one that only
    // holds a word of the query and owes the rest to its page.
    @Test
    fun aRowFoundByItsOwnWordsComesRightAfterTheTitlesThatHoldTheQuery() {
        val index = SettingsSearchIndex(
            listOf(
                on("Home screen", "Navigation bar button color"),
                on("Gestures", "When you press Home on the home screen", keywords = "home button action"),
                on("Gestures", "The home button")
            )
        )
        assertEquals(
            listOf(
                "Gestures: The home button", "Gestures: When you press Home on the home screen",
                "Home screen: Navigation bar button color"
            ),
            index.labels("home button")
        )
    }

    // Nebula: "home button" is what people call the Gestures row, and it says so
    // among its words. Edit mode's rows have the two words apart, "button" in
    // their titles and "home" in their words, and were listed before it.
    @Test
    fun aRowWithTheQueryAsTypedAmongItsWordsComesBeforeOneWithTheWordsApart() {
        val index = SettingsSearchIndex(
            listOf(
                on("Edit mode", "Button labels", keywords = "edit home screen, toolbar"),
                on("Gestures", "When you press Home on the home screen", keywords = "home button, home key"),
                on("Gestures", "The home button")
            )
        )
        assertEquals(
            listOf(
                "Gestures: The home button", "Gestures: When you press Home on the home screen",
                "Edit mode: Button labels"
            ),
            index.labels("home button")
        )
        // As typed, small words apart: "the home button" is the same search.
        assertEquals(index.labels("home button"), index.labels("the home button"))
        // The other way round it is in neither's words: as the pages are ordered.
        assertEquals(
            listOf(
                "Gestures: The home button", "Edit mode: Button labels",
                "Gestures: When you press Home on the home screen"
            ),
            index.labels("button home")
        )
    }

    @Test
    fun aRowGreyedNowComesAfterTheOnesThatWork() {
        fun font(page: String, row: SettingItem) =
            SettingsSearchIndex.Entry(1, row, page, "Label font", "label font ${page.lowercase()}")
        val index = SettingsSearchIndex(
            listOf(
                font("Dock", toggle().waitsOn(5) { !it.dock.dockLabels }), font("Folders", toggle().blockedWhen { 6 }),
                font("Icons", toggle()), on("Dock", "Label font size of the dock")
            )
        )
        val off = index.search(
            "label font", LauncherPrefs(dock = DockPrefs(dockLabels = false))
        ).map { it.entry.sectionLabel }
        assertEquals(listOf("Icons", "Dock", "Dock", "Folders"), off)
        val on = index.search(
            "label font", LauncherPrefs(dock = DockPrefs(dockLabels = true))
        ).map { it.entry.sectionLabel }
        assertEquals(listOf("Dock", "Icons", "Dock", "Folders"), on)
    }

    @Test
    fun aPageLinkedFromTwoPagesIsOneHit() {
        val link = SettingItem.SectionLink(6, icon = 0, onClick = {})
        fun linkOn(page: String) = SettingsSearchIndex.Entry(
            sectionTitleRes = 1, row = link, sectionLabel = page, itemLabel = "Search by index",
            haystack = "search by index ${page.lowercase()}"
        )
        val index = SettingsSearchIndex(listOf(linkOn("App drawer"), linkOn("Search")))

        assertEquals(listOf("App drawer: Search by index"), index.labels("index"))
    }

    @Test
    fun aLabelOfItsOwnIsFoundByItsWords() {
        assertTrue(SearchMatch.finds("changed", "Changed settings"))
        assertTrue(SearchMatch.finds("CHANGED sett", "Changed settings"))
        assertFalse(SearchMatch.finds("changed dock", "Changed settings"))
        assertFalse(SearchMatch.finds(" ", "Changed settings"))
    }

    // Nebula: the Changed settings list, what a search with nothing typed shows.
    @Test
    fun theChangedListHoldsEachRowOffItsDefaultOnce() {
        val labels = SettingItem.Toggle(4, get = { it.labels.showLabels }, set = {})
        val count = SettingItem.Slider(5, min = 3, max = 8, get = { it.dock.dockCount }, set = {}, display = { "$it" })
        // Labels found by two names is two entries of one row.
        val index = SettingsSearchIndex(
            listOf(entry("Labels", labels), entry("Names", labels), entry("Dock icons", count))
        )
        val now = LauncherPrefs().withLabels { copy(showLabels = !LauncherPrefs().labels.showLabels) }

        assertEquals(listOf("Labels"), index.changed(now, LauncherPrefs()).map { it.entry.itemLabel })
        assertEquals(emptyList(), index.changed(LauncherPrefs(), LauncherPrefs()))
    }

    // The list shows the pages alone: a row with a description, or one that
    // a search would lead with, has to be under its page too.
    @Test
    fun everyChangedRowIsUnderItsPageInTheSettingsOrder() {
        fun changedOn(page: Int, label: String) = SettingsSearchIndex.Entry(
            sectionTitleRes = page, row = SettingItem.Toggle(9, get = { it.labels.showLabels }, set = {}),
            sectionLabel = "Page $page", itemLabel = label, haystack = label.lowercase(), description = "Says more"
        )
        val index = SettingsSearchIndex(
            listOf(changedOn(2, "Zoom"), changedOn(2, "Labels"), changedOn(1, "Page 1"), changedOn(3, "Names"))
        )
        val now = LauncherPrefs().withLabels { copy(showLabels = !LauncherPrefs().labels.showLabels) }
        val layout = SearchGroups.of(index.changed(now, LauncherPrefs()))

        assertEquals(
            listOf(2 to listOf("Zoom", "Labels"), 1 to listOf("Page 1"), 3 to listOf("Names")),
            layout.pages.map { page -> page.titleRes to page.hits.map { it.entry.itemLabel } }
        )
    }
}
