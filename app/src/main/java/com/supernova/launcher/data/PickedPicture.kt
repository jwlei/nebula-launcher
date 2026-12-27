package com.supernova.launcher.data

import android.graphics.Bitmap
import android.os.Build
import android.util.Base64
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream

// Nebula: how a picture picked from the gallery is stored as an icon, and
// read back at the size it is drawn at (Supernova #694). GalleryIconCodec
// reads and crops it; this says how large, in which format, and within what
// budget. BitmapFactory tells the format from the bytes, so pictures stored
// as 192px PNGs before are read as they always were, and an older build
// reads these.
object PickedPicture {

    // What an icon two cells wide is rendered at, 48dp two and a half times
    // over, on the densest screens (640dpi, 4px a dp). A wider one enlarges
    // it: a picture stored for the widest would make every backup larger.
    const val SIZE = 480

    // Every picture was stored this large before: a smaller one is still
    // enlarged to it, and none this small is shrunk before it is drawn.
    const val OLD_SIZE = GalleryIconCodec.ICON_SIZE

    // Flat art stays exact, as a PNG, up to this many characters. A photo's
    // PNG is several times that; as WebP at SIZE it is smaller than its
    // 192px PNG was.
    const val EXACT_CHARS = 64 * 1024
    private const val PHOTO_QUALITY = 90
    private const val PNG_QUALITY = 100

    // The side a picture is stored at: its own, never enlarged past OLD_SIZE.
    fun storedSide(shortSide: Int): Int = shortSide.coerceIn(OLD_SIZE, SIZE)

    // A square picture as the text that is stored; the picture is used up.
    fun encode(picture: Bitmap): String {
        val exact = text(picture, Bitmap.CompressFormat.PNG, PNG_QUALITY)
        val stored = if (exact.length <= EXACT_CHARS) exact else text(picture, photoFormat(), PHOTO_QUALITY)
        picture.recycle()
        return stored
    }

    // The stored picture for an icon rendered at iconPx, null for text that
    // is no picture. Drawing filters four pixels into one at most, so a
    // picture over twice the icon's size came out jagged: it is halved first.
    fun decode(stored: String, iconPx: Int): Bitmap? {
        val picture = GalleryIconCodec.decode(stored) ?: return null
        val halvings = halvings(minOf(picture.width, picture.height), iconPx)
        return (0 until halvings).fold(picture) { larger, _ ->
            larger.scale(larger.width / 2, larger.height / 2).also { larger.recycle() }
        }
    }

    // How often a picture `side` px wide is halved for an icon of iconPx:
    // while it stays as large as the icon, and never one of OLD_SIZE.
    fun halvings(side: Int, iconPx: Int): Int =
        generateSequence(side) { it / 2 }.takeWhile { it > OLD_SIZE && it / 2 >= iconPx }.count()

    private fun text(picture: Bitmap, format: Bitmap.CompressFormat, quality: Int): String {
        val bytes = ByteArrayOutputStream()
        picture.compress(format, quality, bytes)
        return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
    }

    // Lossy in colour only: the clear parts are kept exactly.
    private fun photoFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
}
