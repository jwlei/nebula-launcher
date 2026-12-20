package com.supernova.launcher.ui.settings

import android.animation.ValueAnimator
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import androidx.core.content.edit
import com.supernova.launcher.R
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.dp

// Nebula: the preview over a page's rows. It opens with the page, and its
// chevron (bottom right) folds it up to a strip with the top of the preview
// still in it, and opens it again. With Collapse previews on scroll on, a
// scroll down the rows folds it too, unless its pin holds it open, and
// scrolling back to the top opens it again; opening it by its chevron
// after a scroll folded it pins it, as that is asking to keep it.
// The pin shows only while the setting is on and the preview is open.
class PreviewFold(
    private val pane: View,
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

    // Folded by a scroll, not by its chevron.
    private var foldedByScroll = false
    private var running: ValueAnimator? = null

    // Where the chevron was last sent; NaN before the first time.
    private var chevronTo = Float.NaN

    // The pane changed height since the rows last scrolled. That moves the
    // list under a finger that is still down, which the list reads as a
    // drag the other way: a scroll that is the fold's own echo, not the
    // user's, and answering it would fold and open in turn.
    private var resized = false

    init {
        chevron.setOnClickListener { if (open) fold(byScroll = false) else unfold(byUser = true) }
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

    // The rows scrolled by dy (down positive). atTop: back at their first
    // row, where a preview the scroll folded opens again; one folded by its
    // chevron stays as it was put.
    fun onScrolled(dy: Int, atTop: Boolean) {
        if (resized) {
            resized = false
            return
        }
        val holds = !open || pinned || !autoCollapse(context)
        if (dy > 0 && !holds) fold(byScroll = true)
        val back = dy < 0 && atTop
        if (back && !open && foldedByScroll) unfold(byUser = false)
    }

    // A bar on the page moved: its preview shows what it does.
    fun show() {
        if (!open) unfold(byUser = false)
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
        val width = View.MeasureSpec.makeMeasureSpec(pane.width, View.MeasureSpec.EXACTLY)
        pane.measure(width, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        animateTo(pane.measuredHeight, then = ViewGroup.LayoutParams.WRAP_CONTENT)
        showButtons(turn = true)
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
        resized = true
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

        // The chevron's corner of the card, from its bottom edge: its 36dp
        // and its 8dp margin (activity_settings.xml). What is drawn along
        // the bottom keeps above it (the dock's preview, #36).
        const val ROOM_DP = 44

        // Collapse previews on scroll: off unless turned on, the previews
        // staying open.
        fun autoCollapse(context: Context): Boolean =
            context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_AUTO_COLLAPSE, false)

        fun setAutoCollapse(context: Context, on: Boolean) =
            context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE)
                .edit { putBoolean(KEY_AUTO_COLLAPSE, on) }
    }
}
