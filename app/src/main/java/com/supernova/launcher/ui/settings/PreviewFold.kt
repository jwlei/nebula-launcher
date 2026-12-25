package com.supernova.launcher.ui.settings

import android.animation.ValueAnimator
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.ImageButton
import androidx.core.content.edit
import com.supernova.launcher.R
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.preview.PreviewPane

// Nebula: the preview over a page's rows. It opens with the page; its chevron
// (bottom right) or a swipe up on it folds it to a strip with the top of the
// preview still in it, and the chevron or a swipe down opens it. With Fold
// previews on scroll on, a scroll down the rows folds it too, unless its pin
// holds it open, and coming to rest back at the top opens it (FoldOnScroll);
// opening it by its chevron after a scroll folded it pins it, as that asks to
// keep it. The first fold by a scroll says where that is set. The pin shows
// only while the setting is on and the preview is open.
class PreviewFold(
    private val pane: PreviewPane,
    private val chevron: ImageButton,
    private val pin: ImageButton,
    // A base duration through the launcher's animation settings
    // (Animations.duration): 0 and it folds at once.
    private val durationMs: (Long) -> Long
) {
    private val context: Context get() = pane.context

    var open = true
        private set

    // Held open however the rows scroll, for this visit to the page.
    var pinned = false
        set(value) {
            field = value
            showButtons()
        }

    private var foldedByScroll = false
    private var running: ValueAnimator? = null

    // Where the chevron was last sent; NaN before the first time.
    private var chevronTo = Float.NaN

    private val scroll = FoldOnScroll()

    init {
        val turn = { if (open) fold(byScroll = false) else unfold(byUser = true) }
        chevron.setOnClickListener { turn() }
        pane.onSwipe = { way -> if (open == (way == PreviewSwipe.Way.UP)) turn() }
        pin.setOnClickListener { pinned = !pinned }
    }

    // A new page: open at once.
    fun reset(pinned: Boolean) {
        running?.cancel()
        open = true
        foldedByScroll = false
        this.pinned = pinned
        setHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
        showButtons()
    }

    // The rows scrolled by dy (down positive). room: how far they can
    // scroll in all. With no more than folding makes room for, they would
    // fit once it folded, and spring back to the top under a folded preview.
    fun onScrolled(dy: Int, room: Int) {
        val freed = pane.height - context.dp(FOLDED_DP)
        val canFold = open && !pinned && autoCollapse(context) && room > freed
        if (scroll.scrolled(dy, canFold, busy = keeping || moving) == FoldOnScroll.Ask.FOLD) {
            fold(byScroll = true)
            hintOnce()
        }
    }

    // The rows began to move or came to rest; atTop: at their first row,
    // where a preview a scroll folded opens again. One folded by its
    // chevron stays as it was put.
    fun onMoved(resting: Boolean, atTop: Boolean) {
        val ask = scroll.moved(resting, atTop, canOpen = !open && foldedByScroll)
        if (ask == FoldOnScroll.Ask.OPEN) unfold(byUser = false)
    }

    // Once ever, the first time a scroll folds a preview: it can be kept open.
    private fun hintOnce() {
        val state = context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE)
        if (state.getBoolean(KEY_FOLD_HINT, false)) return
        state.edit { putBoolean(KEY_FOLD_HINT, true) }
        android.widget.Toast.makeText(context, R.string.preview_fold_hint, android.widget.Toast.LENGTH_LONG).show()
    }

    // The page's own scrolling, which keeps a row in place, is under way: no
    // reason to fold.
    internal var keeping = false

    // Still folding or opening; whether it opens with no frames in between
    // (animations off); and how much taller it is then.
    val moving: Boolean get() = running?.isRunning == true
    val opensAtOnce: Boolean get() = durationMs(DURATION_MS) <= 0L
    val growth: Int get() = openHeight - pane.height

    // A bar on the page moved, or another row changed: its preview shows what
    // it does. keep: scrolls that row back into view, called with the list
    // laid out under each step of the opening.
    fun show(keep: (() -> Unit)? = null) {
        if (open) return
        unfold(byUser = false)
        if (keep == null) return
        pane.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                keeping = true
                if (open) keep()
                keeping = false
                if (!open || !moving) pane.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }

    private fun fold(byScroll: Boolean) {
        open = false
        foldedByScroll = byScroll
        animateTo(context.dp(FOLDED_DP))
        showButtons(turn = true)
    }

    private fun unfold(byUser: Boolean) {
        if (byUser && foldedByScroll && autoCollapse(context)) {
            pinned = true
        }
        open = true
        foldedByScroll = false
        animateTo(openHeight, then = ViewGroup.LayoutParams.WRAP_CONTENT)
        showButtons(turn = true)
    }

    private val openHeight: Int
        get() {
            val width = View.MeasureSpec.makeMeasureSpec(pane.width, View.MeasureSpec.EXACTLY)
            pane.measure(width, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            return pane.measuredHeight
        }

    private fun animateTo(height: Int, then: Int = height) {
        running?.cancel()
        val ms = durationMs(DURATION_MS)
        if (ms <= 0L || !pane.isLaidOut) {
            setHeight(then)
            return
        }
        running = ValueAnimator.ofInt(pane.height, height).apply {
            duration = ms
            // Nebula: it is on screen and only changes size.
            interpolator = Motion.MOVE
            addUpdateListener { setHeight(it.animatedValue as Int) }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    if (running === animation) setHeight(then)
                }
            })
            start()
        }
    }

    private fun setHeight(height: Int) {
        val params = pane.layoutParams
        if (params.height == height) return
        params.height = height
        pane.layoutParams = params
    }

    // turn: the chevron turns over as the pane folds or opens, as the
    // settings rows' folds turn theirs (ChevronTurn); otherwise it is set.
    private fun showButtons(turn: Boolean = false) {
        val degrees = if (open) UP else 0f
        // Already there or on its way: a pin tapped meanwhile leaves it be.
        if (degrees != chevronTo) {
            chevronTo = degrees
            chevron.animate().cancel()
            val ms = if (turn && pane.isLaidOut) durationMs(DURATION_MS) else 0L
            if (ms > 0L) {
                chevron.animate().rotation(degrees).setDuration(ms).setInterpolator(Motion.OUT).start()
            } else {
                chevron.rotation = degrees
            }
        }
        chevron.contentDescription = context.getString(if (open) R.string.preview_fold else R.string.preview_unfold)
        pin.visibility = if (open && autoCollapse(context)) View.VISIBLE else View.GONE
        pin.setImageResource(if (pinned) R.drawable.ic_pin_on else R.drawable.ic_pin)
        pin.contentDescription = context.getString(if (pinned) R.string.preview_unpin else R.string.preview_pin)
    }

    companion object {
        private const val FOLDED_DP = 56
        private const val DURATION_MS = Motion.MEDIUM_MS
        private const val UP = 180f
        private const val KEY_AUTO_COLLAPSE = "preview_auto_collapse"
        private const val KEY_FOLD_HINT = "preview_fold_hint_shown"

        // The chevron's corner of the card, from its bottom edge: its 36dp
        // and its 8dp margin (activity_settings.xml). What is drawn along
        // the bottom keeps above it (the dock's preview, #36).
        const val ROOM_DP = 44

        // Fold previews on scroll: on unless turned off, the rows
        // having the screen once they are scrolled.
        fun autoCollapse(context: Context): Boolean =
            context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_AUTO_COLLAPSE, true)

        fun setAutoCollapse(context: Context, on: Boolean) =
            context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE)
                .edit { putBoolean(KEY_AUTO_COLLAPSE, on) }
    }
}
