package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The sizes a picked picture is stored and drawn at (Supernova #694). Its
// bytes need Android's Bitmap: PickedPictureDeviceTest.
class PickedPictureTest {

    // 48dp for a Large icon, two and a half times the desktop's.
    private fun largeIconPx(density: Float) = (48 * density * 2.5f).toInt()

    @Test
    fun aLargeIconOnTheDensestScreenIsNotEnlarged() {
        assertEquals(PickedPicture.SIZE, largeIconPx(density = 4f))
    }

    @Test
    fun aPictureIsStoredAtItsOwnSizeUpToALargeIcons() {
        assertEquals(480, PickedPicture.storedSide(2048))
        assertEquals(480, PickedPicture.storedSide(512))
        assertEquals(300, PickedPicture.storedSide(300))
        // A small one is enlarged as far as it always was.
        assertEquals(192, PickedPicture.storedSide(64))
    }

    @Test
    fun aPictureStoredBeforeIsNeverShrunkFirst() {
        for (iconPx in 1..PickedPicture.SIZE) assertEquals(0, PickedPicture.halvings(192, iconPx))
    }

    @Test
    fun aNormalIconIsDrawnFromAHalvedPicture() {
        // 48dp at 2.625, 3 and 2: at most twice the icon's size is left.
        assertEquals(1, PickedPicture.halvings(480, 126))
        assertEquals(1, PickedPicture.halvings(480, 144))
        assertEquals(2, PickedPicture.halvings(480, 96))
    }

    @Test
    fun aLargeIconIsDrawnFromTheWholePicture() {
        for (density in listOf(2.625f, 3f, 3.5f, 4f)) {
            assertEquals(0, PickedPicture.halvings(480, largeIconPx(density)))
        }
    }

    @Test
    fun aHalvedPictureIsNeverSmallerThanItsIcon() {
        for (side in 193..480) for (iconPx in 1..side) {
            assertTrue("$side for $iconPx", side shr PickedPicture.halvings(side, iconPx) >= iconPx)
        }
    }
}
