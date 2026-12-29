package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.IconPrefs
import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.ThemedIconLook
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.modes.Favorite
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DockPill
import com.jwlei.nebula.ui.FolderBehindEffect
import com.jwlei.nebula.ui.FolderOver
import com.jwlei.nebula.ui.SearchBarConfig
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A theme is a look and nothing else: worn, it brings every colour it was
// saved with and leaves the rest of the phone's settings alone.
class ThemeFilesTest {

    private val red = ColorSpec(fixed = "#FF800000")

    private fun worn(prefs: LauncherPrefs, theme: ThemeFile) =
        LauncherPreferences.applied(prefs, ThemeFiles.writes(prefs, theme))

    private fun styled(prefs: LauncherPrefs = LauncherPrefs()): LauncherPrefs {
        val preset = ColorPreset.entries.first { it.theme != null }
        val look = LauncherPreferences.applied(prefs, ColorPresets.writes(prefs, preset))
        val config = StyleConfig.decode(look.colors.styleConfig)
            .with(SurfaceId.DOCK, SurfaceStyle(surface = red, alpha = 0.4f, borderWidth = 2))
        val listed = HomeScreens.withList(look.withColors { copy(styleConfig = config.encode()) }) {
            copy(letters = letters.copy(color = "#FF112233"))
        }
        return listed
            .withLabels { copy(labelColor = "#FF445566") }
            .withDock { copy(dockBgOpacity = 0.55f, dockBgStyle = DockBgStyle.ROUNDED) }
    }

    @Test
    fun aSavedLookIsWornAgainAsItWas() {
        val look = styled()
        val theme = ThemeFiles.of(look, "  Dusk  ")
        assertEquals("Dusk", theme.name)

        val again = worn(LauncherPrefs(), ThemeFiles.decode(ThemeFiles.encode(theme))!!)
        assertEquals(look, again)
        assertTrue(ThemeFiles.sameLook(theme, ThemeFiles.of(again, "Another name")))
    }

    // With and without the theme's corners, which are written to the same
    // place. A theme from before the drawer had a blur of its own says one for
    // both, whatever the phone's drawer has.
    @Test
    fun aThemeCarriesTheBlurBehindAFolderForEachPlace() {
        fun blurs(prefs: LauncherPrefs) = FolderOver.entries.map { FolderBehindEffect.BLUR.shown(prefs, it) }
        val home = LauncherPrefs(folders = FolderPrefs(folderBehindBlur = 30))
        val both = ThemeFiles.of(home, "Both")
        val apart = ThemeFiles.of(FolderBehindEffect.BLUR.set(home, FolderOver.DRAWER, 70), "Apart")
        assertFalse(ThemeFiles.sameLook(both, apart))

        val mine = FolderBehindEffect.BLUR.set(LauncherPrefs(), FolderOver.DRAWER, 10)
        val saved = ThemeFiles.decode(ThemeFiles.encode(apart))!!
        for (theme in listOf(saved, saved.copy(corners = null))) assertEquals(listOf(30, 70), blurs(worn(mine, theme)))
        for (theme in listOf(both, both.copy(corners = null))) assertEquals(listOf(30, 30), blurs(worn(mine, theme)))
        val none = both.copy(corners = null, prefs = emptyMap())
        assertEquals(listOf(0, 10), blurs(worn(mine, none)))
    }

