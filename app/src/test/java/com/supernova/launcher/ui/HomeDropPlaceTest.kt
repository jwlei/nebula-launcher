package com.supernova.launcher.ui

import com.supernova.launcher.ui.PlateContent.Box
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// In px at 3.5 to a dp, on a screen 363.4dp wide.
class HomeDropPlaceTest {

    private val camera = box(170.6f, 0f, 192.9f, 40.3f)

    @Test
    fun thePlateFillsTheStripOfACentredCamera() {
        val plate = plate(strip(40.3f), camera)
        assertBox(box(12f, 4f, 351.4f, 36.3f), plate.box)
        assertEquals(dp(16f), plate.radius, NEAR)
        assertEquals(dp(22.1f), plate.house, NEAR)
        assertEquals(15.05f, plate.text, NEAR)
    }

    @Test
    fun aCameraInACornerLeavesThePlateWhole() {
        assertBox(box(12f, 4f, 351.4f, 36.3f), plate(strip(40.3f), box(0f, 0f, 50f, 40.3f)).box)
    }

    @Test
    fun aStatusBarsStripHasALowPlate() {
        val plate = plate(strip(28f))
        assertBox(box(12f, 4f, 351.4f, 24f), plate.box)
        assertEquals(dp(10f), plate.radius, NEAR)
        assertEquals(dp(18f), plate.house, NEAR)
        assertEquals(13f, plate.text, NEAR)
    }

    @Test
    fun theLowestPlateKeepsTheHouseInsideIt() {
        val plate = plate(strip(24f))
        assertEquals(dp(16f), plate.box.bottom - plate.box.top, NEAR)
        assertEquals(dp(14f), plate.house, NEAR)
        assertEquals(13f, plate.text, NEAR)
    }

    @Test
    fun aHighStripsHouseAndWordsStopGrowing() {
        val plate = plate(strip(90f))
        assertEquals(dp(16f), plate.radius, NEAR)
        assertEquals(dp(28f), plate.house, NEAR)
        assertEquals(17f, plate.text, NEAR)
    }

    @Test
    fun aPlateIsClearOfTheFirstRowAndOfWhatIsAbove() {
        for (height in 24..90) {
            // Under a bar that ends 100dp down, over a drawer padded so.
            val plate = plate(strip(height.toFloat(), top = 100f))
            assertEquals(dp(104f), plate.box.top, NEAR)
            assertEquals(dp(96f + height), plate.lower, NEAR)
        }
    }

    @Test
    fun noStripHasABarAndAChipsHeight() {
        val bar = edgeBar(strip(0f))
        assertBox(box(24f, 1f, 339.4f, 4f), bar.line.single())
        assertBox(box(24f, 0f, 339.4f, 24f), bar.band)
        assertEquals(dp(24f), bar.lower, NEAR)
    }

    @Test
    fun aStripTooLowForAPlateHasTheBarToo() = assertEquals(dp(24f), edgeBar(strip(23.9f)).lower, NEAR)

    @Test
    fun overASearchBarThePlateIsInTheStatusBarsStrip() {
        val plate = plate(strip(0f, top = 96f), above = 28f)
        assertBox(box(12f, 4f, 351.4f, 24f), plate.box)
        assertEquals(dp(24f), plate.lower, NEAR)
    }

    @Test
    fun overTabsThePlateIsBesideTheCamera() {
        val plate = plate(strip(0f, top = 88.3f), camera, above = 40.3f)
        assertBox(box(12f, 4f, 351.4f, 36.3f), plate.box)
        assertTrue(plate.lower < dp(40.3f))
        assertTrue(camera.meets(plate.box))
    }

    @Test
    fun overBothItIsTheSameHoweverFarDownTheListIs() {
        for (cutouts in listOf(emptyArray(), arrayOf(camera))) {
            val over = plate(strip(0f, top = 88.3f), *cutouts, above = 40.3f)
            assertEquals(over, plate(strip(0f, top = 160.3f), *cutouts, above = 40.3f))
        }
    }

    @Test
    fun theDrawersTopIsTakenBeforeThePaddingOverTheFirstRow() {
        assertEquals(dp(24f), plate(strip(30f, top = 100f), above = 28f).lower, NEAR)
        // With none there, the padding is.
        assertEquals(dp(126f), plate(strip(30f, top = 100f), above = 0f).lower, NEAR)
    }

    @Test
    fun underASearchBarOrTabsAtTheScreensTopTheBarIsAtTheListsTop() {
        val bar = edgeBar(strip(0f, top = 100f), above = 0f)
        assertBox(box(24f, 101f, 339.4f, 104f), bar.line.single())
        assertEquals(dp(124f), bar.lower, NEAR)
    }

    @Test
    fun theBarBreaksRoundACamera() {
        val (left, right) = edgeBar(strip(0f), camera).line
        assertBox(box(24f, 1f, 164.6f, 4f), left)
        assertBox(box(198.9f, 1f, 339.4f, 4f), right)
    }

    @Test
    fun aCameraAtTheBarsEndOnlyShortensIt() {
        assertBox(box(56f, 1f, 339.4f, 4f), edgeBar(strip(0f), box(0f, 0f, 50f, 20f)).line.single())
    }

    @Test
    fun aFillReachesBothEndsAtOnce() {
        val whole = box(0f, 0f, 100f, 10f)
        val from = box(20f, 0f, 40f, 10f)
        assertBox(from, HomeDropPlace.spread(from, whole, 0f))
        assertBox(box(10f, 0f, 70f, 10f), HomeDropPlace.spread(from, whole, 0.5f))
        assertBox(whole, HomeDropPlace.spread(from, whole, 1f))
    }

    // The words beside the camera on the owner's kind of phone, both ways.
    @Test
    fun theWordsLieBesideTheCameraOnThePlate() {
        val plate = plate(strip(40.3f), camera)
        val sizes = PlateContent.Sizes(plate.house * 1.36f, plate.radius, dp(6f), dp(8f))
        val start = PlateContent.place(plate.box, listOf(camera), sizes, rtl = false)
        val end = PlateContent.place(plate.box, listOf(camera), sizes, rtl = true)
        assertTrue(start.aside && end.aside)
        assertEquals(dp((18f + 162.6f) / 2), start.centre, NEAR)
        assertEquals(dp((200.9f + 345.4f) / 2), end.centre, NEAR)
    }

    // above: how far down the first thing in the drawer is.
    private fun plate(list: Box, vararg cutouts: Box, above: Float = 0f) =
        HomeDropPlace.of(strip(above), list, cutouts.toList(), DP) as HomeDropPlace.Plate

    private fun edgeBar(list: Box, vararg cutouts: Box, above: Float = 0f) =
        HomeDropPlace.of(strip(above), list, cutouts.toList(), DP) as HomeDropPlace.EdgeBar

    private fun strip(height: Float, top: Float = 0f) = box(0f, top, 363.4f, top + height)

    private fun assertBox(expected: Box, actual: Box) {
        assertEquals(expected.left, actual.left, NEAR)
        assertEquals(expected.top, actual.top, NEAR)
        assertEquals(expected.right, actual.right, NEAR)
        assertEquals(expected.bottom, actual.bottom, NEAR)
    }

    private fun box(left: Float, top: Float, right: Float, bottom: Float) =
        Box(dp(left), dp(top), dp(right), dp(bottom))

    private fun dp(value: Float) = value * DP

    private companion object {
        const val DP = 3.5f
        const val NEAR = 0.01f
    }
}
