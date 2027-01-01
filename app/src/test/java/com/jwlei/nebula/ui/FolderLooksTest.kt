package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderArrangement
import com.jwlei.nebula.data.FolderDirection
import com.jwlei.nebula.data.FolderGrow
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.FolderOpen
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SwipeIcon
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.ui.settings.BorderCopy
import com.jwlei.nebula.ui.settings.FolderOpenRows
import com.jwlei.nebula.ui.settings.FolderStyleLenses
import com.jwlei.nebula.ui.settings.FolderStyleRows
import com.jwlei.nebula.ui.settings.FolderTarget
import com.jwlei.nebula.ui.theme.ColorSpec
import com.jwlei.nebula.ui.theme.MaterialOverrides
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.editedIn
import com.jwlei.nebula.ui.theme.inMode
import com.jwlei.nebula.widget.FolderWidgetSettings.HeaderAt
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

// F2, F3: one folder's settings over the Folders page's.
class FolderLooksTest {

    private val page = LauncherPrefs(
        folders = FolderPrefs(
            folderPaddingH = 4,
            folderMarginV = 20,
            folderIconScale = 0.9f,
            folderLabels = true,
            folderCloseOnLaunch = true,
            folderShowName = true,
            folderScroll = FolderScroll.HORIZONTAL
        )
    )

    @Test
    fun aFolderWithNothingOfItsOwnDrawsAsThePage() {
        assertSame(page, FolderLooks.prefs(page, null))
        assertSame(page, FolderLooks.prefs(page, FolderLook()))
    }

    @Test
    fun itsOwnValuesTakeThePagesPlaceAndTheRestFollow() {
        val own = FolderLook(paddingH = 10, iconScale = 1.3f, closeOnLaunch = false, labelAt = FolderLabelAt.RIGHT)
        val drawn = FolderLooks.prefs(page, own)
        assertEquals(10, drawn.folders.folderPaddingH)
        assertEquals(1.3f, drawn.folders.folderIconScale)
        assertEquals(false, drawn.folders.folderCloseOnLaunch)
        assertEquals(FolderLabelAt.RIGHT, drawn.folders.folderLabelAt)
        // Not its own: the page's.
        assertEquals(20, drawn.folders.folderMarginV)
        assertEquals(FolderScroll.HORIZONTAL, drawn.folders.folderScroll)
        assertEquals(true, drawn.folders.folderShowName)
    }

    @Test
    fun itsOwnLabelValuesGoOverThePagesOwnLabels() {
        val config = LabelConfig().with(LabelContext.FOLDER, LabelOverride(size = 11, shadow = true))
        val prefs = page.withLabels { copy(labelConfig = config.encode()) }
        val drawn = FolderLooks.prefs(prefs, FolderLook(labelStyle = LabelOverride(size = 15)))
        val labels = LabelConfig.decode(drawn.labels.labelConfig).of(LabelContext.FOLDER)
        assertEquals(15, labels.size)
        assertEquals(true, labels.shadow)
    }

    @Test
    fun aPageThatOpensStaticOpensEveryFolderThatFollows() {
        val prefs = page.withDrawer {
            copy(
                drawerExtras = DrawerExtras(
                    folderPage = FolderLook(open = FolderOpen.STATIC, grow = FolderGrow.TOP, rows = 3)
                ).encode()
            )
        }
        val follows = FolderLooks.opening(prefs, null)
        assertEquals(FolderOpen.STATIC, follows.open)
        assertEquals(FolderGrow.TOP, follows.growEdge)
        assertEquals(3, follows.rows)
        // One of its own keeps its own.
        val own = FolderLooks.opening(prefs, FolderLook(open = FolderOpen.WINDOW, direction = FolderDirection.UP))
        assertEquals(FolderOpen.WINDOW, own.open)
        assertEquals(FolderDirection.UP, own.direction)
        assertEquals(3, own.rows)
    }

