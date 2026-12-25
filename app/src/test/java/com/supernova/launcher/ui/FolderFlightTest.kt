package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Apps fly out: which apps fly, from where in the icon, and when.
class FolderFlightTest {

    private val icon = 160f

    // As FolderIconDrawable hands them over, at 100% on a plate they fit.
    private fun shown(style: FolderPreviewStyle, count: Int, firstLarger: Boolean = false): FolderFlight.Shown {
        val apps = FolderIconApps.of(style, firstLarger, count)
        val order = FolderIconApps.drawOrder(style, firstLarger, apps.size)
        return FolderFlight.Shown(order.map { IndexedValue(it, apps[it]) }, count, icon)
    }

    private fun ids(count: Int) = (1..count).map { "app$it" }

    private fun plan(style: FolderPreviewStyle, count: Int, firstLarger: Boolean = false) =
        FolderFlight.of(ids(count), shown(style, count, firstLarger)).associateBy { it.id }

    @Test
    fun aGridsAppsLeaveFromItsFourPlaces() {
        val apps = plan(FolderPreviewStyle.GRID, 4)
        val first = apps.getValue("app1")
        val last = apps.getValue("app4")
        assertEquals(setOf("app1", "app2", "app3", "app4"), apps.keys)
        assertTrue(first.x < 0 && first.y < 0)
        assertEquals(-first.x, last.x, 0.01f)
        assertEquals(-first.y, last.y, 0.01f)
        assertEquals(first.side, last.side)
        assertEquals(listOf(0, 1, 2, 3), ids(4).map { apps.getValue(it).nth })
    }

    @Test
    fun everyLayoutsAppsLeaveFromWhereItDrawsThem() {
        for (style in FolderPreviewStyle.entries) {
            val spots = FolderIconApps.of(style, false, 9)
            val apps = plan(style, 9)
            spots.take(FolderFlight.MOST).forEachIndexed { index, spot ->
                val app = apps.getValue("app${index + 1}")
                assertEquals(spot.x * icon, app.x, 0.01f, "$style $index")
                assertEquals(spot.y * icon, app.y, 0.01f, "$style $index")
                assertEquals(spot.side * icon, app.side, 0.01f, "$style $index")
            }
        }
    }

    @Test
    fun theFirstAppLeavesLargerWhereItIsDrawnLarger() {
        val apps = plan(FolderPreviewStyle.GRID, 4, firstLarger = true)
        assertTrue(apps.getValue("app1").side > apps.getValue("app2").side * 1.5f)
    }

    // As cards are held: the fan's outer apps are turned, and the last is on top.
    @Test
    fun aTurnedAppLeavesTurned() {
        val fan = FolderFlight.of(ids(3), shown(FolderPreviewStyle.FAN, 3))
        assertEquals("app3", fan.last().id)
        assertTrue(fan.first().turn < 0f && fan.last().turn > 0f)
    }

    @Test
    fun theFirstAppIsOnTopInTheOthers() {
        assertEquals("app1", FolderFlight.of(ids(3), shown(FolderPreviewStyle.STACK, 3)).last().id)
    }

    @Test
    fun pastNineTheRestOnlyFade() {
        val apps = plan(FolderPreviewStyle.GRID_NESTED, 16)
        assertEquals(ids(9).toSet(), apps.keys)
    }

    @Test
    fun noneFlyWhereTheIconShowsNoneOrOthers() {
        assertTrue(FolderFlight.of(ids(4), null).isEmpty())
        assertTrue(FolderFlight.of(emptyList(), shown(FolderPreviewStyle.GRID, 4)).isEmpty())
        assertTrue(FolderFlight.of(ids(3), shown(FolderPreviewStyle.GRID, 4)).isEmpty())
    }

    private val times = FlyTimes(::outCurve)

    @Test
    fun eachLeavesFifteenMsAfterTheOneBefore() {
        assertEquals(0f, times.app(15f, 1))
        assertTrue(times.app(16f, 1) > 0f)
        assertEquals(times.app(100f, 0), times.app(130f, 2), 0.001f)
        assertEquals(1f, times.app(255f, 1))
        assertEquals(times.app(80f, 0), times.plate(80f))
    }

    @Test
    fun theOpeningLastsUntilTheLastHasLanded() {
        assertEquals(300L, FlyTimes.openMs(1))
        assertEquals(300L, FlyTimes.openMs(4))
        assertEquals(360L, FlyTimes.openMs(9))
        (1..9).forEach { assertEquals(1f, times.app(FlyTimes.openMs(it).toFloat(), it - 1)) }
    }

    @Test
    fun whatDoesNotFlyFadesInBetween() {
        assertEquals(0f, times.rest(135f))
        assertEquals(0.5f, times.rest(202.5f), 0.001f)
        assertEquals(1f, times.rest(270f))
        assertEquals(0f, times.label(0.7f))
        assertEquals(1f, times.label(1f))
    }

    @Test
    fun theCloseTakesAllOfItBack() {
        assertEquals(1f, times.left(0f))
        assertEquals(0f, times.left(1f))
        assertEquals(0f, times.restLeft(0.2f), 0.001f)
    }
}
