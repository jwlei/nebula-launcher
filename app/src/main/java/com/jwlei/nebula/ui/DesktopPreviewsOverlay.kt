package com.jwlei.nebula.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.doOnLayout
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.ui.theme.ResolvedSurface

// Full-screen desktop-previews overlay (the DESKTOP_PREVIEWS action): page
// thumbnails over the wallpaper, blurred and darkened (Nebula:
// PreviewWallpaper), in a grid or (Nebula: PagePreviewGrid) in a horizontal
// row, as the bar at the foot has it (PreviewBar), which also adds a page. A
// page's own menu sets it as the home page, removes it and moves it
// (PreviewPageAction). Thumbnails are live renders of the attached page
// views captured ONCE per (re)build, small (PreviewPictures). Pages the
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

    // Nebula: what the previews show of the home screen besides its pages,
    // and what they take from it.
    class Home(
        // The dock, the search bar and the widget in its place.
        val chrome: () -> List<View>,
        // The window's blur of the wallpaper, while there is no picture of it.
        val wallpaperBlur: WindowBlur.Source,
        // The popup menu's look, which the bar wears.
        val surface: () -> ResolvedSurface,
        // Opens the launcher's own menu on a button, with those rows.
        val showMenu: (anchor: View, rows: (NebulaPopupMenu) -> Unit) -> Unit
    )

    interface Host {
        fun pageCount(): Int
        fun currentPage(): Int
        fun defaultPage(): Int
        // The live view rendering this page, when the pager still has one.
        fun pageViewFor(page: Int): View?
        fun accentColor(): Int
        // Nebula: whether they open as the row rather than the grid. What
        // it is set to is kept.
        var previewsInRow: Boolean
        fun jumpToPage(page: Int)
        fun addPage()
        fun removePage(page: Int)
        // dragged (Nebula): this very page, let go there or moved by its own
        // menu; else a screen reader's action, which may be repeated in place.
        fun movePage(from: Int, to: Int, dragged: Boolean = false)
        fun setDefaultPage(page: Int)
        // Nebula: Lock home is on. refusesDrag: and its padlock is up.
        val locked: Boolean

        // Show locked actions on Hidden.
        val hidesLocked: Boolean
        val refusesDrag: () -> Boolean
        val home: Home
    }

    // Nebula: one opening of them: what stands on the scrim from then on.
    private class Shown(
        val scrim: PreviewScrim, val wallpaper: PreviewWallpaper, val title: PreviewTitle, val bar: PreviewBar
    )

    private var overlay: Shown? = null
    // Nebula: the row or the grid on show, and a page held and moved over it.
    private var board: PreviewBoard? = null
    private var drag: PagePreviewDrag? = null
    private val pictures = PreviewPictures(container, pager, host)
    private val behindThem = PreviewHome(container, host.home.wallpaperBlur)

    // Nebula: set when a page goes, comes or moves. The previews still show the old
    // ones, whose controls would act on other pages until it is built again (rebuild).
    var behind = false

    val isShowing: Boolean get() = overlay != null

    // editing (Nebula): opened from edit mode, whose bar has Done and names
    // Add page.
    fun show(editing: Boolean = false) {
        if (isShowing) return
        // One still fading away has the home screen half in sight.
        behindThem.comeBack()
        val wallpaper = PreviewWallpaper(container)
        val scrim = PreviewScrim(context, wallpaper).apply {
            isClickable = true
            // A second finger is the picture's in the hand (PagePreviewDrag).
            isMotionEventSplittingEnabled = false
            setOnClickListener { dismiss() }
            // Named, so a screen reader says what opened (PaneTitles).
            PaneTitles.name(this, context.getString(R.string.page_overview))
        }
        container.addView(
            scrim,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        scrim.elevation = context.dp(ELEVATION_DP).toFloat()
        val bar = PreviewBar(context, host.accentColor(), host.home.surface().surface, editing)
        val shown = Shown(scrim, wallpaper, PreviewTitle(context), bar)
        overlay = shown
        scrim.addView(shown.title)
        scrim.addView(bar)
        bar.row.setOnClickListener { act { switchView(toRow = true) } }
        bar.grid.setOnClickListener { act { switchView(toRow = false) } }
        bar.add.setOnClickListener {
            act(ofPage = false) {
                addedAt = host.pageCount()
                host.addPage()
            }
        }
        bar.done?.setOnClickListener { dismiss() }
        onShowing(true)
        layOut(inRow = host.previewsInRow, fillIn = true)
        val duration = animationMs(OPEN_MS)
        if (duration > 0L) {
            scrim.alpha = 0f
            scrim.animate().alpha(1f).setDuration(duration).setInterpolator(Motion.OUT)
                .setUpdateListener { if (overlay === shown) behindThem.follow(scrim.alpha) }.start()
        }
        wallpaper.load { found ->
            if (overlay !== shown) return@load
            if (!found) {
                scrim.openToWallpaper()
                behindThem.makeWay(under = scrim.elevation, progress = scrim.alpha)
            }
            scrim.invalidate()
            board?.redraw(openings = !found)
        }
    }

    // Nebula: in place, with the pictures there are, unless the pages have
    // changed since. Like a page's own controls, not with one in the hand or
    // on its way (act): the build would show the old pages as up to date.
    private fun switchView(toRow: Boolean) {
        if (board?.grid != toRow) return
        host.previewsInRow = toRow
        layOut(toRow, fillIn = pictures.outdated)
    }

    private fun layOut(inRow: Boolean, fillIn: Boolean) {
        val shown = overlay ?: return
        drag?.cancel()
        board?.let { shown.scrim.removeView(it.room) }
        val next = PreviewBoard(context, grid = !inRow)
        next.onTapBeside { dismiss() }
        // Under the title and the bar.
        shown.scrim.addView(
            next.room, 0,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        board = next
        if (shown.wallpaper.missing) next.redraw(openings = true)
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
    // touches on it meanwhile, and its controls do nothing (act). instant:
    // for a reset nobody sees, where a fade might not run.
    fun dismiss(instant: Boolean = false) {
        val shown = overlay ?: return
        val scrim = shown.scrim
        // Let go of too: it holds the row and its pictures.
        drag?.cancel()
        drag = null
        overlay = null
        board = null
        onShowing(false)
        // Those on show now: opened again mid-fade, it has its own.
        val drawn = pictures.letGo()
        scrim.animate().cancel()
        val remove = Runnable {
            container.removeView(scrim)
            shown.wallpaper.close()
            drawn.forEach { it.recycle() }
            if (overlay == null) behindThem.comeBack()
        }
        val duration = if (instant) 0L else animationMs(CLOSE_MS)
        if (duration <= 0L) {
            remove.run()
        } else {
            scrim.animate().alpha(0f).setDuration(duration).setInterpolator(Motion.OUT)
                .setUpdateListener { if (overlay == null) behindThem.follow(scrim.alpha) }
                .withEndAction(remove).start()
        }
    }

    // How many pages there were when "+" was tapped: the build that has more
    // shows the last one. Builds before the new page is stored have no more,
    // and nor has any after an add that was refused.
    private var addedAt = Int.MAX_VALUE

    // A control's tap, while it is on an overlay that is still open. ofPage:
    // a page's own control, which stands for that page only while the row is
    // up to date. None acts while a page is in the hand.
    private fun act(ofPage: Boolean = true, action: () -> Unit) {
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
        val board = board
        val shown = overlay
        if (board == null || shown == null) return
        drag?.cancel()
        board.pages.removeAllViews()
        pictures.start(again = fillIn)

        val pages = host.pageCount()
        val sizes = PreviewSizes(container, pages, shown.title.lineHigh)
        board.place(sizes)
        shown.title.place(sizes.insets)
        shown.bar.place(sizes.screen.width, sizes.insets)
        shown.bar.show(inGrid = board.grid, mayAdd = pages < LauncherRepository.MAX_PAGES)
        val tiles = PagePreviewTiles(
            context, host, shown.wallpaper, if (board.grid) sizes.grid else sizes.row,
            if (board.grid) PreviewCell(sizes.fit.cellWidth, sizes.gap) else null
        ) { action -> act(action = action) }
        for (page in 0 until pages) {
            val column = tiles.page(page, pictures.of(page, sizes.captured)) {
                host.jumpToPage(page)
                dismiss()
            }
            column.pagePicture?.let { drag?.watch(it) }
            board.pages.addView(column)
        }
        // A page "+" added may lie past what is in sight: scrolled to, once.
        if (pages > addedAt) {
            addedAt = Int.MAX_VALUE
            board.pages.doOnLayout { board.show(pages - 1) }
        }
        pictures.end()
        if (!fillIn || pictures.whole) return
        pager.bindAllPages { if (this.board != null && !behind) rebuild(fillIn = pictures.outdated) }
    }

    private companion object {
        const val ELEVATION_DP = 24

        const val FROM_SCALE = 0.95f
        const val OPEN_MS = Motion.SHORT_MS
        const val CLOSE_MS = 100L
    }
}
