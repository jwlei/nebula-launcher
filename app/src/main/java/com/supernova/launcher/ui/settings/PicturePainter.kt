package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import com.supernova.launcher.ui.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

// Nebula: the pictures of a page of tiles (PictureTiles), each painted off
// the main thread the first time its tile comes up, and kept while the page
// is open (scope). One after another: two folder icons can hold the same
// app's drawable, which has one set of bounds.
internal class PicturePainter(
    context: Context,
    private val scope: CoroutineScope,
    private val draw: (Int) -> Drawable?
) {
    private val side = context.dp(SIDE_DP)
    private val room = context.dp(ROOM_DP)
    private val thread = Dispatchers.Default.limitedParallelism(1)
    private val painted = HashMap<Int, Deferred<Bitmap?>>()

    // The view keeps its placeholder until the picture is there; the job is
    // the caller's to cancel once the view shows another.
    fun into(view: ImageView, index: Int): Job {
        view.setImageDrawable(null)
        val picture = painted.getOrPut(index) { scope.async(thread) { paint(index) } }
        return scope.launch { view.setImageBitmap(picture.await()) }
    }

    // With room round it for what a folder's icon draws past its edge: its
    // shadow, and apps set larger than it (FolderAppSize).
    private fun paint(index: Int): Bitmap? = draw(index)?.let { icon ->
        createBitmap(side, side).applyCanvas {
            icon.setBounds(room, room, side - room, side - room)
            icon.draw(this)
        }
    }

    private companion object {
        const val SIDE_DP = 96
        const val ROOM_DP = 10
    }
}