    // The layout, the grid, spacing and whatever names an app stay.
    @Test
    fun wearingAThemeLeavesEverythingButTheLook() {
        val spaced = StyleConfig(spacing = mapOf(SurfaceId.DOCK to Spacing(marginSide = 12)))
        val mine = HomeScreens.withList(
            LauncherPrefs(
                home = HomePrefs(gridCols = 7, gridRows = 4), icons = IconPrefs(iconPack = "com.pack"),
                colors = ColorPrefs(styleConfig = spaced.encode())
            )
        ) { copy(favorites = listOf(Favorite(app = "com.bank/Main")), marginSide = 30) }

        val theme = ThemeFiles.of(styled(), "Dusk")
        val after = worn(mine, theme)

        assertEquals(listOf(7, 4, "com.pack"), listOf(after.home.gridCols, after.home.gridRows, after.icons.iconPack))
        assertEquals(spaced.spacing, StyleConfig.decode(after.colors.styleConfig).spacing)
        val list = HomeScreens.list(after)
        assertEquals(listOf(Favorite(app = "com.bank/Main")), list.favorites)
        assertEquals(30, list.marginSide)
        assertEquals("#FF112233", list.letters.color)
        assertEquals("#FF445566", after.labels.labelColor)
        assertEquals(
            SearchBarConfig.decode(mine.search.searchBarConfig).desktop.placement,
            SearchBarConfig.decode(after.search.searchBarConfig).desktop.placement
        )
    }

    // Corners are the look's: the docks' and the bars', and whether the
    // drawer's dock has a background, go with a theme.
    @Test
    fun aThemeCarriesTheCorners() {
        val bars = SearchBarConfig.decode(LauncherPrefs().search.searchBarConfig)
        val dock = DrawerExtras().dock.copy(radiusDp = 6, background = false)
        val shaped = styled()
            .withDock { copy(dockBgPill = false, dockBgRadius = 9) }
            .withSearch {
                copy(
                    searchBarConfig = bars.copy(
                        desktop = bars.desktop.copy(radius = 4), drawer = bars.drawer.copy(radius = 10)
                    ).encode()
                )
            }
            .withDrawer { copy(drawerExtras = DrawerExtras(dock = dock).encode()) }
        val theme = ThemeFiles.decode(ThemeFiles.encode(ThemeFiles.of(shaped, "Square")))!!

        val after = worn(LauncherPrefs(), theme)
        assertEquals(9, DockPill.cornerDp(after))
        val worn = SearchBarConfig.decode(after.search.searchBarConfig)
        assertEquals(listOf(4, 10), listOf(worn.desktop.radius, worn.drawer.radius))
        val drawerDock = DrawerExtras.of(after).dock
        assertEquals(listOf(6, false), listOf(drawerDock.radiusDp, drawerDock.background))
        // The drawer dock's apps are the phone's.
        val mine = DrawerExtras(dock = DrawerDock(entries = mapOf(DrawerDock.SHARED to listOf("com.bank"))))
        val kept = worn(LauncherPrefs(drawer = DrawerPrefs(drawerExtras = mine.encode())), theme)
        assertEquals(mine.dock.entries, DrawerExtras.of(kept).dock.entries)
    }

    // Round bottom corners are the dock's shape, so a theme's: at any
    // radius, and square ones under a dock at Full.
    @Test
    fun aThemeCarriesTheDocksBottomCorners() {
        val round = DockPill.withRadius(styled().withDock { copy(dockBgPill = true) }, 18)
        val square = styled().withDock { copy(dockBgPill = false, dockBgRadius = DockPill.FULL_DP) }
        for (shaped in listOf(round, square)) {
            val theme = ThemeFiles.decode(ThemeFiles.encode(ThemeFiles.of(shaped, "Shape")))!!
            // Over a phone with the other kind's radius set.
            val mine = DockPill.withRadius(
                LauncherPrefs(dock = DockPrefs(dockBgPill = !shaped.dock.dockBgPill, dockBgRadius = 5)), 7
            )
            val after = worn(mine, theme)
            assertEquals(shaped.dock.dockBgPill, after.dock.dockBgPill)
            assertEquals(DockPill.cornerDp(shaped), DockPill.cornerDp(after))
        }
    }

