package com.supernova.launcher.widget.own

import android.graphics.Bitmap
import android.media.MediaMetadata
import androidx.core.graphics.get
import androidx.core.graphics.scale

// Nebula: what the widgets show of a player's track (MediaWatch). art: a copy
// no larger than ART_MAX_PX, never the session's own; artKey: the fingerprint
// of what it was copied from.
internal class MediaTrack(
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val artKey: Long?,
    val lengthMs: Long
) {
    companion object {

        // last: the track before it, whose copy is kept for the same picture.
        fun of(metadata: MediaMetadata, last: MediaTrack?): MediaTrack {
            val picture = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            val key = picture?.let(ArtPrint::of)
            return MediaTrack(
                title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
                artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
                art = last?.takeIf { it.artKey == key }?.art ?: picture?.let(::bounded),
                artKey = key,
                lengthMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)
            )
        }

        private fun bounded(source: Bitmap): Bitmap {
            val scale = ART_MAX_PX.toFloat() / maxOf(source.width, source.height)
            val width = (source.width * minOf(1f, scale)).toInt().coerceAtLeast(1)
            val height = (source.height * minOf(1f, scale)).toInt().coerceAtLeast(1)
            // Always a copy: the player may reuse or free its own.
            return source.scale(width, height).let {
                if (it === source) source.copy(Bitmap.Config.ARGB_8888, false) else it
            }
        }

        private const val ART_MAX_PX = 480
    }
}

// Size and a sparse sample of pixels: enough to tell covers apart.
internal object ArtPrint {

    fun of(bitmap: Bitmap): Long {
        var hash = bitmap.width * HASH_STEP + bitmap.height
        for (i in 0 until SAMPLES) {
            val x = (bitmap.width - 1) * (i % SAMPLE_SIDE) / (SAMPLE_SIDE - 1)
            val y = (bitmap.height - 1) * (i / SAMPLE_SIDE) / (SAMPLE_SIDE - 1)
            hash = hash * HASH_STEP + runCatching { bitmap[x, y] }.getOrDefault(0)
        }
        return hash
    }

    private const val SAMPLE_SIDE = 4
    private const val HASH_STEP = 31L
    private const val SAMPLES = SAMPLE_SIDE * SAMPLE_SIDE
}
