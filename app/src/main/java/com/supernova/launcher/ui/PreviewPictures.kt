package com.supernova.launcher.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.util.Size
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import androidx.core.view.isGone
import com.supernova.launcher.runLogged
import kotlin.math.sqrt

// The pages of Desktop previews in small: each a render of its live view with
// the home screen's dock and search bar over it, on nothing, as the wallpaper
// is drawn under them (PreviewWallpaper). Taken once per build.
internal class PreviewPictures(
    private val window: ViewGroup,
    private val pager: DesktopPreviewsOverlay.Pager,
    private val host: DesktopPreviewsOverlay.Host
) {
    // By page.
    private val kept = mutableMapOf<Int, Bitmap>()

    // The pages the last build drew as a number, with no view to draw from,
    // or (Nebula) without their widgets.
    private val unfinished = mutableSetOf<Int>()

    // Nebula: the layout they were taken of (Pager.layout).
    private var drawn: Any? = null

    // The dock and the search bar, the same on every page of one build.
    private var chrome: Bitmap? = null

    val whole: Boolean get() = unfinished.isEmpty()
    val outdated: Boolean get() = pager.layout() !== drawn

    // A build begins: all taken again, or only those that aren't whole.
    fun start(again: Boolean) {
        val gone = if (again) kept.keys.toList() else unfinished.toList()
        gone.forEach { kept.remove(it)?.recycle() }
        unfinished.clear()
    }

    // Null: the pager had let the page go.
    fun of(page: Int, size: Size): Bitmap? {
        val bitmap = kept[page] ?: capture(page, size)
        if (bitmap == null) unfinished += page else kept[page] = bitmap
        return bitmap
    }

    fun end() {
        drawn = pager.layout()
        chrome?.recycle()
        chrome = null
    }

    // Those on show, for whoever takes them off the screen to recycle.
    fun letGo(): List<Bitmap> = kept.values.toList().also { kept.clear() }

    // On a picture of the whole screen (Nebula: where the page lies on it).
    private fun capture(page: Int, size: Size): Bitmap? {
        val view = host.pageViewFor(page)?.takeIf { it.width > 0 && it.height > 0 } ?: return null
        if (!pager.hasWidgets(view)) unfinished += page
        val at = placeOf(view.parent as View)
        val bitmap = createBitmap(size.width, size.height)
        val canvas = Canvas(bitmap)
        val scale = size.width / window.width.toFloat()
        canvas.withScale(scale, scale) {
            translate(at.left.toFloat(), (at.top + view.top).toFloat())
            runLogged("draw page preview") { view.draw(this) }
        }
        canvas.drawBitmap(chrome ?: captureChrome(size).also { chrome = it }, 0f, 0f, null)
        return bitmap
    }

    // What the home screen has put away (a dock that is off) is GONE; what
    // edit mode hid for a while is INVISIBLE, and belongs on the page.
    private fun captureChrome(size: Size): Bitmap {
        val bitmap = createBitmap(size.width, size.height)
        val canvas = Canvas(bitmap)
        val scale = size.width / window.width.toFloat()
        canvas.scale(scale, scale)
        host.home.chrome().filterNot { it.isGone || it.width == 0 || it.height == 0 }.forEach { view ->
            val at = placeOf(view)
            canvas.withTranslation(at.left.toFloat(), at.top.toFloat()) {
                runLogged("draw the dock on a preview") { view.draw(this) }
            }
        }
        return bitmap
    }

    private fun placeOf(view: View): Rect = Rect().also { window.offsetDescendantRectToMyCoords(view, it) }

    companion object {
        // 32 MB for all of them.
        private const val MOST_PIXELS = 8_000_000

        // How wide they are taken: as wide as they show, less when there are
        // so many that they would fill the memory.
        fun width(wanted: Int, pages: Int, screen: PreviewScreen): Int {
            val each = MOST_PIXELS / pages.coerceAtLeast(1)
            val most = sqrt(each * (screen.width / screen.height.toDouble())).toInt()
            return wanted.coerceAtMost(most).coerceAtLeast(1)
        }
    }
}
