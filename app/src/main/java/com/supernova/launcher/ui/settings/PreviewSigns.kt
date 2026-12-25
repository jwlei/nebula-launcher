package com.supernova.launcher.ui.settings

import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import com.supernova.launcher.R
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.preview.PreviewPane
import com.supernova.launcher.ui.settings.preview.SampleLabel
import com.supernova.launcher.ui.settings.preview.ScreenPart

// Nebula: shows and says how the preview over a page's rows stands
// (PreviewStand): its arrow, what a screen reader and a keyboard are told its
// tap does, and what steps aside while it is folded.
// onTap: a tap that asks for this; onFold: the action that folds it.
internal class PreviewSigns(
    private val pane: PreviewPane,
    private val arrow: ImageButton,
    private val durationMs: (Long) -> Long,
    private val onTap: (PreviewAsk) -> Unit,
    private val onFold: () -> Unit
) {
    // A page just opened: its arrow is set, not turned.
    var fresh = true

    // Where the arrow was last sent; NaN before the first time.
    private var arrowTo = Float.NaN

    // What the preview's tap was last said to do, and its action that folds
    // it, null while it has none.
    private var tapSaid = PreviewAsk.NONE
    private var foldAction: Int? = null

    fun show(stand: PreviewStand) {
        turn(if (stand.arrowDown) 0f else UP)
        arrow.contentDescription = said(stand.onArrow)
        arrow.setOnClickListener { onTap(stand.onArrow) }
        // The strip takes every tap itself, and has no room for the label.
        pane.folded = stand.folded
        (pane.parent as? FrameLayout)?.let {
            SampleLabel.standAside(it, stand.folded)
            keepOffEdge(it)
        }
        offerFold(stand.folded)
        sayTap(stand.onTap)
    }

    // The arrow and the label keep off the wallpaper's edges, where it is
    // narrower than the card.
    private fun keepOffEdge(frame: FrameLayout) {
        val part = pane.screenPart
        val left = part?.left ?: 0f
        val right = part?.let { pane.width - it.right } ?: 0f
        val rtl = pane.layoutDirection == View.LAYOUT_DIRECTION_RTL
        SampleLabel.keepOffEdge(frame, if (rtl) right else left)
        val shift = ScreenPart.shift(if (rtl) left else right, pane.context.dp(PreviewFold.ROOM_DP).toFloat())
        arrow.translationX = if (rtl) shift else -shift
    }

    // The arrow turns over as the settings rows' folds turn theirs
    // (ChevronTurn).
    private fun turn(degrees: Float) {
        // Already there or on its way.
        if (degrees == arrowTo) return
        arrowTo = degrees
        arrow.animate().cancel()
        val ms = if (!fresh && pane.isLaidOut) durationMs(PreviewSize.DURATION_MS) else 0L
        if (ms > 0L) {
            arrow.animate().rotation(degrees).setDuration(ms).setInterpolator(Motion.OUT).start()
        } else {
            arrow.rotation = degrees
        }
    }

    // On an open preview always, as a tap on it and the arrow mostly do
    // something else.
    private fun offerFold(folded: Boolean) {
        val preview = pane.getChildAt(0) ?: return
        val offered = foldAction
        if (folded && offered != null) {
            ViewCompat.removeAccessibilityAction(preview, offered)
            foldAction = null
        } else if (!folded && offered == null) {
            foldAction = ViewCompat.addAccessibilityAction(preview, said(PreviewAsk.FOLD)) { _, _ ->
                onFold()
                true
            }
        }
    }

    // A screen reader, and a keyboard, have the tap while it does anything.
    private fun sayTap(ask: PreviewAsk) {
        val preview = pane.getChildAt(0) ?: return
        if (ask == tapSaid) return
        tapSaid = ask
        val click = AccessibilityActionCompat.ACTION_CLICK
        if (ask == PreviewAsk.NONE) {
            preview.setOnClickListener(null)
            preview.isClickable = false
            ViewCompat.removeAccessibilityAction(preview, click.id)
        } else {
            preview.setOnClickListener { onTap(ask) }
            ViewCompat.replaceAccessibilityAction(preview, click, said(ask), null)
        }
    }

    private fun said(ask: PreviewAsk): String = pane.context.getString(
        when (ask) {
            PreviewAsk.OPEN -> R.string.preview_unfold
            PreviewAsk.ENLARGE -> R.string.preview_enlarge
            PreviewAsk.SHRINK -> R.string.preview_make_smaller
            PreviewAsk.FOLD, PreviewAsk.NONE -> R.string.preview_fold
        }
    )

    private companion object {
        const val UP = 180f
    }
}
