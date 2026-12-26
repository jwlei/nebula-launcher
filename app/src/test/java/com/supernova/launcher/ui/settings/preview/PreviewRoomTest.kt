package com.supernova.launcher.ui.settings.preview

import android.util.DisplayMetrics
import com.supernova.launcher.ui.settings.PreviewKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// How tall the preview over a settings page may be.
class PreviewRoomTest {

    private fun assertRest(expectedDp: Int, screenDp: Int, density: Int, screen: String) =
        assertEquals(expectedDp * density, PreviewRoom.rest(screenDp * density, density.toFloat()), screen)

    @Test
    fun itTakesThreeTenthsOfTheScreenWithinItsLimits() {
        assertRest(200, screenDp = 780, density = 1, screen = "a tall phone")
        assertRest(200, screenDp = 780, density = 3, screen = "a tall phone, three pixels to a dp")
        assertRest(180, screenDp = 600, density = 1, screen = "a short screen")
        // Room for a row of icons.
        assertRest(108, screenDp = 360, density = 1, screen = "a phone on its side")
        assertRest(104, screenDp = 320, density = 1, screen = "a small phone on its side")
        assertRest(200, screenDp = 1280, density = 1, screen = "a tablet")
    }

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
    fun aStripShowsWhatItsPreviewAsksForAndNeverPastItsFoot() {
        // The bottom row of a dock 200 tall, its middle at 150, in a strip of 56.
        assertEquals(-122, PreviewRoom.stripShift(card = 56, middle = 150, spare = -144))
        assertEquals(-144, PreviewRoom.stripShift(card = 56, middle = 190, spare = -144))
        assertEquals(0, PreviewRoom.stripShift(card = 56, middle = 20, spare = -144))
        // Open, it fits and stays where it is.
        assertEquals(0, PreviewRoom.stripShift(card = 200, middle = 150, spare = 0))
        assertEquals(0, PreviewRoom.stripShift(card = 200, middle = 90, spare = 40))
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
