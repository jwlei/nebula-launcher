package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderDirection
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.settings.FolderOpenRows
import com.supernova.launcher.ui.settings.FolderTarget
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

// F2, F3: one folder's settings over the Folders page's.
class FolderLooksTest {

    private val page = LauncherPrefs(
        folderPaddingH = 4, folderMarginV = 20, folderIconScale = 0.9f, folderLabels = true,
        folderCloseOnLaunch = true, folderShowName = true, folderScroll = FolderScroll.HORIZONTAL
    )

    @Test
    fun aFolderWithNothingOfItsOwnDrawsAsThePage() {
        assertSame(page, FolderLooks.prefs(page, null))
        assertSame(page, FolderLooks.prefs(page, FolderLook()))
    }

    @Test
    fun itsOwnValuesTakeThePagesPlaceAndTheRestFollow() {
        val own = FolderLook(paddingH = 10, iconScale = 1.3f, closeOnLaunch = false, scroll = FolderScroll.VERTICAL)
        val drawn = FolderLooks.prefs(page, own)
        assertEquals(10, drawn.folderPaddingH)
        assertEquals(1.3f, drawn.folderIconScale)
        assertEquals(false, drawn.folderCloseOnLaunch)
        assertEquals(FolderScroll.VERTICAL, drawn.folderScroll)
        // Not its own: the page's.
        assertEquals(20, drawn.folderMarginV)
        assertEquals(true, drawn.folderShowName)
    }

    @Test
    fun itsOwnLabelValuesGoOverThePagesOwnLabels() {
        val config = LabelConfig().with(LabelContext.FOLDER, LabelOverride(size = 11, shadow = true))
        val prefs = page.copy(labelConfig = config.encode())
        val drawn = FolderLooks.prefs(prefs, FolderLook(labelStyle = LabelOverride(size = 15)))
        val labels = LabelConfig.decode(drawn.labelConfig).of(LabelContext.FOLDER)
        assertEquals(15, labels.size)
        assertEquals(true, labels.shadow)
    }

    @Test
    fun aPageThatOpensStaticOpensEveryFolderThatFollows() {
        val prefs = page.copy(
            drawerExtras = DrawerExtras(
                folderPage = FolderLook(open = FolderOpen.STATIC, grow = FolderGrow.TOP, rows = 3)
            ).encode()
        )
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

    @Test
    fun aLookStoredWithTheOldBottomEdgeFollowsUnlessStatic() {
        // Stored before the edge could follow: always written, bottom.
        assertNull(FolderLook.of(FolderLook(open = FolderOpen.WINDOW, grow = FolderGrow.BOTTOM)).grow)
        assertTrue(FolderLook.of(FolderLook(grow = FolderGrow.BOTTOM)).isDefault)
        val static = FolderLook(open = FolderOpen.STATIC, grow = FolderGrow.BOTTOM)
        assertEquals(FolderGrow.BOTTOM, FolderLook.of(static).grow)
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
        assertEquals("#FF445566", StyleConfig.decode(drawn.styleConfig).styleFor(SurfaceId.FOLDER).surface.fixed)
    }

    @Test
    fun thePagesOpensAsWritesTheFolderModeOrStatic() {
        val static = FolderOpenRows.opensWrites(page, FolderOpen.STATIC)
        assertEquals(1, static.size)
        val full = FolderOpenRows.opensWrites(page, FolderOpen.FULL_SCREEN)
        assertEquals(FolderMode.IMMERSIVE, full.last().value)
        val immersive = page.copy(folderMode = FolderMode.IMMERSIVE)
        assertEquals(FolderOpen.FULL_SCREEN, FolderOpenRows.pageOpen(FolderLook(), immersive))
        assertEquals(FolderOpen.STATIC, FolderOpenRows.pageOpen(FolderLook(open = FolderOpen.STATIC), page))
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