    // A file from before they were a setting says only the radius: Full was
    // the pill, round all the way, and anything less square at the bottom
    // edge. It reads as it did, and a look that keeps to that writes none.
    @Test
    fun aFileWithoutBottomCornersReadsAsItDid() {
        fun file(dock: Int) = """{"nebulaTheme":1,"name":"Old","corners":{"dock":$dock}}"""
        val pill = worn(LauncherPrefs(dock = DockPrefs(dockBgRadius = 9)), ThemeFiles.decode(file(DockPill.FULL_DP))!!)
        assertTrue(pill.dock.dockBgPill)
        assertEquals(DockPill.FULL_DP, DockPill.cornerDp(pill))
        val less = worn(LauncherPrefs(dock = DockPrefs(dockBgPill = true)), ThemeFiles.decode(file(12))!!)
        assertFalse(less.dock.dockBgPill)
        assertEquals(12, DockPill.cornerDp(less))

        for (kept in listOf(styled().withDock { copy(dockBgPill = false, dockBgRadius = 12) }, styled().withDock {
            copy(dockBgPill = true)
        })) {
            assertFalse(ThemeFiles.encode(ThemeFiles.of(kept, "Kept")).contains("dockRoundBottom"))
        }
    }

    // A file from before corners were a theme's leaves the phone's.
    @Test
    fun aFileWithoutCornersLeavesThem() {
        val mine = LauncherPrefs(dock = DockPrefs(dockBgPill = false, dockBgRadius = 3))
        val theme = ThemeFiles.of(styled(), "Old").copy(corners = null)
        assertEquals(3, DockPill.cornerDp(worn(mine, theme)))
    }

    // A file holds no app, no layout and no spacing: it can be handed on.
    @Test
    fun aThemeFileHoldsOnlyTheLook() {
        val mine = HomeScreens.withList(styled(LauncherPrefs(icons = IconPrefs(iconPack = "com.pack")))) {
            copy(favorites = listOf(Favorite(app = "com.bank/Main")))
        }
        val file = ThemeFiles.encode(ThemeFiles.of(mine, "Dusk"))

        assertFalse(file.contains("com.bank"))
        assertFalse(file.contains("com.pack"))
        assertFalse(file.contains("spacing"))
        assertTrue(ThemeFiles.specs.none { it == Pref.styleConfig || it == Pref.homeScreens })
        assertTrue(Pref.labelColor in ThemeFiles.specs && Pref.dockBgStyle in ThemeFiles.specs)
    }

    @Test
    fun whatIsNotAThemeIsNotRead() {
        assertNull(ThemeFiles.decode("not json"))
        assertNull(ThemeFiles.decode("{}"))
        assertNull(ThemeFiles.decode("""{"version":2,"model":{},"prefs":{}}"""))
        assertNull(ThemeFiles.decode("""{"nebulaTheme":${ThemeFiles.FORMAT + 1},"name":"Later"}"""))
        assertEquals("Dusk", ThemeFiles.decode("""{"nebulaTheme":1,"name":" Dusk ","unknown":true}""")!!.name)
    }

    // A value of the wrong type, a choice that doesn't exist, a setting a
    // theme has no business with: each is left as the phone has it.
    @Test
    fun aFilesBadValuesAreLeftOut() {
        val mine = LauncherPrefs(
            home = HomePrefs(gridCols = 7), labels = LabelPrefs(labelColor = "#FF445566"),
            dock = DockPrefs(dockBgOpacity = 0.55f)
        )
        val theme = ThemeFile(
            nebulaTheme = 1,
            prefs = mapOf(
                "gridCols" to JsonPrimitive(2),
                "labelColor" to JsonPrimitive(12),
                "dockBgOpacity" to JsonPrimitive("many"),
                "dockBgStyle" to JsonPrimitive("NO_SUCH_STYLE"),
                "badgeColor" to JsonPrimitive("x".repeat(500))
            )
        )
        val after = worn(mine, theme)

        assertEquals(7, after.home.gridCols)
        assertEquals("#FF445566", after.labels.labelColor)
        assertEquals(0.55f, after.dock.dockBgOpacity)
        assertEquals(mine.dock.dockBgStyle, after.dock.dockBgStyle)
        assertEquals(mine.badge.badgeColor, after.badge.badgeColor)
    }

