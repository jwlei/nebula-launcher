package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherRepository
import com.supernova.launcher.runLogged

// Full-screen desktop-previews overlay (the DESKTOP_PREVIEWS action): page
// thumbnails in a horizontal row over a dim scrim, with jump / set-default /
// remove / reorder / add-page controls. Thumbnails are live renders of
// the attached page views captured ONCE per (re)build at 1/4 scale. Pages the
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

    private val density = context.resources.displayMetrics.density

    private var overlay: FrameLayout? = null
    private var thumbRow: LinearLayout? = null
    // Nebula: a page held and moved along the row.
    private var drag: PagePreviewDrag? = null
    // By page.
    private val bitmaps = mutableMapOf<Int, Bitmap>()

    // Nebula: set when a page goes, comes or moves. The row still shows the old ones,
    // whose controls would act on other pages until it is built again (rebuild).
    var behind = false

    val isShowing: Boolean get() = overlay != null

    fun show() {
        if (isShowing) return
        val scrim = FrameLayout(context).apply {
            setBackgroundColor(SCRIM_COLOR)
            isClickable = true
            setOnClickListener { dismiss() }
            // Named, so a screen reader says what opened (PaneTitles).
            PaneTitles.name(this, context.getString(R.string.action_desktop_previews))
        }
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            // Taps on the strip's empty space fall through to the scrim.
            isClickable = false
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dp(24), 0, context.dp(24), 0)
        }
        scroll.addView(
            row,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        scrim.addView(
            scroll,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        container.addView(
            scrim,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        scrim.elevation = context.dp(24).toFloat()
        overlay = scrim
        thumbRow = row
        drag = PagePreviewDrag(
            scroll, row, animationMs, mayLift = { thumbRow != null && !behind && !host.refusesDrag() },
            // A move under way leaves the row behind until it is built again.
            onDrop = { from, to -> !behind && run { host.movePage(from, to, dragged = true); behind } }
        )
        onShowing(true)
        rebuild()
        // Opened on the page shown, which past the first few pages (#453)
        // would start off the screen.
        scroll.post {
            val thumb = row.getChildAt(host.currentPage()) ?: return@post
            scroll.scrollTo(thumb.left + thumb.width / 2 - scroll.width / 2, 0)
        }
        val duration = animationMs(OPEN_MS)
        if (duration <= 0L) return
        scrim.alpha = 0f
        scrim.animate().alpha(1f).setDuration(duration).setInterpolator(Motion.OUT).start()
        scroll.scaleX = FROM_SCALE
        scroll.scaleY = FROM_SCALE
        scroll.animate().scaleX(1f).scaleY(1f).setDuration(duration).setInterpolator(Motion.OUT).start()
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
        thumbRow = null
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
        val free = thumbRow != null && drag?.active != true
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
        val row = thumbRow ?: return
        drag?.cancel()
        row.removeAllViews()
        if (fillIn) recycleBitmaps() else unfinished.forEach { bitmaps.remove(it)?.recycle() }
        unfinished.clear()

        val pages = host.pageCount()
        val current = host.currentPage()
        val default = host.defaultPage()
        val accent = host.accentColor()

        for (page in 0 until pages) {
            row.addView(buildThumbColumn(page, pages, current, default, accent))
        }
        row.addView(buildAddColumn(pages))
        if (!fillIn || unfinished.isEmpty()) return
        val drawn = pager.layout()
        pager.bindAllPages { if (thumbRow != null && !behind) rebuild(fillIn = pager.layout() !== drawn) }
    }

    private fun buildThumbColumn(
        page: Int,
        pages: Int,
        current: Int,
        default: Int,
        accent: Int
    ): View {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            // A second finger is the picture's too (PagePreviewDrag).
            isMotionEventSplittingEnabled = false
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = context.dp(12) }
        }

        val metrics = context.resources.displayMetrics
        val thumbWidth = metrics.widthPixels / 4
        val thumbHeight = metrics.heightPixels / 4

        val thumb = FrameLayout(context).apply {
            background = thumbBackground(highlighted = page == current, accent = accent)
            layoutParams = LinearLayout.LayoutParams(thumbWidth, thumbHeight)
            contentDescription = context.getString(R.string.page_desc, page + 1, pages)
            foreground = PressScale.ripple(Color.WHITE, context.dp(THUMB_CORNER_DP).toFloat())
            PressScale.attach(this)
            onTap {
                host.jumpToPage(page)
                dismiss()
            }
        }
        drag?.watch(thumb)
        val bitmap = bitmaps[page] ?: capturePage(page, thumbWidth, thumbHeight)
        if (bitmap != null) {
            bitmaps[page] = bitmap
            thumb.addView(
                ImageView(context).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setImageBitmap(bitmap)
                },
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        } else {
            // Recycled page (outside the pager's offscreen window): numbered
            // until rebuild has the pager bind it (pager.bindAllPages).
            unfinished += page
            thumb.addView(
                TextView(context).apply {
                    text = (page + 1).toString()
                    setTextColor(Color.WHITE)
                    textSizeOf(R.dimen.text_headline)
                    gravity = Gravity.CENTER
                },
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        column.addView(thumb)

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dp(6) }
        }
        if (page > 0) {
            actions.addView(glyphButton("◀", R.string.move_page_left) {
                host.movePage(page, page - 1)
            })
        }
        actions.addView(
            glyphButton(
                if (page == default) "★" else "☆",
                R.string.set_default_page
            ) { host.setDefaultPage(page) }.apply {
                if (page == default) {
                    setTextColor(accent)
                    // The filled star, in words: this one is the home page.
                    androidx.core.view.ViewCompat.setStateDescription(this, context.getString(R.string.edit_home_page))
                }
            }
        )
        if (pages > 1) {
            actions.addView(glyphButton("✕", R.string.remove_page) {
                host.removePage(page)
            })
        }
        if (page < pages - 1) {
            actions.addView(glyphButton("▶", R.string.move_page_right) {
                host.movePage(page, page + 1)
            })
        }
        column.addView(actions)
        // Nebula: the controls take a touch a little above them too, short of
        // the page; side by side, they have no gap to share.
        TouchRoom.attach(column, others = { listOf(thumb) }) { (0 until actions.childCount).map(actions::getChildAt) }
        return column
    }

    private fun buildAddColumn(pages: Int): View {
        val metrics = context.resources.displayMetrics
        val thumbWidth = metrics.widthPixels / 4
        val thumbHeight = metrics.heightPixels / 4
        return TextView(context).apply {
            text = "+"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f)
            background = thumbBackground(highlighted = false, accent = 0)
            contentDescription = context.getString(R.string.add_page)
            layoutParams = LinearLayout.LayoutParams(thumbWidth, thumbHeight)
            visibility = if (pages < LauncherRepository.MAX_PAGES) View.VISIBLE else View.GONE
            foreground = PressScale.ripple(Color.WHITE, context.dp(THUMB_CORNER_DP).toFloat())
            PressScale.attach(this)
            onTap(ofPage = false) { host.addPage() }
        }
    }

    // ~1/4-scale live render of the page view. Runs once per (re)build.
    private fun capturePage(page: Int, thumbWidth: Int, thumbHeight: Int): Bitmap? {
        val view = host.pageViewFor(page) ?: return null
        if (view.width <= 0 || view.height <= 0) return null
        if (!pager.hasWidgets(view)) unfinished += page
        val scale = minOf(
            thumbWidth / view.width.toFloat(),
            thumbHeight / view.height.toFloat()
        )
        val bitmap = Bitmap.createBitmap(
            (view.width * scale).toInt().coerceAtLeast(1),
            (view.height * scale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        runLogged("draw page preview") { view.draw(canvas) }
        return bitmap
    }

    private fun thumbBackground(highlighted: Boolean, accent: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(THUMB_BG)
            cornerRadius = context.dp(THUMB_CORNER_DP).toFloat()
            if (highlighted) setStroke(context.dp(2), accent) else setStroke(context.dp(1), THUMB_STROKE)
        }

    private fun glyphButton(glyph: String, descriptionRes: Int, onClick: () -> Unit): TextView =
        TextView(context).apply {
            text = glyph
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            contentDescription = context.getString(descriptionRes)
            setPadding(context.dp(10), context.dp(6), context.dp(10), context.dp(6))
            background = PressScale.ripple(Color.WHITE, context.dp(THUMB_CORNER_DP).toFloat())
            PressScale.attach(this)
            onTap(action = onClick)
        }

    private fun recycleBitmaps() {
        bitmaps.values.forEach { it.recycle() }
        bitmaps.clear()
    }


    private companion object {
        // 70%-black dim, matching the immersive folder scrim.
        const val SCRIM_COLOR = -0x4D000000
        const val THUMB_BG = 0x33000000
        const val THUMB_STROKE = 0x66FFFFFF
        const val THUMB_CORNER_DP = 12

        const val FROM_SCALE = 0.95f
        const val OPEN_MS = Motion.SHORT_MS
        const val CLOSE_MS = 100L
    }
}
