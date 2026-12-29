package com.supernova.launcher.ui

import android.view.View
import androidx.core.view.isVisible
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the paged app drawer's page indicator, the home screen's own view on
// the home screen's settings (on or off, dots or line, auto-hide), in the
// colour of the drawer's labels. DrawerController tells it the pages; it
// follows the pager by itself. It stands in the room the pages keep clear
// under them anyway, over the bars at the drawer's foot, so no row is lost to
// it. It takes no touches: a finger-sized target would reach over the last
// row's names and into the dock.
class DrawerPageDots(private val view: PageIndicatorView, private val pager: ViewPager2) {

    private var pages = 0

    init {
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) =
                moveTo(position, positionOffset)

            override fun onPageScrollStateChanged(state: Int) {
                view.onScrollStateChanged(state)
                if (state == ViewPager2.SCROLL_STATE_IDLE) moveTo(pager.currentItem, 0f)
            }
        })
        // The pager's padding is what the bars at the foot take; moved, not
        // laid out, so it can follow from inside a layout.
        pager.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> place() }
    }

    // After the pages were cut (their count), or another list took the
    // pager's place or gave it back.
    fun show(prefs: LauncherPrefs, pages: Int = this.pages) {
        this.pages = pages
        val count = drawerDotCount(pager.isVisible, pages)
        if (count == 0) {
            view.visibility = View.GONE
            return
        }
        val look = Styles.resolve(view.context, prefs).of(SurfaceId.DRAWER)
        view.configure(
            prefs.pageIndicatorStyle, count, prefs.pageIndicatorAutoHide,
            labelColorOn(look.text, look.textPicked, prefs.labelColor), Animations.factor(prefs)
        )
        place()
        // A page being turned reports itself.
        if (pager.scrollState == ViewPager2.SCROLL_STATE_IDLE) moveTo(pager.currentItem, 0f)
    }

    // Under a swipe to another tab (offset px, `gone` of the way there) the
    // marks stay where they are, as under a page turn, and fade: that tab has
    // pages of its own.
    fun follow(offset: Float, gone: Float) {
        view.animate().cancel()
        view.translationX = -offset
        view.alpha = (1f - gone * FADE_AHEAD).coerceIn(0f, 1f)
    }

    // The swipe is over, on the new tab or back.
    fun settle(durationMs: Long) {
        view.translationX = 0f
        view.animate().alpha(1f).setDuration(durationMs).start()
    }

    private fun moveTo(position: Int, offset: Float) {
        if (pages == 0) return
        view.onPageScrolled(drawerDotAt(position, pages, pager.adapter?.itemCount ?: 0), offset)
    }

    private fun place() {
        val context = view.context
        view.translationY =
            -drawerDotsRise(pager.paddingBottom, context.dp(ROOM_DP), context.dp(PageIndicatorView.HEIGHT_DP).toInt())
                .toFloat()
    }

    companion object {
        // The room under the pages, over the bars at the drawer's foot.
        const val ROOM_DP = 18

        // Gone halfway there, where the tab's name lights up too.
        private const val FADE_AHEAD = 2f
    }
}

// How many dots: none for one page, nor while the pager is away (another
// style, search results, an empty tab).
internal fun drawerDotCount(pagerShown: Boolean, pages: Int): Int = if (pagerShown && pages > 1) pages else 0

// The page at a pager position. With infinite scroll the pager holds the
// pages many times over; with fewer pages than before it can still name a
// position past its last until it is laid out again.
internal fun drawerDotAt(position: Int, pages: Int, positions: Int): Int =
    position.coerceIn(0, (positions - 1).coerceAtLeast(0)) % pages

// How far up from the list's foot the indicator's strip stands, to be centred
// in the room right under the pages. pagesEnd: how far up they end, that room
// and the bars under it together. Below 0 with no bars: the strip is taller
// than the room, its marks are not.
internal fun drawerDotsRise(pagesEnd: Int, room: Int, strip: Int): Int = pagesEnd - room / 2 - strip / 2