    // Its bars' first place, Auto, over a page that sets a number.
    @Test
    fun aFolderCanHaveAutoOverThePagesColumnsAndRows() {
        val prefs = DrawerExtras.with(
            page.withFolders { copy(folderColumns = 4) }
        ) { copy(folderPage = FolderLook(rows = 3)) }
        val auto = FolderLook(columns = FolderLook.AUTO).withRows(FolderLook.AUTO)
        assertTrue(!auto.isDefault)
        assertNull(FolderLooks.opening(prefs, auto).rows)
        assertEquals(0, FolderLooks.opening(prefs, auto).columns)
        assertEquals(0, FolderLooks.prefs(prefs, auto).folders.folderColumns)
        val follows = FolderLooks.opening(prefs, FolderLook(columns = 2))
        assertEquals(2, follows.columns)
        assertEquals(3, follows.rows)
    }

    // A build that knows only numbers reads the stored rows as they are: more
    // than fit, never none.
    @Test
    fun autoRowsAreStoredAsMoreThanAnyScreenShows() {
        assertEquals(99, FolderLook().withRows(FolderLook.AUTO).rows)
        assertEquals(4, FolderLook().withRows(4).rows)
        assertNull(FolderLook(rows = 4).withRows(null).rows)
    }

    // From an older or another build's backup.
    @Test
    fun columnsAndRowsPastWhatCanBeSetAreHeldToIt() {
        for (set in 1..FolderLook.ROWS_MAX) assertEquals(set, FolderLook(rows = set).rowsSet)
        assertEquals(FolderLook.ROWS_MAX, FolderLook(rows = 20).rowsSet)
        for (none in listOf(-3, 0, 99, Int.MAX_VALUE)) assertEquals(FolderLook.AUTO, FolderLook(rows = none).rowsSet)
        assertEquals(10, FolderLooks.prefs(page, FolderLook(columns = 40)).folders.folderColumns)
        assertEquals(FolderLook.AUTO, FolderLooks.prefs(page, FolderLook(columns = -1)).folders.folderColumns)
        assertEquals(FolderLook.ROWS_MAX, FolderLooks.opening(page, FolderLook(rows = 20)).rows)
        assertNull(FolderLook().rowsSet)
        assertNull(FolderLook().columnsSet)
    }

    // The preview of one folder, its Rows shown dragged from the stored value.
    @Test
    fun aPreviewOfOneFolderHasTheRowsBeingDragged() {
        val prefs = DrawerExtras.with(page) { copy(folderPage = FolderLook(rows = 2)) }
        val stored = FolderLook(rows = 5, columns = 3)
        fun shown(look: FolderLook) = FolderStyleRows.opening(FolderStyleRows.previewed(prefs, look), stored)
        assertEquals(5, shown(stored).rows)
        assertEquals(1, shown(stored.copy(rows = 1)).rows)
        assertNull(shown(stored.withRows(FolderLook.AUTO)).rows)
        assertEquals(2, FolderStyleRows.opening(FolderStyleRows.previewed(prefs, null), null).rows)
    }

    @Test
    fun aLookStoredWithTheOldBottomEdgeFollowsUnlessItsWayHasAnEdge() {
        // Stored before the edge could follow: always written, bottom.
        assertNull(FolderLook.of(FolderLook(open = FolderOpen.WINDOW, grow = FolderGrow.BOTTOM)).grow)
        assertTrue(FolderLook.of(FolderLook(grow = FolderGrow.BOTTOM)).isDefault)
        val static = FolderLook(open = FolderOpen.STATIC, grow = FolderGrow.BOTTOM)
        assertEquals(FolderGrow.BOTTOM, FolderLook.of(static).grow)
        val immersive = FolderLook(open = FolderOpen.IMMERSIVE, grow = FolderGrow.BOTTOM)
        assertEquals("an immersive folder's own bottom", FolderGrow.BOTTOM, FolderLook.of(immersive).grow)
    }

    @Test
    fun aShapeOfItsOwnKeepsThePagesColoursAndAColourKeepsItsShape() {
        val pageStyle = SurfaceStyle(
            surface = ColorSpec(fixed = "#FF112233"), cornerRadii = List(4) { 20f }, borderWidth = 2
        )
        val radius = FolderOwnStyle.over(pageStyle, SurfaceStyle(cornerRadii = List(4) { 4f }))
        assertEquals("#FF112233", radius.surface.fixed)
        assertEquals(4f, radius.cornerRadii?.first())
        assertEquals(2, radius.borderWidth)
        val colors = FolderOwnStyle.over(pageStyle, SurfaceStyle(surface = ColorSpec(fixed = "#FF445566")))
        assertEquals("#FF445566", colors.surface.fixed)
        assertEquals(20f, colors.cornerRadii?.first())
        // No border of its own: 0 is one, none.
        assertEquals(0, FolderOwnStyle.over(pageStyle, SurfaceStyle(borderWidth = 0)).borderWidth)
    }

