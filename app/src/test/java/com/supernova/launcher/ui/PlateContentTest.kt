package com.supernova.launcher.ui

import com.supernova.launcher.ui.PlateContent.Box
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// In px at 3.5 to a dp, on a screen 363.4dp wide.
class PlateContentTest {

    private val plate = box(16f, 6f, 347.4f, 50f)
    private val centred = box(170.6f, 0f, 192.9f, 40.3f)
    private val sizes = PlateContent.Sizes(dp(HOUSE), dp(INSET), dp(ASIDE_INSET), dp(MARGIN))
    private val middle = PlateContent(dp(181.7f), dp(331.4f - 2 * INSET - HOUSE), aside = false)

    @Test
    fun withoutACutoutItIsInTheMiddle() = assertPlace(middle, place())

    @Test
    fun aCutoutAboveOrBesideThePlateChangesNothing() {
        assertPlace(middle, place(box(170.6f, 0f, 192.9f, 6f)))
        assertPlace(middle, place(box(0f, 10f, 16f, 40f)))
    }

    @Test
    fun aCentredCutoutLeavesTheStartSide() {
        // From the round end at 22dp to the margin before the camera at 162.6dp.
        assertPlace(beside(92.3f, 140.6f), place(centred))
        // From 200.9dp to the round end at 341.4dp.
        assertPlace(beside(271.15f, 140.5f), place(centred, rtl = true))
    }

    @Test
    fun aCutoutToOneSideLeavesTheWiderOne() {
        val left = box(90f, 0f, 112f, 40f)
        val right = box(250f, 0f, 272f, 40f)
        for (rtl in listOf(false, true)) {
            assertPlace(beside(230.7f, 221.4f), place(left, rtl = rtl))
            assertPlace(beside(132f, 220f), place(right, rtl = rtl))
        }
    }

    @Test
    fun aCutoutInACornerLeavesTheRest() {
        assertPlace(beside(199.7f, 283.4f), place(box(0f, 0f, 50f, 40f)))
        assertPlace(beside(162f, 280f), place(box(310f, 0f, 363.4f, 40f), rtl = true))
    }

    @Test
    fun severalCutoutsAreKeptClearOfTogether() {
        val second = box(200f, 0f, 222f, 40f)
        assertPlace(beside(92.3f, 140.6f), place(centred, second, rtl = true))
    }

    @Test
    fun aCutoutThatLeavesNoRoomIsNotMovedFrom() = assertPlace(middle, place(box(60f, 0f, 300f, 40f)))

    @Test
    fun theRoomIsNeverLessThanNothing() {
        val narrow = box(0f, 6f, 60f, 50f)
        val at = PlateContent.place(narrow, listOf(box(20f, 0f, 40f, 40f)), sizes, false)
        assertPlace(PlateContent(dp(30f), 0f, aside = false), at)
    }

    @Test
    fun wordsThatFitKeepTheirSize() {
        assertEquals(FULL, sizeOf(102f, room = 102f), 0f)
        // The phone's plate, camera and words.
        assertEquals(FULL, sizeOf(102f, room = place(centred).room / 3.5f), 0f)
    }

    @Test
    fun wordsALittleTooWideAreMadeToFit() {
        val size = sizeOf(120f, room = 102.6f)
        assertTrue(size < FULL && size > LEAST)
        assertTrue(widthAt(size, 120f) <= dp(102.6f))
        // No smaller than they need to be.
        assertTrue(widthAt(size + 0.5f, 120f) > dp(102.6f))
    }

    @Test
    fun wordsFarTooWideStopAtTheLeastSizeAndAreCut() {
        val size = sizeOf(150f, room = place(centred).room / 3.5f)
        assertEquals(LEAST, size, 0f)
        assertTrue(widthAt(size, 150f) > place(centred).room)
    }

    // wide: the words' width in dp at the full size.
    private fun sizeOf(wide: Float, room: Float) =
        PlateContent.textSize(dp(room), FULL, LEAST) { widthAt(it, wide) }

    private fun widthAt(size: Float, wide: Float) = dp(wide) * size / FULL

    // wide: the free side in dp, the house included.
    private fun beside(centre: Float, wide: Float) = PlateContent(dp(centre), dp(wide - HOUSE), aside = true)

    private fun place(vararg cutouts: Box, rtl: Boolean = false) =
        PlateContent.place(plate, cutouts.toList(), sizes, rtl)

    private fun assertPlace(expected: PlateContent, actual: PlateContent) {
        assertEquals(expected.centre, actual.centre, NEAR)
        assertEquals(expected.room, actual.room, NEAR)
        assertEquals(expected.aside, actual.aside)
    }

    private fun box(left: Float, top: Float, right: Float, bottom: Float) =
        Box(dp(left), dp(top), dp(right), dp(bottom))

    private fun dp(value: Float) = value * 3.5f

    private companion object {
        const val HOUSE = 38f
        const val INSET = 24f
        const val ASIDE_INSET = 6f
        const val MARGIN = 8f
        const val NEAR = 0.01f
        const val FULL = 17f * 3.5f
        const val LEAST = 13f * 3.5f
    }
}
