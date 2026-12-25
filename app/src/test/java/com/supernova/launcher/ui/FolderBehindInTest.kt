package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderBehindInTest {

    private val window = LauncherPrefs(folderMode = FolderMode.WINDOW)
    private val on = window.copy(folderDim = DIM, folderBehindBlur = BLUR)

    private fun set(dim: FolderBehindIn, blur: FolderBehindIn, prefs: LauncherPrefs = on) =
        DrawerExtras.with(prefs) { copy(folderDimIn = dim, folderBlurIn = blur) }

    // The shade and the blur a folder opens with, the drawer on screen or not.
    private fun behind(prefs: LauncherPrefs, drawerShown: Boolean): Pair<Int, Int> {
        val over = FolderOver.of(drawerShown)
        return FolderBehind.dimOf(prefs, FolderMode.WINDOW, over) to FolderBehind.blurOf(prefs, over)
    }

    // On a home page, in the home dock, by a gesture, from search over the
    // home screen or from a Folder widget: no drawer on screen.
    @Test
    fun overTheHomeScreenEachShowsUnlessItIsDrawerOnly() {
        for (dim in FolderBehindIn.entries) for (blur in FolderBehindIn.entries) {
            val expected = DIM.unless(dim == FolderBehindIn.DRAWER) to BLUR.unless(blur == FolderBehindIn.DRAWER)
            assertEquals("dim $dim, blur $blur", expected, behind(set(dim, blur), drawerShown = false))
        }
    }

    // In the drawer's list, grid or dock, in Search by index, or from search
    // over the drawer, a home folder too.
    @Test
    fun overTheDrawerEachShowsUnlessItIsHomeScreenOnly() {
        for (dim in FolderBehindIn.entries) for (blur in FolderBehindIn.entries) {
            val expected = DIM.unless(dim == FolderBehindIn.HOME) to BLUR.unless(blur == FolderBehindIn.HOME)
            assertEquals("dim $dim, blur $blur", expected, behind(set(dim, blur), drawerShown = true))
        }
    }

    @Test
    fun oneCanBeTheHomeScreensAndTheOtherTheDrawers() {
        val dimHome = set(dim = FolderBehindIn.HOME, blur = FolderBehindIn.DRAWER)
        assertEquals(DIM to 0, behind(dimHome, drawerShown = false))
        assertEquals(0 to BLUR, behind(dimHome, drawerShown = true))
        val blurHome = set(dim = FolderBehindIn.DRAWER, blur = FolderBehindIn.HOME)
        assertEquals(0 to BLUR, behind(blurHome, drawerShown = false))
        assertEquals(DIM to 0, behind(blurHome, drawerShown = true))
    }

    // The shade full screen has until one is set goes with the rest.
    @Test
    fun fullScreenHasNoShadeOfItsOwnWhereItIsLeftOut() {
        val full = LauncherPrefs(folderMode = FolderMode.IMMERSIVE)
        val unset = set(FolderBehindIn.DRAWER, FolderBehindIn.BOTH, full)
        assertEquals(0, FolderBehind.dimOf(unset, FolderMode.IMMERSIVE, FolderOver.HOME))
        val inDrawer = FolderBehind.dimOf(unset, FolderMode.IMMERSIVE, FolderOver.DRAWER)
        assertEquals(FolderBehind.FULL_SCREEN_DIM, inDrawer)
    }

    // The bar shows what is set, wherever that applies.
    @Test
    fun theFoldersPagesBarKeepsItsValue() {
        assertEquals(DIM, FolderBehind.dimOf(set(FolderBehindIn.DRAWER, FolderBehindIn.DRAWER)))
    }

    @Test
    fun eachIsBothUntilSetAndForANameThisBuildDoesNotKnow() {
        assertEquals(FolderBehindIn.BOTH, FolderBehindIn.ofDim(LauncherPrefs()))
        assertEquals(FolderBehindIn.BOTH, FolderBehindIn.ofBlur(LauncherPrefs()))
        assertEquals(FolderBehindIn.DRAWER, FolderBehindIn.Names.parse("drawer"))
        assertEquals(
            DrawerExtras(locked = true, folderBlurIn = FolderBehindIn.HOME),
            DrawerExtras.decode("""{"locked":true,"folderDimIn":"FEED","folderBlurIn":"HOME"}""")
        )
    }

    private fun Int.unless(left: Boolean) = if (left) 0 else this

    private companion object {
        const val DIM = 40
        const val BLUR = 60
    }
}
