package com.jwlei.nebula.ui

import android.animation.ValueAnimator
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.core.view.isVisible

// Nebula: while an icon is held in the drawer, a plate with a house and "Home
// screen" on it lies in the strip the drawer keeps clear at its top, above
// the first row or the search bar or tabs over it (HomeDropPlace): letting the
// icon go there adds it to the home screen, holding it there takes it on to it. It covers nothing and moves
// nothing, so its place comes from how the drawer is laid out. A status bar in
// that strip is hidden meanwhile (Look.hideBar). With no such strip, as with
// neither a status bar nor a camera there, a thin bar along the list's top
// and a small chip stand for it. What shows is what works: the
// plate, or the chip's height, and anywhere above it (holds). While the finger
// is there a fill spreads from the house and words for as long as the hold
// takes (the controller's exit delay), so the wait reads as a wait. They are
// in the middle, or beside a camera's cutout (PlateContent). Drawn in the
// host's overlay, touching nothing. way: what the hold does (Way).
class HomeDropMark(
    private val host: ViewGroup,
    // The drawer, and the list in it.
    private val sheet: ViewGroup,
    private val list: View,
    private val look: Look,
    private val way: Way = Way.OPEN
) {

    // OPEN: the hold takes the icon home. LOCKED, with Lock home on: the plate
    // wears a padlock, and the hold asks to unlock. NONE: for what can't go on
    // the home screen, no plate, and nowhere counts.
    enum class Way { OPEN, LOCKED, NONE }

    val open: Boolean get() = way != Way.NONE
    val locked: Boolean get() = way == Way.LOCKED

    // motion: whether the launcher animates now. accent: the bar's fill.
    // hideBar: takes the status bar off the screen, or puts it back, with
    // the room it has kept.
    class Look(val motion: () -> Boolean, val accent: () -> Int, val hideBar: (Boolean) -> Unit)

    private var place = measure()
    private var art: HomeDropArt? = null

    private var armed = false
    private var entering: ValueAnimator? = null
    private var filling: ValueAnimator? = null

    // Whether a finger at this height on the screen is where a hold takes
    // the icon home: on the plate or chip, or anywhere above it.
    fun holds(rawY: Float): Boolean = open && rawY < bottom()

    // The lower edge of that place, on the screen.
    fun bottom(): Int = IntArray(2).also(host::getLocationOnScreen)[1] + place.lower.toInt()

    fun show() {
        if (art != null) return
        place = measure()
        if (!open) return
        val rtl = host.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val signs = HomeDropArt.Signs(rtl, look.accent(), locked)
        val shown = HomeDropArt.of(host.context, place, cutouts(), signs)
        shown.setBounds(0, place.top.toInt(), host.width, bottom())
        art = shown
        host.overlay.add(shown)
        if (underStatusBar()) look.hideBar(true)
        entering = play(ENTER_MS) { shown.entered = it }
    }

    // Where the drawer keeps clear, in the host: down to the first thing
    // shown in it, and from the list's top to where its first row rests.
    private fun measure(): HomeDropPlace {
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        val listAt = IntArray(2).also(list::getLocationOnScreen)
        val left = (listAt[0] - hostAt[0]).toFloat()
        val top = (listAt[1] - hostAt[1]).toFloat()
        val strip = PlateContent.Box(left, top, left + list.width, top + list.paddingTop)
        val sheetTop = (IntArray(2).also(sheet::getLocationOnScreen)[1] - hostAt[1]).toFloat()
        val first = sheet.children.filter { it.isVisible }.minOfOrNull { it.y } ?: 0f
        val above = strip.copy(top = sheetTop, bottom = sheetTop + first)
        return HomeDropPlace.of(above, strip, cutouts(), host.context.dp(1f))
    }

    // Whether the plate lies where the system draws the clock and icons.
    private fun underStatusBar(): Boolean {
        val bar = ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
        return place.top < bar
    }

    // The cameras' cutouts, in the host. The insets give them in the window.
    private fun cutouts(): List<PlateContent.Box> {
        val rects = ViewCompat.getRootWindowInsets(host)?.displayCutout?.boundingRects.orEmpty()
        val (x, y) = IntArray(2).also(host::getLocationInWindow)
        return rects.map {
            RectF(it).run { PlateContent.Box(left - x, top - y, right - x, bottom - y) }
        }
    }

    // The finger is where a hold takes it home, or has left there.
    fun armed(on: Boolean) {
        val shown = art
        if (on == armed || shown == null) return
        armed = on
        filling?.cancel()
        filling = null
        shown.filled = 0f
        if (on) {
            host.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            filling = play(holdMs) { shown.filled = it }
        }
        host.invalidate()
    }

    // Every way out of a drag comes here: a drop, a cancel, the hand-off.
    fun hide() {
        entering?.cancel()
        filling?.cancel()
        entering = null
        filling = null
        armed = false
        val shown = art ?: return
        art = null
        host.overlay.remove(shown)
        look.hideBar(false)
    }

    // From nothing to whole over a time; whole at once with animations off.
    private fun play(ms: Long, set: (Float) -> Unit): ValueAnimator? {
        if (!look.motion()) {
            set(1f)
            host.invalidate()
            return null
        }
        return ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ms
            addUpdateListener {
                set(it.animatedValue as Float)
                host.invalidate()
            }
            start()
        }
    }

    companion object {
        // The hold that goes on to the home screen with the icon: long enough
        // that passing over the plate takes nothing away. The drags that show
        // it wait this long (exitDelayMs). Let go sooner, the icon is added
        // from here (LiveDragController.Host.addHomeFromPlate).
        const val HOLD_MS = 600L

        val holdMs: Long get() = HoldDelay.wait(HOLD_MS)

        private const val ENTER_MS = 180L
    }
}
