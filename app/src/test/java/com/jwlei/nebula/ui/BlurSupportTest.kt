package com.jwlei.nebula.ui

import com.jwlei.nebula.R
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.IconGlass
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PaneGlass
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.BlurSupport.Phone
import com.jwlei.nebula.ui.settings.SheetGlassEdit
import com.jwlei.nebula.ui.theme.SurfaceId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BlurSupportTest {

    private val pixel = Phone(blursNow = false, android = true)
    private val galaxy = Phone(blursNow = false, oneUi = true)
    private val neverBlurs = Phone(blursNow = false)

    @Test
    fun `blur that is on is offered with no note`() {
        val on = BlurSupport.decide(pixel.copy(blursNow = true))
        assertEquals(BlurSupport.ON, on)
        assertTrue(on.canBlur)
        assertNull(on.note)
    }

    @Test
    fun `battery saver leaves blur offered and says why it does not show`() {
        val saving = BlurSupport.decide(pixel.copy(batterySaver = true))
        assertTrue(saving.canBlur)
        assertEquals(R.string.blur_off_battery_saver, saving.note)
    }

    @Test
    fun `the developer option leaves blur offered and is named`() {
        val off = BlurSupport.decide(pixel.copy(developerOption = true))
        assertTrue(off.canBlur)
        assertEquals(R.string.blur_off_developer_option, off.note)
    }

    @Test
    fun `off for a reason not known is still only for now`() {
        val hot = BlurSupport.decide(pixel)
        assertTrue(hot.canBlur)
        assertEquals(R.string.blur_off_for_now, hot.note)
    }

    @Test
    fun `a phone that never blurs is not offered it in battery saver either`() {
        listOf(
            neverBlurs, neverBlurs.copy(batterySaver = true), neverBlurs.copy(developerOption = true)
        ).forEach { phone ->
            val support = BlurSupport.decide(phone)
            assertEquals(BlurSupport.NEVER, support, "$phone")
            assertFalse(support.canBlur)
            assertNull(support.note)
        }
    }

    // It was saved fully frosted with no blur, and stayed so afterwards.
    @Test
    fun `folder glass switched on in battery saver starts as on any phone that blurs`() {
        val before = LauncherPrefs(
            folders = FolderPrefs(folderGlass = IconGlass.OFF, folderGlassFrost = 40, folderGlassBlur = 0)
        )
        val glass = PaneGlass.Stored(IconGlass.CLEAR, before.folders.folderGlassFrost, before.folders.folderGlassTint)
        fun switchedOn(phone: Phone): LauncherPrefs {
            val edit = SheetGlassEdit(SurfaceId.FOLDER, BlurSupport.decide(phone).canBlur)
            return LauncherPreferences.applied(before, edit.folderWrites(before, glass))
        }
        val saving = switchedOn(pixel.copy(batterySaver = true))
        assertEquals(switchedOn(pixel.copy(blursNow = true)), saving)
        assertEquals(40, saving.folders.folderGlassFrost)
        assertEquals(Pref.BG_BLUR_MAX / 2, saving.folders.folderGlassBlur)
        assertEquals(PaneGlass.FROST_MAX, switchedOn(neverBlurs).folders.folderGlassFrost)
    }

    // One UI's blur goes with its Reduce transparency, not with the switches
    // that turn off Android's.
    @Test
    fun `One UI's blur turned off does not blame battery saver`() {
        val off = BlurSupport.decide(galaxy.copy(batterySaver = true, developerOption = true))
        assertTrue(off.canBlur)
        assertEquals(R.string.blur_off_for_now, off.note)
    }
}