    @Test
    fun aBackupsThemesGetAFilesChecksAndAreCapped() {
        val long = "x".repeat(ThemeFiles.FILE_MAX_CHARS)
        val themes = listOf(
            ThemeFile(nebulaTheme = 1, name = "  ${"n".repeat(ThemeFiles.NAME_MAX + 5)}  "),
            ThemeFile(nebulaTheme = 1, name = "Huge", prefs = mapOf("labelColor" to JsonPrimitive(long))),
            ThemeFile(nebulaTheme = ThemeFiles.FORMAT + 1, name = "Newer")
        ) + List(ThemeFiles.RESTORE_MAX + 5) { ThemeFile(nebulaTheme = 1, name = "T$it") }
        val kept = ThemeFiles.restorable(themes)
        assertEquals(ThemeFiles.RESTORE_MAX, kept.size)
        assertEquals("n".repeat(ThemeFiles.NAME_MAX), kept.first().name)
        assertTrue(kept.none { it.name == "Huge" || it.name == "Newer" })
    }

    // The marked letter and the search button are the list's colours too: a
    // theme that left them out could not be told from one that changed them.
    @Test
    fun aThemeCarriesEveryColourTheListHas() {
        val colours = ListColors(
            "#FF000001", "#FF000002", "#FF000003", "#FF000004", "#FF000005", "#FF000006", "#FF000007", "#FF000008"
        )
        val look = HomeScreens.withList(LauncherPrefs()) { colours.on(this) }
        assertEquals(colours, ListColors.of(HomeScreens.list(look)))

        val theme = ThemeFiles.decode(ThemeFiles.encode(ThemeFiles.of(look, "Marked")))!!
        assertEquals(colours, theme.list)
        assertEquals(colours, ListColors.of(HomeScreens.list(worn(LauncherPrefs(), theme))))
    }

    // The themed icons' colours are the look's, the plate under them the
    // phone's; a file from before they were a theme's has the theme's own.
    @Test
    fun aThemeCarriesTheThemedIconsColours() {
        val red = ThemedIconLook(ThemedIconLook.Source.OWN, seed = "#800000")
        val look = LauncherPrefs(icons = IconPrefs(themedIconLook = red.encode()))
        val theme = ThemeFiles.decode(ThemeFiles.encode(ThemeFiles.of(look, "Red")))!!
        val bare = LauncherPrefs(icons = IconPrefs(themedIconLook = ThemedIconLook(plate = false).encode()))
        assertEquals(red.copy(plate = false), ThemedIconLook.of(worn(bare, theme)))

        val old = ThemeFiles.decode("""{"nebulaTheme":1,"name":"Old"}""")!!
        assertEquals(ThemedIconLook(), ThemedIconLook.of(worn(look, old)))
        assertEquals(old, ThemeFiles.of(LauncherPrefs(), "Old").copy(prefs = emptyMap(), corners = null))
    }

    // What a colour reset clears is what a theme carries: one list of them.
    @Test
    fun aColourResetClearsEveryColourAThemeCarriesForTheList() {
        val all = ListColors("#1", "#2", "#3", "#4", "#5", "#6", "#7", "#8")
        val look = HomeScreens.withList(LauncherPrefs()) { all.on(this).copy(marginSide = 30) }
        val reset = HomeScreens.list(LauncherPreferences.applied(look, ColorReset.writes(look)))

        assertEquals(ListColors(), ListColors.of(reset))
        assertEquals(30, reset.marginSide)
    }

    // A file saved before the list's three later colours reads as it did.
    @Test
    fun anOlderThemeWithoutTheLaterListColoursStillReads() {
        val raw = """{"nebulaTheme":1,"name":"Old","list":{"letters":"#FF112233"}}"""
        assertEquals(ListColors(letters = "#FF112233"), ThemeFiles.decode(raw)!!.list)
    }
}