    @Test
    fun ownColoursAreDrawnInTheFolderStyle() {
        val own = FolderLook(style = SurfaceStyle(surface = ColorSpec(fixed = "#FF445566")))
        val drawn = FolderLooks.prefs(page, own)
        assertEquals("#FF445566", StyleConfig.decode(drawn.colors.styleConfig).styleFor(SurfaceId.FOLDER).surface.fixed)
    }

    // The Folders page's border colour picked in dark mode is kept by night
    // only (ModeColors); a folder's own colours, which have a night of their
    // own, used to take it away, drawing the faint default in its place.
    private val pageBorderByNight = StyleConfig().with(
        SurfaceId.FOLDER,
        SurfaceStyle(borderWidth = 1).editedIn(true, SurfaceStyle(borderWidth = 1, borderColor = "#26FFFFFF"))
    ).withOwn(SurfaceId.FOLDER, true)

    private fun drawnFolder(prefs: LauncherPrefs) =
        MaterialOverrides.worn(StyleConfig.decode(prefs.colors.styleConfig), SurfaceId.FOLDER)

    @Test
    fun ownColoursKeepThePagesBorderColourByDayAndByNight() {
        val prefs = page.withColors { copy(styleConfig = pageBorderByNight.encode()) }
        val ownColors = SurfaceStyle(surface = ColorSpec(fixed = "#FF445566"))
            .editedIn(true, SurfaceStyle(surface = ColorSpec(fixed = "#FF000000")))
        val drawn = drawnFolder(FolderOwnStyle.prefs(prefs, FolderLook(style = ownColors)))
        assertEquals("#26FFFFFF", drawn.inMode(true).borderColor)
        assertNull(drawn.inMode(false).borderColor)
        assertEquals("#FF000000", drawn.inMode(true).surface.fixed)
    }

    @Test
    fun withMaterialYouThePagesBorderColourPickedOverItStays() {
        val config = StyleConfig(material = true).with(SurfaceId.FOLDER, SurfaceStyle(borderWidth = 1))
            .withOwn(SurfaceId.FOLDER, true)
        val picked = MaterialOverrides.withEdited(
            config, SurfaceId.FOLDER,
            MaterialOverrides.edited(config, SurfaceId.FOLDER).copy(borderColor = "#80FF0000")
        )
        val prefs = page.withColors { copy(styleConfig = picked.encode()) }
        val own = FolderLook(style = SurfaceStyle(surface = ColorSpec(fixed = "#FF445566")))
        assertEquals("#80FF0000", drawnFolder(FolderOwnStyle.prefs(prefs, own)).borderColor)
    }

    @Test
    fun aBorderColourOfItsOwnIsDrawnInBothModesAndClearedFollowsAgain() {
        val prefs = page.withColors { copy(styleConfig = pageBorderByNight.encode()) }
        val look = FolderStyleLenses.borderColor.put(FolderLook(), "#FF00FF00")
        val drawn = drawnFolder(FolderOwnStyle.prefs(prefs, look))
        assertEquals("#FF00FF00", drawn.inMode(false).borderColor)
        assertEquals("#FF00FF00", drawn.inMode(true).borderColor)
        // Back to following: nothing of its own left.
        assertNull(FolderStyleLenses.borderColor.put(look, null).style)
    }

    @Test
    fun itsOwnBorderColourOutlivesClearingItsColoursAndWidth() {
        val look = FolderLook(style = SurfaceStyle(surface = ColorSpec(fixed = "#FF445566"), borderWidth = 2))
            .let { FolderStyleLenses.borderColor.put(it, "#FF00FF00") }
        val cleared = FolderStyleLenses.border { page }.put(FolderStyleLenses.colors.put(look, null), null)
        assertEquals(SurfaceStyle(borderColor = "#FF00FF00"), cleared.style)
    }

