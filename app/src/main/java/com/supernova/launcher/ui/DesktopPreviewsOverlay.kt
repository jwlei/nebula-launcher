package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherRepository
import com.supernova.launcher.runLogged

// Full-screen desktop-previews overlay (the DESKTOP_PREVIEWS action): page
// thumbnails over a dim scrim, in a grid or (Nebula: a button switches,
// PagePreviewGrid) in a horizontal row, with jump / set-default /
// remove / reorder / add-page controls. Thumbnails are live renders of
// the attached page views captured ONCE per (re)build, small. Pages the
// pager has recycled (beyond its offscreen window) draw as a numbered
// placeholder at first; Nebula then has the pager bind every page for a
// moment (bindAllPages) and draws them all - the pager, not this,
// places their widget views, which the workspace owns.
class DesktopPreviewsOverlay(
    private val context: Context,
    private val container: ViewGroup,
    // A duration under the launcher's animation settings (Animations.duration).
    private val animationMs: (Long) -> Long,
    private val pager: Pager,
    // Nebula: opened or closed, whichever way.
    private val onShowing: (Boolean) -> Unit,
    private val host: Host
) {

    // Nebula: what drawing the pages needs of the pager.
    class Pager(
        // Binds every page for a moment and runs its argument once they are
        // laid out, so pages the pager had let go can be drawn.
        val bindAllPages: (then: () -> Unit) -> Unit,
        // Whether a page's view has its widgets. With infinite scroll they
        // can be on another copy of the page.
        val hasWidgets: (View) -> Boolean,
        // The layout the pages show, another object once it has changed.
        val layout: () -> Any
    )

    interface Host {
        fun pageCount(): Int
        fun currentPage(): Int
        fun defaultPage(): Int
        // The live view rendering this page, when the pager still has one.
        fun pageViewFor(page: Int): View?
        fun accentColor(): Int
        // Nebula: the row rather than the grid, as last left. Kept when set.
        var previewsInRow: Boolean
        fun jumpToPage(page: Int)
        fun addPage()
        fun removePage(page: Int)
        // dragged (Nebula): let go there, not a tap on an arrow.
        fun movePage(from: Int, to: Int, dragged: Boolean = false)
        fun setDefaultPage(page: Int)
        // Nebula: Lock layout is on, and the message has said so.
        val refusesDrag: () -> Boolean
    }

    // The pages the last build drew as a number, with no view to draw from,
    // or (Nebula) without their widgets.
    private val unfinished = mutableSetOf<Int>()

    private var overlay: FrameLayout? = null
    // Nebula: the row or the grid on show, the button that switches between
    // them, and a page held and moved over it.
    private var board: PreviewBoard? = null
    private var viewButton: PreviewViewButton? = null
    private var drag: PagePreviewDrag? = null
    // By page.
    private val bitmaps = mutableMapOf<Int, Bitmap>()
    // Nebula: the layout they were taken of (Pager.layout).
    private var drawn: Any? = null

    // Nebula: set when a page goes, comes or moves. The previews still show the old
    // ones, whose controls would act on other pages until it is built again (rebuild).
    var behind = false

    val isShowing: Boolean get() = overlay != null

    fun show() {
        if (isShowing) return
        val scrim = FrameLayout(context).apply {
            setBackgroundColor(SCRIM_COLOR)
            isClickable = true
            // A second finger is the picture's in the hand (PagePreviewDrag).
            isMotionEventSplittingEnabled = false
            setOnClickListener { dismiss() }
            // Named, so a screen reader says what opened (PaneTitles).
            PaneTitles.name(this, context.getString(R.string.action_desktop_previews))
        }
        container.addView(
            scrim,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        scrim.elevation = context.dp(ELEVATION_DP).toFloat()
        overlay = scrim
        viewButton = PreviewViewButton(context).also {
            it.onTap(action = ::switchView)
            scrim.addView(it)
        }
        onShowing(true)
        layOut(inRow = host.previewsInRow, fillIn = true)
        val duration = animationMs(OPEN_MS)
        if (duration <= 0L) return
        scrim.alpha = 0f
        scrim.animate().alpha(1f).setDuration(duration).setInterpolator(Motion.OUT).start()
    }

    // Nebula: in place, with the pictures there are, unless the pages have
    // changed since. Like a page's own controls, not with one in the hand or
    // on its way (onTap): the build would show the old pages as up to date.
    private fun switchView() {
        val toRow = board?.grid ?: return
        host.previewsInRow = toRow
        layOut(toRow, fillIn = pager.layout() !== drawn)
    }

    private fun layOut(inRow: Boolean, fillIn: Boolean) {
        val scrim = overlay ?: return
        drag?.cancel()
        board?.let { scrim.removeView(it.room) }
        val next = PreviewBoard(context, grid = !inRow)
        next.onTapBeside { dismiss() }
        // Under the button.
        scrim.addView(
            next.room, 0,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        board = next
        viewButton?.offer(grid = inRow)
        drag = PagePreviewDrag(
            next.scroll, next.pages, animationMs,
            mayLift = { board != null && !behind && !host.refusesDrag() },
            // A move under way leaves the row behind until it is built again.
            onDrop = { from, to -> !behind && run { host.movePage(from, to, dragged = true); behind } }
        )
        rebuild(fillIn)
        // Opened on the page shown, which past the first few pages (#453)
        // would start off the screen.
        next.scroll.post { next.show(host.currentPage()) }
        val duration = animationMs(OPEN_MS)
        if (duration <= 0L) return
        next.scroll.scaleX = FROM_SCALE
        next.scroll.scaleY = FROM_SCALE
        next.scroll.animate().scaleX(1f).scaleY(1f).setDuration(duration).setInterpolator(Motion.OUT).start()
    }

    // Closed at once; only its picture fades. The scrim still takes the
    // touches on it meanwhile, and its controls do nothing (onTap). instant:
    // for a reset nobody sees, where a fade might not run.
    fun dismiss(instant: Boolean = false) {
        val scrim = overlay ?: return
        // Let go of too: it holds the row and its pictures.
        drag?.cancel()
        drag = null
        overlay = null
        board = null
        viewButton = null
        onShowing(false)
        // Those on show now: opened again mid-fade, it has its own.
        val shown = bitmaps.values.toList()
        bitmaps.clear()
        scrim.animate().cancel()
        val remove = Runnable {
            container.removeView(scrim)
            shown.forEach { it.recycle() }
        }
        val duration = if (instant) 0L else animationMs(CLOSE_MS)
        if (duration <= 0L) {
            remove.run()
        } else {
            scrim.animate().alpha(0f).setDuration(duration).setInterpolator(Motion.OUT).withEndAction(remove).start()
        }
    }

    // A control's tap, while it is on an overlay that is still open. ofPage:
    // a page's own control, which stands for that page only while the row is
    // up to date. None acts while a page is in the hand.
    private fun View.onTap(ofPage: Boolean = true, action: () -> Unit) = setOnClickListener {
        val free = board != null && drag?.active != true
        if (free && !(ofPage && behind)) action()
    }

    // Repository ops round-trip through DataStore; the caller re-invokes this
    // once the new model lands (or after a short beat). fillIn (Nebula):
    // pages the pager had let go drew as numbers, so it binds them all for a
    // moment and builds again, once, with every page's live picture. That
    // build keeps the pictures that are whole: with infinite scroll the pages
    // bound for it take the widgets from the copies already drawn. Not when a
    // page went or moved in between: they would be other pages' pictures. Nor
    // while a change is on its way, which builds the row again itself.
    fun rebuild(fillIn: Boolean = true) {
        behind = false
        val board = board ?: return
        drag?.cancel()
        board.pages.removeAllViews()
        if (fillIn) recycleBitmaps() else unfinished.forEach { bitmaps.remove(it)?.recycle() }
        unfinished.clear()

        val pages = host.pageCount()
        val sizes = PreviewSizes(container, tiles = if (pages < LauncherRepository.MAX_PAGES) pages + 1 else pages)
        board.place(sizes)
        viewButton?.place(sizes.insets)
        val tiles = PagePreviewTiles(
            context, host, if (board.grid) sizes.grid else sizes.row, sizes.fit.cellWidth.takeIf { board.grid }
        ) { view, ofPage, action -> view.onTap(ofPage, action) }
        for (page in 0 until pages) {
            val bitmap = bitmaps[page] ?: capturePage(page, sizes.captured.width, sizes.captured.height)
            if (bitmap == null) unfinished += page else bitmaps[page] = bitmap
            val column = tiles.page(page, bitmap) {
                host.jumpToPage(page)
                dismiss()
            }
            drag?.watch(column.getChildAt(0))
            board.pages.addView(column)
        }
        board.pages.addView(tiles.add())
        drawn = pager.layout()
        if (!fillIn || unfinished.isEmpty()) return
        pager.bindAllPages { if (this.board != null && !behind) rebuild(fillIn = pager.layout() !== drawn) }
    }

    // A small live render of the page view, on a picture of the whole screen
    // (Nebula: where the page lies on it). Runs once per (re)build.
    private fun capturePage(page: Int, thumbWidth: Int, thumbHeight: Int): Bitmap? {
        val view = host.pageViewFor(page) ?: return null
        if (view.width <= 0 || view.height <= 0) return null
        if (!pager.hasWidgets(view)) unfinished += page
        val list = view.parent as View
        val at = Rect().also { container.offsetDescendantRectToMyCoords(list, it) }
        val bitmap = Bitmap.createBitmap(thumbWidth, thumbHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = thumbWidth / container.width.toFloat()
        canvas.scale(scale, scale)
        canvas.translate(at.left.toFloat(), (at.top + view.top).toFloat())
        runLogged("draw page preview") { view.draw(canvas) }
        return bitmap
    }

    private fun recycleBitmaps() {
        bitmaps.values.forEach { it.recycle() }
        bitmaps.clear()
    }

    private companion object {
        // 70%-black dim, matching the immersive folder scrim.
        const val SCRIM_COLOR = -0x4D000000
        const val ELEVATION_DP = 24

        const val FROM_SCALE = 0.95f
        const val OPEN_MS = Motion.SHORT_MS
        const val CLOSE_MS = 100L
    }
}
