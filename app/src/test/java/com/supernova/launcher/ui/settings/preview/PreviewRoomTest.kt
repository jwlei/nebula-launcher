package com.supernova.launcher.ui.settings.preview

import android.util.DisplayMetrics
import com.supernova.launcher.ui.settings.PreviewKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// How tall the preview over a settings page may be.
class PreviewRoomTest {

    private fun restDp(screenDp: Int, density: Float = 1f): Float =
        PreviewRoom.rest((screenDp * density).toInt(), density) / density

    @Test
    fun aTallPhoneGivesIt200Dp() {
        assertEquals(200f, restDp(780))
        assertEquals(200f, restDp(780, density = 3f))
    }

    @Test
    fun aShortScreenGivesItThreeTenths() = assertEquals(180f, restDp(600))

    @Test
    fun aPhoneOnItsSideStillFitsTheButtons() {
        assertEquals(108f, restDp(360))
        assertEquals(104f, restDp(320))
    }

    @Test
    fun aTabletGivesItNoMoreThanAPhone() = assertEquals(200f, restDp(1280))

    @Test
    fun enlargedItTakesUpToTwoFifthsOfTheScreen() {
        assertEquals(328, PreviewRoom.large(780, 1f))
        assertEquals(151, PreviewRoom.large(360, 1f))
        assertEquals(538, PreviewRoom.large(1280, 1f))
    }

    @Test
    fun aTapEnlargesOnlyAPreviewWithMoreToShow() {
        assertTrue(PreviewRoom.grows(tall = 200, whole = 260, large = 328, density = 1f))
        assertFalse(PreviewRoom.grows(tall = 200, whole = 208, large = 328, density = 1f))
        assertFalse(PreviewRoom.grows(tall = 138, whole = 138, large = 328, density = 1f))
        // No room for more than it has.
        assertFalse(PreviewRoom.grows(tall = 200, whole = 400, large = 200, density = 1f))
    }

    @Test
    fun aPreviewStillToBeRedrawnHasNoLimit() {
        val screen = DisplayMetrics().apply {
            heightPixels = 780
            density = 1f
        }
        assertEquals(PreviewRoom.NO_LIMIT, PreviewRoom.rest(PreviewKind.SEARCH, screen))
        assertEquals(200, PreviewRoom.rest(PreviewKind.DOCK, screen))
        assertEquals(PreviewRoom.NO_LIMIT, PreviewRoom.large(PreviewKind.SEARCH, screen))
        listOf(PreviewKind.DRAWER, PreviewKind.ICON_ROW, PreviewKind.LIST).forEach {
            assertEquals(200, PreviewRoom.rest(it, screen))
            assertEquals(328, PreviewRoom.large(it, screen))
        }
    }

    @Test
    fun theSettingsWindowKeepsItsOwnTap() {
        val screen = DisplayMetrics().apply {
            heightPixels = 780
            density = 1f
        }
        assertEquals(200, PreviewRoom.large(PreviewKind.SETTINGS, screen))
    }

    @Test
    fun aPreviewThatFitsKeepsItsSize() = assertEquals(1f, PreviewRoom.scale(200) { 200 })

    @Test
    fun oneTooTallIsDrawnSmallerToFit() = assertEquals(0.5f, PreviewRoom.scale(100) { 200 })

    // The dock, 360 wide, in a card of 344: drawn smaller than the card it
    // stands at its full width, a little taller than before.
    @Test
    fun oneThatGrowsAsItIsLaidOutWiderFitsToo() {
        val tallAt = { scale: Float -> (260 * minOf(1f, 344 / scale / 360)).toInt() }
        val scale = PreviewRoom.scale(200, tallAt)
        assertTrue(tallAt(scale) * scale <= 200.5f)
        assertTrue(scale > 0.75f)
    }
}