    @Test
    fun copyFromOffersEachBorderColourOnceWithAllItsNames() {
        val offers = BorderCopy.merged(listOf("Dock" to 1, "Folders" to 2, "App drawer" to 1))
        assertEquals(listOf(listOf("Dock", "App drawer"), listOf("Folders")), offers.map { it.names })
        assertEquals("#00000001", offers.first().value)
    }

    @Test
    fun thePagesOpensAsWritesTheFolderModeOrStatic() {
        val static = FolderOpenRows.opensWrites(page, FolderOpen.STATIC)
        assertEquals(1, static.size)
        val full = FolderOpenRows.opensWrites(page, FolderOpen.FULL_SCREEN)
        assertEquals(FolderMode.IMMERSIVE, full.last().value)
        val immersive = page.withFolders { copy(folderMode = FolderMode.IMMERSIVE) }
        assertEquals(FolderOpen.FULL_SCREEN, FolderOpenRows.pageOpen(FolderLook(), immersive))
        assertEquals(FolderOpen.STATIC, FolderOpenRows.pageOpen(FolderLook(open = FolderOpen.STATIC), page))
    }

    // Immersive full screen is kept in the page's look and sets the folder
    // mode to full screen, so what reads only the mode treats it as one.
    @Test
    fun thePagesImmersiveIsItsLookOverAFullScreenMode() {
        fun applied(prefs: LauncherPrefs, open: FolderOpen): LauncherPrefs {
            val writes = FolderOpenRows.opensWrites(prefs, open)
            return prefs
                .withDrawer { copy(drawerExtras = writes.first().value as String) }
                .withFolders {
                    copy(folderMode = writes.getOrNull(1)?.value as? FolderMode ?: prefs.folders.folderMode)
                }
        }
        val immersive = applied(page, FolderOpen.IMMERSIVE)
        assertEquals(FolderMode.IMMERSIVE, immersive.folders.folderMode)
        assertEquals(FolderOpen.IMMERSIVE, FolderOpenRows.pageOpen(FolderLooks.page(immersive), immersive))
        assertTrue(FolderLooks.opening(immersive, null).fillsScreen)
        // Back to plain full screen: the look forgets Immersive.
        val full = applied(immersive, FolderOpen.FULL_SCREEN)
        assertEquals(FolderOpen.FULL_SCREEN, FolderOpenRows.pageOpen(FolderLooks.page(full), full))
        assertTrue(!FolderLooks.opening(full, null).fillsScreen)
    }

    // Unset, an immersive folder's contents sit in the middle, as they
    // always did, and a static card grows from the foot; a set edge wins.
    @Test
    fun anImmersiveFolderGrowsFromTheMiddleUntilSet() {
        assertEquals(FolderGrow.CENTER, FolderLook(open = FolderOpen.IMMERSIVE).growEdge)
        assertEquals(FolderGrow.BOTTOM, FolderLook(open = FolderOpen.STATIC).growEdge)
        assertEquals(FolderGrow.TOP, FolderLook(open = FolderOpen.IMMERSIVE, grow = FolderGrow.TOP).growEdge)
        assertTrue(FolderLook(open = FolderOpen.IMMERSIVE).grows && !FolderLook(open = FolderOpen.WINDOW).grows)
    }

    // A swipe-to-open folder's icon: the first app until set, then the
    // page's for every folder but one with its own choice.
    @Test
    fun aSwipeToOpenFolderShowsItsFirstAppUntilSet() {
        assertEquals(SwipeIcon.FIRST_APP, FolderLooks.swipeIcon(page, null))
        val own = FolderLooks.withSwipeIcon(page, FolderLook(columns = 3), SwipeIcon.PREVIEW)
        assertEquals(FolderLook(columns = 3, swipeIcon = SwipeIcon.PREVIEW), own)
        assertEquals(SwipeIcon.PREVIEW, FolderLooks.swipeIcon(page, own))

        val previews = DrawerExtras.with(page) {
            copy(folderPage = folderPage.copy(swipeIcon = SwipeIcon.PREVIEW))
        }
        assertEquals(SwipeIcon.PREVIEW, FolderLooks.swipeIcon(previews, null))
        val first = FolderLooks.withSwipeIcon(previews, null, SwipeIcon.FIRST_APP)
        assertEquals(SwipeIcon.FIRST_APP, FolderLooks.swipeIcon(previews, first))
    }

