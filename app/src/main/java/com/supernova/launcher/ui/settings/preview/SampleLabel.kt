package com.supernova.launcher.ui.settings.preview

import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.PreviewKind

// Nebula: the pinned preview at the top of a Settings page stands on the
// bundled sample wallpaper (SampleWallpaper) while Nebula keeps no picture of
// the person's own, and says so in a small label. A tap on it says what makes
// the preview show the real wallpaper: the picture blur takes, which needs
// the accessibility service and no new permission; its button goes there
// (captureWallpaper: the service's explanation, or the picture itself once it
// is on). A picture of an earlier wallpaper is the person's own, and is not
// labelled (BackdropAge.outdated tells it apart, where the phone says).
object SampleLabel {

    // The previews that stand on the wallpaper's picture, or the sample in
    // its place (SettingsPreviewView.stageBackdrop, ThemeSamples). Before
    // Android 11 there is no picture: the window's own wallpaper shows
    // through them instead, and only the Theme samples draw the sample, with
    // no blur to turn on there.
    private val onPicture = setOf(
        PreviewKind.ICON_ROW, PreviewKind.HOME, PreviewKind.WIDGETS, PreviewKind.DOCK, PreviewKind.FOLDER,
        PreviewKind.SEARCH_BAR, PreviewKind.LIST, PreviewKind.THEME, PreviewKind.FEED, PreviewKind.ICONS,
        PreviewKind.EDIT
    )

    // pictured: the phone can take a picture. kept: one is kept.
    fun shows(kind: PreviewKind?, pictured: Boolean, kept: Boolean): Boolean =
        kind in onPicture && pictured && !kept

    // useMine: what the explanation's button does.
    fun bind(frame: FrameLayout, kind: PreviewKind?, useMine: () -> Unit) {
        val context = frame.context
        val shown = shows(kind, Backdrop.supported(), Backdrop.saved(context) != null)
        val label: View? = frame.findViewWithTag<View>(TAG) ?: if (shown) add(frame, useMine) else null
        val aside = label?.visibility == View.INVISIBLE
        label?.visibility = if (!shown) View.GONE else if (aside) View.INVISIBLE else View.VISIBLE
        (label?.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
            params.gravity = gravity(kind)
            params.marginStart = if (kind == PreviewKind.HOME) 0 else context.dp(SIDE_DP)
            label.layoutParams = params
            label.translationY = context.dp(EDGE_DP).toFloat() * when (kind) {
                PreviewKind.DOCK -> 1
                // Over what its search bar says.
                PreviewKind.FEED -> -1
                else -> 0
            }
        }
    }

    // Nebula: out of the way while the preview is folded to a strip, which it
    // would cover, and whose taps open it (PreviewFold).
    fun standAside(frame: FrameLayout, folded: Boolean) {
        val label = frame.findViewWithTag<View>(TAG)?.takeIf { it.visibility != View.GONE } ?: return
        label.visibility = if (folded) View.INVISIBLE else View.VISIBLE
    }

    // Nebula: on the wallpaper or beside it where that is narrower than the
    // card, not across its edge. room: the card's on that side of it.
    fun keepOffEdge(frame: FrameLayout, room: Float) {
        val label = frame.findViewWithTag<View>(TAG) ?: return
        val side = frame.context.dp(SIDE_DP)
        val shift = ScreenPart.shift(room, (2 * side + label.measuredWidth).toFloat())
        label.translationX = if (frame.layoutDirection == View.LAYOUT_DIRECTION_RTL) -shift else shift
    }

    // Nebula: where the label stands. Top start, but on the Home strip the
    // status bar's clock is there (StatusBand), so it takes the bar's empty
    // middle: clear of the clock and the battery, above the icons, and away
    // from the arrow and the page dots along the bottom. On the dock's it is
    // at the foot across from the arrow, in the same room under the icons
    // (PreviewFold.ROOM_DP), which reach to the top.
    fun gravity(kind: PreviewKind?): Int = when (kind) {
        PreviewKind.HOME -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        PreviewKind.DOCK -> Gravity.BOTTOM or Gravity.START
        else -> Gravity.TOP or Gravity.START
    }

    private fun add(frame: FrameLayout, useMine: () -> Unit): TextView {
        val context = frame.context
        val pill = GradientDrawable().apply {
            cornerRadius = context.dp(PILL_DP).toFloat()
            setColor(PILL_COLOR)
        }
        val label = TextView(context).apply {
            tag = TAG
            setText(R.string.sample_wallpaper_label)
            setTextColor(android.graphics.Color.WHITE)
            textSize = TEXT_SP
            gravity = Gravity.CENTER
            // 48dp to touch, the pill drawn inside it.
            minHeight = context.dp(TOUCH_DP)
            val side = context.dp(SIDE_DP)
            setPadding(side, 0, side, 0)
            background = InsetDrawable(pill, 0, context.dp(INSET_DP), 0, context.dp(INSET_DP))
            setOnClickListener { explain(this, useMine) }
        }
        // Placed for its preview by bind.
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        )
        frame.addView(label, params)
        return label
    }

    private fun explain(anchor: View, useMine: () -> Unit) {
        MaterialAlertDialogBuilder(anchor.context)
            .setTitle(R.string.sample_wallpaper_title)
            .setMessage(R.string.sample_wallpaper_message)
            .setPositiveButton(R.string.sample_wallpaper_use_mine) { _, _ -> useMine() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private const val TAG = "nebula-sample-label"
    private const val PILL_COLOR = 0x66000000
    private const val PILL_DP = 12
    private const val TOUCH_DP = 48
    private const val INSET_DP = 12

    // This much nearer the card's edge the pill is 4dp from it, level with
    // the arrow's disc.
    private const val EDGE_DP = 8
    private const val SIDE_DP = 10
    private const val TEXT_SP = 12f
}
