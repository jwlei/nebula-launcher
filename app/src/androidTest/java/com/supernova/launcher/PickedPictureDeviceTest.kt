package com.supernova.launcher

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.supernova.launcher.data.GalleryIconCodec
import com.supernova.launcher.data.PickedPicture
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// A picked picture through its stored text and back (PickedPicture).
@RunWith(AndroidJUnit4::class)
class PickedPictureDeviceTest {

    // Each pixel its own colour, as in no flat art: a PNG of it is large.
    private fun noise(side: Int): Bitmap {
        val random = Random(1)
        val pixels = IntArray(side * side) { random.nextInt() or Color.BLACK }
        return createBitmap(side, side).apply { setPixels(pixels, 0, side, 0, 0, side, side) }
    }

    private fun pixels(picture: Bitmap): IntArray =
        IntArray(picture.width * picture.height).also {
            picture.getPixels(it, 0, picture.width, 0, 0, picture.width, picture.height)
        }

    // Stored as it was before: a 192px PNG, whatever its length.
    @Test
    fun aPictureStoredBeforeReadsTheSame() {
        val before = noise(PickedPicture.OLD_SIZE)
        val stored = checkNotNull(GalleryIconCodec.encode(before))
        for (iconPx in listOf(48, 126, PickedPicture.SIZE)) {
            assertArrayEquals(pixels(before), pixels(checkNotNull(PickedPicture.decode(stored, iconPx))))
        }
    }

    @Test
    fun aPhotoIsStoredSmallerThanItsPngAndReadAtTheIconsSize() {
        val stored = PickedPicture.encode(noise(PickedPicture.SIZE))
        assertTrue(stored.length > PickedPicture.EXACT_CHARS)
        assertTrue(stored.startsWith(WEBP))
        assertEquals(480, checkNotNull(PickedPicture.decode(stored, 480)).width)
        assertEquals(240, checkNotNull(PickedPicture.decode(stored, 126)).width)
    }

    @Test
    fun flatArtIsStoredExactly() {
        val flat = createBitmap(PickedPicture.SIZE, PickedPicture.SIZE).apply { eraseColor(Color.RED) }
        val before = pixels(flat)
        val read = checkNotNull(PickedPicture.decode(PickedPicture.encode(flat), PickedPicture.SIZE))
        assertArrayEquals(before, pixels(read))
    }

    private companion object {
        // "RIFF" in base64, how a WebP file starts.
        const val WEBP = "UklGR"
    }
}