    // Picked back to what the page says, the folder follows it again.
    @Test
    fun aSwipeIconAsThePagesIsNoChoiceOfItsOwn() {
        val own = FolderLook(swipeIcon = SwipeIcon.PREVIEW)
        assertTrue(FolderLooks.withSwipeIcon(page, own, SwipeIcon.FIRST_APP).isDefault)
    }

    private fun arrangement(prefs: LauncherPrefs, own: FolderLook?): FolderArrangement =
        FolderArrangement.of(FolderLooks.iconPrefs(prefs, own))

    // How a folder's icon arranges its apps: its own way, else the page's,
    // else the default grid.
    @Test
    fun aFoldersIconIsArrangedItsOwnWayElseAsThePages() {
        val ring = FolderArrangement(FolderPreviewStyle.RING_FIVE)
        val radial = page.withFolders { copy(folderPreviewStyle = FolderPreviewStyle.RADIAL) }
        assertEquals(FolderArrangement(FolderPreviewStyle.GRID), arrangement(page, null))
        assertEquals(FolderArrangement(FolderPreviewStyle.RADIAL), arrangement(radial, FolderLook(columns = 3)))
        assertEquals(ring, arrangement(radial, FolderLook(iconApps = ring)))
        // The prefs its window and its members are read from say the same.
        assertEquals(ring, FolderArrangement.of(FolderLooks.prefs(radial, FolderLook(iconApps = ring))))
    }

    // The page's Prioritize first icon takes every style's place, but not
    // that of a folder's own choice; one folder can have it alone.
    @Test
    fun aFoldersOwnArrangementWinsOverPrioritizeFirstIcon() {
        val first = page.withFolders { copy(folderPrioritizeFirst = true) }
        val fan = FolderArrangement(FolderPreviewStyle.FAN)
        assertEquals(FolderArrangement.FIRST_LARGER, arrangement(first, null))
        assertEquals(fan, arrangement(first, FolderLook(iconApps = fan)))
        val own = FolderLook(iconApps = FolderArrangement.FIRST_LARGER)
        assertTrue(FolderLooks.iconPrefs(page, own).folders.folderPrioritizeFirst)
    }

    // How large they are: its own size, else the page's, else 100, each held
    // to what its own arrangement has room for.
    @Test
    fun aFoldersIconDrawsItsAppsAtItsOwnSizeElseThePages() {
        val larger = DrawerExtras.with(page) { copy(folderAppSize = 120) }
        assertEquals(100, FolderAppSize.of(page, FolderLook(columns = 3)))
        assertEquals(120, FolderAppSize.of(larger, null))
        assertEquals(80, FolderAppSize.of(larger, FolderLook(iconAppSize = 80)))
        val most = FolderLook(iconAppSize = 150)
        assertEquals(150, FolderAppSize.drawn(larger, most))
        val ring = most.copy(iconApps = FolderArrangement(FolderPreviewStyle.RING_FIVE))
        assertEquals(128, FolderAppSize.drawn(larger, ring))
        assertEquals(120, FolderAppSize.drawn(larger, ring.copy(iconAppSize = null)))
    }

    // What the line under its bar says at each step of a drag.
    @Test
    fun aSizeIsHeldOnlyWhileItIsMoreThanTheArrangementHasRoomFor() {
        val ring = FolderLook(iconApps = FolderArrangement(FolderPreviewStyle.RING_FIVE))
        val held = listOf(82, 114, 128, 129, 150).map { FolderAppSize.heldAt(page, ring.copy(iconAppSize = it)) }
        assertEquals(listOf(null, null, null, 128, 128), held)
        assertEquals(null, FolderAppSize.heldAt(page, FolderLook(iconAppSize = 150)))
    }

