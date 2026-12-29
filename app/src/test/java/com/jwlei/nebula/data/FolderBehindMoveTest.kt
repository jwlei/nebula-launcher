package com.jwlei.nebula.data

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jwlei.nebula.ui.FolderBehind
import com.jwlei.nebula.ui.FolderBehindEffect
import com.jwlei.nebula.ui.FolderBehindParts
import com.jwlei.nebula.ui.FolderMode
import com.jwlei.nebula.ui.FolderOver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A setup or a backup of the test builds that had one amount for both places,
// a mark for off and a choice of the place.
class FolderBehindMoveTest {

    private fun old(extras: String, dim: Int = DIM, mode: FolderMode = FolderMode.WINDOW) =
        LauncherPrefs(
            folders = FolderPrefs(folderMode = mode, folderDim = dim, folderBehindBlur = BLUR),
            drawer = DrawerPrefs(drawerExtras = extras)
        )

    private fun carried(extras: String) = FolderBehindMove.carried(old(extras))

    // Home darken, home blur, drawer darken, drawer blur.
    private fun drawn(prefs: LauncherPrefs) = FolderOver.entries.flatMap {
        listOf(FolderBehind.dimOf(prefs, prefs.folders.folderMode, it), FolderBehind.blurOf(prefs, it))
    }

    @Test
    fun aPlaceTheChoiceLeftOutHasNone() {
        assertEquals(listOf(DIM, BLUR, 0, BLUR), drawn(carried("""{"folderDimIn":"HOME"}""")))
        assertEquals(listOf(0, BLUR, DIM, BLUR), drawn(carried("""{"folderDimIn":"DRAWER"}""")))
        val each = carried("""{"folderDimIn":"DRAWER","folderBlurIn":"HOME"}""")
        assertEquals(listOf(0, BLUR, DIM, 0), drawn(each))
        // Both, or a name nobody knows, leaves neither out.
        assertEquals(listOf(DIM, BLUR, DIM, BLUR), drawn(carried("""{"folderDimIn":"BOTH","folderBlurIn":"FEED"}""")))
    }

    @Test
    fun aMarkIsNoneOverTheAmountItHad() {
        val off = carried("""{"folderDimOff":true}""")
        assertEquals(listOf(0, BLUR, 0, BLUR), drawn(off))
        assertEquals(listOf(DIM, BLUR, DIM, BLUR), drawn(FolderBehindParts.DARKEN_AND_BLUR.picked(off)))
        // Off, for one place only: on again, it is there alone.
        val one = carried("""{"folderBlurOff":true,"folderBlurIn":"DRAWER"}""")
        assertEquals(listOf(DIM, 0, DIM, 0), drawn(one))
        assertEquals(listOf(DIM, 0, DIM, BLUR), drawn(FolderBehindParts.DARKEN_AND_BLUR.picked(one)))
    }

    // A full-screen folder's own shade, never set.
    @Test
    fun anUnsetShadeStaysUnsetWhereItWasOn() {
        fun unset(extras: String) =
            FolderBehindMove.carried(old(extras, FolderBehind.DIM_AUTO, FolderMode.IMMERSIVE))
        val drawer = unset("""{"folderDimIn":"DRAWER"}""")
        assertEquals(listOf(0, BLUR, FolderBehind.FULL_SCREEN_DIM, BLUR), drawn(drawer))
        assertEquals(FolderBehind.DIM_AUTO, FolderBehindEffect.DARKEN.read(drawer).drawer.now)
        val off = FolderBehindParts.DARKEN_AND_BLUR.picked(unset("""{"folderDimOff":true}"""))
        assertEquals(FolderBehind.DIM_AUTO, off.folders.folderDim)
    }

    @Test
    fun theStoreIsCarriedOnceAndKeepsTheRest() = runBlocking {
        val key = stringPreferencesKey("drawer_extras")
        val before = mutablePreferencesOf().also {
            LauncherPreferences.writeAll(it, old("""{"locked":true,"folderDimOff":true,"folderBlurIn":"HOME"}"""))
        }
        assertTrue(FolderBehindMove.Migration.shouldMigrate(before))
        val after = FolderBehindMove.Migration.migrate(before)
        val prefs = LauncherPreferences.decode(after)
        assertEquals(listOf(0, BLUR, 0, 0), drawn(prefs))
        assertTrue(DrawerExtras.of(prefs).locked)
        assertFalse(FolderBehindMove.Migration.shouldMigrate(after))
        // One of the public release, or with nothing there, is left alone.
        assertFalse(FolderBehindMove.Migration.shouldMigrate(mutablePreferencesOf()))
        assertFalse(FolderBehindMove.Migration.shouldMigrate(mutablePreferencesOf(key to """{"locked":true}""")))
    }

    @Test
    fun whatHasNoneOfThemIsLeftAsItIs() {
        for (extras in listOf("", """{"locked":true}""", "not json", """["folderDimOff"]""")) {
            assertEquals(old(extras), FolderBehindMove.carried(old(extras)))
        }
    }

    private companion object {
        const val DIM = 40
        const val BLUR = 60
    }
}
