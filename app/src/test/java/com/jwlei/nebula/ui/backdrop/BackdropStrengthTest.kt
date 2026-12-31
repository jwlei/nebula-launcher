package com.jwlei.nebula.ui.backdrop

import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.theme.SurfaceId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Each surface's blur is read, written and stored in one place of its own:
// a pref, or its style where it has none.
class BackdropStrengthTest {

    private val inPrefs = listOf(
        SurfaceId.HOME, SurfaceId.DOCK, SurfaceId.FOLDER, SurfaceId.POPUP, SurfaceId.SEARCH_BAR,
        SurfaceId.CARDS, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.DRAWER
    )

    private fun owns(prefs: LauncherPrefs) = inPrefs.associateWith { BackdropStrength.own(prefs, it) }

    @Test
    fun aBlurKeptInAPrefIsReadFromTheOneItIsWrittenTo() {
        val before = LauncherPrefs()
        inPrefs.forEach { id ->
            val expected = owns(before) + (id to 35)
            val pref = assertNotNull(BackdropStrength.pref(id), "$id")

            assertEquals(expected, owns(BackdropStrength.with(before, id, 35)), "$id")
            assertEquals(expected, owns(LauncherPreferences.applied(before, listOf(PrefWrite(pref, 35)))), "$id")
        }
    }

    @Test
    fun theOthersKeepItInTheirStyle() {
        val before = LauncherPrefs()
        SurfaceId.entries.filter { it.blurInStyle }.forEach { id ->
            val set = BackdropStrength.with(before, id, 35)

            assertNull(BackdropStrength.pref(id), "$id")
            assertEquals(35, BackdropStrength.own(set, id), "$id")
            assertEquals(before, set.withColors { copy(styleConfig = before.colors.styleConfig) }, "$id")
        }
    }

    @Test
    fun theHomeScreensChangesWithItsOwnBlurAndItsDocks() {
        val before = LauncherPrefs()

        listOf(SurfaceId.HOME, SurfaceId.DOCK).forEach { id ->
            val set = BackdropStrength.with(before, id, 35)
            assertNotEquals(BackdropStrength.homeScreen(before), BackdropStrength.homeScreen(set), "$id")
        }
    }

    @Test
    fun settingsHasNone() {
        val before = LauncherPrefs()

        assertNull(BackdropStrength.pref(SurfaceId.SETTINGS))
        assertEquals(0, BackdropStrength.own(before, SurfaceId.SETTINGS))
        assertEquals(before, BackdropStrength.with(before, SurfaceId.SETTINGS, 35))
    }
}