    // The background behind them: its own choice, else the page's, else shown.
    @Test
    fun aFoldersIconHasItsBackgroundAsItSaysElseAsThePageDoes() {
        val bare = DrawerExtras.with(page) { copy(folderIconPlate = false) }
        assertTrue(FolderPlate.shown(page, null))
        assertTrue(FolderPlate.shown(page, FolderLook(columns = 3)))
        assertFalse(FolderPlate.shown(bare, FolderLook(columns = 3)))
        assertTrue(FolderPlate.shown(bare, FolderLook(iconPlate = true)))
        assertFalse(FolderPlate.shown(page, FolderLook(iconPlate = false)))
        // Hidden, it has no shape the apps would have to fit.
        assertEquals(1f, FolderIconFit.of(bare))
    }

    // Its own page's preview, which is drawn from prefs alone.
    @Test
    fun aPreviewOfOneFolderHasItsOwnSizeInItsPrefs() {
        val own = FolderLook(iconAppSize = 130, paddingH = 10)
        assertEquals(130, FolderAppSize.of(FolderStyleRows.previewed(page, own)))
        assertEquals(10, FolderStyleRows.previewed(page, own).folders.folderPaddingH)
        val bare = FolderStyleRows.previewed(page, FolderLook(iconPlate = false))
        assertFalse(FolderPlate.shown(bare, null))
        assertEquals(FolderAppSize.of(page), FolderAppSize.of(bare))
        assertSame(page, FolderStyleRows.previewed(page, null))
    }

    // All the page can show, and First app larger, each once.
    @Test
    fun aFolderIsOfferedEveryArrangement() {
        val choices = FolderArrangement.CHOICES
        assertEquals(FolderPreviewStyle.entries.size + 1, choices.toSet().size)
        assertEquals(FolderPreviewStyle.entries, choices.filterNot { it.firstLarger }.map { it.style })
    }

    @Test
    fun aLookStoredBeforeItsIconHadSettingsFollowsThePage() {
        val stored = Json.decodeFromString(FolderLook.serializer(), """{"columns":3,"swipeIcon":"PREVIEW"}""")
        assertEquals(FolderLook(columns = 3, swipeIcon = SwipeIcon.PREVIEW), stored)
        assertSame(page, FolderLooks.iconPrefs(page, stored))
        assertEquals(100, FolderAppSize.of(page, stored))
        assertTrue(FolderPlate.shown(page, stored))
    }

    // Name position: the foot until set, then the page's for every folder
    // but one with a place of its own.
    @Test
    fun aFoldersNameGoesWhereItSaysElseWhereThePageDoes() {
        assertEquals(HeaderAt.BOTTOM_START, FolderLooks.opening(page, null).nameAt)
        val prefs = DrawerExtras.with(page) { copy(folderNameAt = HeaderAt.TOP_CENTER) }
        assertEquals(HeaderAt.TOP_CENTER, FolderLooks.opening(prefs, null).nameAt)
        assertEquals(HeaderAt.TOP_CENTER, FolderLooks.opening(prefs, FolderLook(columns = 3)).nameAt)
        // The default is a place of its own too, over a page set to another.
        val own = FolderLook(nameAt = HeaderAt.BOTTOM_START)
        assertTrue(!own.isDefault)
        assertEquals(HeaderAt.BOTTOM_START, FolderLooks.opening(prefs, own).nameAt)
    }

    @Test
    fun largeTitleIsOffUntilSet() = assertFalse(DrawerExtras.of(page).folderLargeTitle)

    @Test
    fun aFolderOfItsOwnImmersiveOpensFullScreenOverAWindowPage() {
        val own = FolderLook(open = FolderOpen.IMMERSIVE)
        assertEquals(FolderMode.IMMERSIVE, own.mode(FolderMode.WINDOW))
        assertTrue(FolderLooks.opening(page, own).fillsScreen)
        assertEquals(
            FolderBehind.FULL_SCREEN_DIM, FolderBehind.dimOf(page, own.mode(page.folders.folderMode), FolderOver.HOME)
        )
    }

    @Test
    fun aFoldersPageKeyNamesItsFolder() {
        val placed = FolderTarget.fromKey(FolderTarget.Placed("f1").key())
        val group = FolderTarget.fromKey(FolderTarget.Group("g1").key())
        assertTrue(placed is FolderTarget.Placed && placed.id == "f1")
        assertTrue(group is FolderTarget.Group && group.id == "g1")
        assertNull(FolderTarget.fromKey("nonsense"))
    }
}
