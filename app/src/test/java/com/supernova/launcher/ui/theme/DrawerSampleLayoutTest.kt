package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The drawer's small picture (Same look as) is drawn by hand at one height,
// on tiles whose width follows the screen: its parts must stay in order,
// apart, and inside the picture on a narrow phone and a wide one.
class DrawerSampleLayoutTest {

    private class Picture(val width: Float, val height: Float, val parts: DrawerSampleLayout)

    private fun pictures(): List<Picture> = DENSITIES.flatMap { dp ->
        WIDTHS_DP.map { widthDp ->
            val width = widthDp * dp
            val height = SurfaceSamplePlace.HEIGHT_DP * dp
            Picture(width, height, DrawerSampleLayout(SurfaceSamplePlace.PAGE.area(width, height), dp))
        }
    }

    @Test
    fun thePartsComeTopDownWithoutTouching() = pictures().forEach { picture ->
        val parts = picture.parts
        val apps = parts.apps.first()
        assertTrue(parts.field.top > SurfaceSamplePlace.PAGE.top * picture.height, "the field is on the sheet")
        assertTrue(apps.top > parts.field.bottom, "the apps are under the field")
        assertTrue(parts.namesY > apps.bottom, "the names are under the apps")
        assertTrue(parts.tabs.top > parts.namesY, "the tabs are under the names")
    }

    @Test
    fun theTabsEndInsideThePicture() = pictures().forEach { picture ->
        assertTrue(picture.parts.tabs.bottom < picture.height, "the sheet runs off the foot, its parts don't")
    }

    @Test
    fun theAppsStandSideBySideInsideTheField() = pictures().forEach { picture ->
        val apps = picture.parts.apps
        assertEquals(DrawerSampleLayout.COLUMNS, apps.size)
        assertTrue(apps.first().left >= picture.parts.field.left)
        assertTrue(apps.last().right <= picture.parts.field.right)
        apps.zipWithNext { left, right -> assertTrue(right.left > left.right, "two apps overlap") }
    }

    private companion object {
        // A tile on a small phone, a common one and a tablet's column.
        val WIDTHS_DP = listOf(130f, 165f, 240f)
        val DENSITIES = listOf(1f, 2.625f, 3.5f)
    }
}
