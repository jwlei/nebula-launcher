package com.supernova.launcher.ui

import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.data.LauncherPrefs

// Nebula: Open drawer by letter (GestureAction.DRAWER_LETTERS). The finger
// that swiped on the home screen goes on, without lifting, along the letters
// of the drawer it opened, from wherever on the screen it is. This is that
// touch from the swipe to the lift; what it does to the drawer is
// DrawerLetterHold's.
internal class LetterHold(private val column: Column) {

    interface Column {
        // The open drawer has been laid out. Before that its list can't be
        // taken to a letter, and would stay at its top.
        val ready: Boolean

        // y: the finger's height in the window. False with no letters there.
        fun holdAt(y: Float): Boolean

        // flick: the finger was gone at once, so it asked for the drawer
        // rather than for a letter.
        fun letGo(flick: Boolean)
    }

    // OVER: the letters are let go of with the finger still on the screen.
    // The drawer's views never saw it land, so the rest is kept from them.
    private enum class Stage { NONE, WAITING, HOLDING, OVER }

    private var stage = Stage.NONE
    private var y: Float? = null
    private var startedAt = 0L

    // From the swipe to the lift, let go of early or not.
    val underFinger: Boolean get() = stage != Stage.NONE

    private val active: Boolean get() = stage == Stage.WAITING || stage == Stage.HOLDING

    fun begin() {
        stage = Stage.WAITING
        y = null
    }

    // True for an event of the touch, which nothing else is to see.
    fun onTouch(action: Int, y: Float, time: Long): Boolean {
        val ours = stage != Stage.NONE && action != MotionEvent.ACTION_DOWN
        when (action) {
            MotionEvent.ACTION_MOVE -> if (active) moveTo(y, time)
            MotionEvent.ACTION_UP -> end(flick = time - startedAt < FLICK_MS)
            // A second finger, a new touch, or one the system took.
            else -> end()
        }
        if (action in STREAM_ENDS) stage = Stage.NONE
        return ours
    }

    private fun moveTo(y: Float, time: Long) {
        if (this.y == null) startedAt = time
        this.y = y
        aim()
    }

    // The letter level with the finger. After each layout pass too: the first
    // is when the letters are there to hold, and a finger may be still.
    fun aim() {
        val at = y ?: return
        if (stage == Stage.HOLDING || (stage == Stage.WAITING && column.ready)) {
            stage = if (column.holdAt(at)) Stage.HOLDING else Stage.WAITING
        }
    }

    // The finger lifts, or the drawer or the screen goes from under it.
    fun end(flick: Boolean = false) {
        if (!active) return
        stage = Stage.OVER
        y = null
        column.letGo(flick)
    }

    companion object {
        // From the swipe being recognised to the lift.
        const val FLICK_MS = 120L

        private val STREAM_ENDS =
            setOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL)

        // The finger's height in the window as one in the column. tops: the
        // column's own top in its parent, its parent's, and so on up. The
        // drawer opens by moving and scaling as it is drawn, which these don't
        // count, so it is the letter's place once the drawer is at rest.
        fun onColumn(y: Float, tops: Sequence<Int>): Float = y - tops.sum()
    }
}

// Nebula: the drawer's side of it. Letters that aren't set to show (no
// scroller, or the plain bar) are borrowed for the one touch.
internal class DrawerLetterHold(
    private val scroller: AlphabetScrollerView,
    private val list: RecyclerView,
    private val prefs: () -> LauncherPrefs,
    // Has the scrollbar and the letters show, or not, as they now should.
    private val showScrollers: () -> Unit
) : LetterHold.Column {

    private val hold = LetterHold(this)

    private var borrowed = false

    // How far down the list was as the drawer opened.
    private var openedAt: Int? = null

    private val putBack = Runnable {
        if (borrowed) {
            borrowed = false
            scroller.look = scroller.look.copy(hideAtRest = prefs().drawerAlphabetAutoHide)
            showScrollers()
        }
    }

    init {
        val laidOut = ViewTreeObserver.OnGlobalLayoutListener { hold.aim() }
        scroller.watchTreeWhileInWindow(
            add = { addOnGlobalLayoutListener(laidOut) },
            remove = { removeOnGlobalLayoutListener(laidOut) }
        )
    }

    // Whether the list has a scroller, and whether that is the letters: as
    // set, or the letters while they are borrowed.
    fun scrollerOn(prefs: LauncherPrefs): Boolean = borrowed || prefs.drawerFastScroller

    fun lettersOn(prefs: LauncherPrefs): Boolean = borrowed || AlphabetLook.lettered(prefs)

    // Whether the finger that opened the drawer is still its letters' own: no
    // keyboard comes up under it, or after it.
    val underFinger: Boolean get() = hold.underFinger

    // The drawer is about to open under a finger. A list with no letters to
    // go by opens as it always does.
    fun begin() {
        val prefs = prefs()
        if (prefs.drawerStyle == DrawerStyle.PAGED_GRID || !DrawerLetters.lettered(prefs)) return
        // Letters borrowed a moment ago may still be on their way out.
        scroller.removeCallbacks(putBack)
        putBack.run()
        borrowed = !(scrollerOn(prefs) && lettersOn(prefs))
        if (borrowed) {
            // They come and go with the wave.
            scroller.look = scroller.look.copy(hideAtRest = true)
            showScrollers()
        }
        openedAt = null
        hold.begin()
    }

    fun onTouch(event: MotionEvent): Boolean = hold.onTouch(event.actionMasked, event.y, event.eventTime)

    fun end() = hold.end()

    override val ready: Boolean
        get() = scroller.isShown && !scroller.isLayoutRequested && !list.isLayoutRequested

    override fun holdAt(y: Float): Boolean {
        if (openedAt == null) openedAt = list.computeVerticalScrollOffset()
        val tops = generateSequence<View>(scroller) { it.parent as? View }.map { it.top }
        return scroller.holdAt(LetterHold.onColumn(y, tops))
    }

    override fun letGo(flick: Boolean) {
        scroller.letGo()
        val top = openedAt
        if (flick && top != null) (list.layoutManager as? DrawerLayoutManager)?.scrollToOffset(top)
        if (borrowed) scroller.postDelayed(putBack, scroller.animationMs(PUT_BACK_MS))
    }

    private companion object {
        // The wave is in by then (AlphabetScrollerView.SWELL_MS).
        const val PUT_BACK_MS = 200L
    }
}
