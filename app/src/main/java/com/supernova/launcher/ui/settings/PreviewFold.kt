package com.supernova.launcher.ui.settings

import android.animation.ValueAnimator
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import androidx.core.content.edit
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp

// Nebula: the preview over a page's rows. It opens with the page, and its
// chevron (bottom right) folds it up to a strip with the top of the preview
// still in it, and opens it again. With Collapse previews on scroll on, a
// scroll down the rows folds it too, unless its pin holds it open; opening
// it again after a scroll folded it pins it, as that is asking to keep it.
// The pin shows only while the setting is on and the preview is open.
class PreviewFold(
    private val pane: View,
    private val chevron: ImageButton,
    private val pin: ImageButton,
    private val animates: () -> Boolean
) {
    private val context: Context get() = pane.context

    var open = true
        private set

    // Held open however the rows scroll.
    var pinned = false
        set(value) {
            field = value
            showButtons()
        }

    // The pin wants keeping (the page's, SettingsActivity).
    var onPinned: ((Boolean) -> Unit)? = null

    // Folded by a scroll, not by its chevron.
    private var foldedByScroll = false
    private var running: ValueAnimator? = null

    init {
        chevron.setOnClickListener { if (open) fold(byScroll = false) else unfold(byUser = true) }
        pin.setOnClickListener {
            pinned = !pinned
            onPinned?.invoke(pinned)
        }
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

    // The rows scrolled by dy (down positive).
    fun onScrolled(dy: Int) {
        val holds = !open || pinned || !autoCollapse(context)
        if (dy > 0 && !holds) fold(byScroll = true)
    }

    // A bar on the page moved: its preview shows what it does.
    fun show() {
        if (!open) unfold(byUser = false)
    }

    private fun fold(byScroll: Boolean) {
        open = false
        foldedByScroll = byScroll
        animateTo(context.dp(FOLDED_DP))
        showButtons()
    }

    private fun unfold(byUser: Boolean) {
        if (byUser && foldedByScroll && autoCollapse(context)) {
            pinned = true
            onPinned?.invoke(true)
        }
        open = true
        foldedByScroll = false
        val width = View.MeasureSpec.makeMeasureSpec(pane.width, View.MeasureSpec.EXACTLY)
        pane.measure(width, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        animateTo(pane.measuredHeight, then = ViewGroup.LayoutParams.WRAP_CONTENT)
        showButtons()
    }

    private fun animateTo(height: Int, then: Int = height) {
        running?.cancel()
        if (!animates() || !pane.isLaidOut) {
            setHeight(then)
            return
        }
        running = ValueAnimator.ofInt(pane.height, height).apply {
            duration = DURATION_MS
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

    private fun showButtons() {
        chevron.rotation = if (open) UP else 0f
        chevron.contentDescription = context.getString(if (open) R.string.preview_fold else R.string.preview_unfold)
        pin.visibility = if (open && autoCollapse(context)) View.VISIBLE else View.GONE
        pin.setImageResource(if (pinned) R.drawable.ic_pin_on else R.drawable.ic_pin)
        pin.contentDescription = context.getString(if (pinned) R.string.preview_unpin else R.string.preview_pin)
    }

    companion object {
        private const val FOLDED_DP = 56
        private const val DURATION_MS = 220L
        private const val UP = 180f
        private const val KEY_AUTO_COLLAPSE = "preview_auto_collapse"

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
