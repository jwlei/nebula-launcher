package com.supernova.launcher.ui

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.FinePlacement
import com.supernova.launcher.data.FineReadout
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.theme.ResolvedSurface
import java.math.BigDecimal

// Nebula: Fine positioning's panel (FinePositioning). It is the long-press
// menu's plate (the POPUP surface's colours, corners, border and blur,
// through MenuPlate, at the menu style's corner radius and lift) and opens
// where that menu opened, beside the widget: a back chevron and a title,
// where the widget is in cells, and four arrows on plates in a cross. A tap
// on an arrow moves the widget a hundredth of a cell (FinePlacement.TAP), a
// hold a quarter, again and again while held (NudgeButton). Back and a tap
// outside close it.
class FinePositionPanel(
    private val activity: Activity,
    surface: ResolvedSurface,
    style: PopupMenuStyle,
    // Animations.factor; 0 and it neither grows in nor shrinks away.
    private val speed: Float,
    // Moves the widget by (dx, dy) steps.
    private val onNudge: (Int, Int) -> Unit
) {

    private val density = activity.resources.displayMetrics.density
    private val ink = surface.text
    // The back chevron's press ripple, round it as on a toolbar, and the
    // arrows', kept to their plates as on the menu's rows.
    private val ripple = TypedValue().also {
        activity.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, it, true)
    }.resourceId
    private val plateRipple = TypedValue().also {
        activity.theme.resolveAttribute(android.R.attr.selectableItemBackground, it, true)
    }.resourceId
    private val readout = TextView(activity).apply {
        setTextColor(ink)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, READOUT_SP)
        setPadding(dp(HEADER_START_DP), 0, dp(HEADER_START_DP), dp(GAP_DP))
        // In the middle, over the cross.
        gravity = Gravity.CENTER_HORIZONTAL
        // A screen reader says where the widget is now after each step.
        ViewCompat.setAccessibilityLiveRegion(this, ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE)
    }
    private val cross = FrameLayout(activity)

    // The plate: the long-press menu's slab, the shadow's gutter round it.
    private val plate = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(PAD_DP), dp(PAD_DP), dp(PAD_DP), dp(PAD_DP))
        MenuPlate.paint(this, surface, dp(cornerDp(style)).toFloat())
        elevation = ELEVATION_DP * density
        addView(header())
        addView(readout)
        addView(cross, LinearLayout.LayoutParams(dp(CROSS_DP), dp(CROSS_DP)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })
    }
    private val shadowRoom = FrameLayout(activity).apply {
        clipToPadding = false
        clipChildren = false
        val pad = dp(SHADOW_PAD_DP)
        setPadding(pad, pad, pad, pad)
        addView(plate)
        ViewCompat.setAccessibilityPaneTitle(this, activity.getString(R.string.fine_position))
    }

    // Focusable, unlike the long-press menu, which opens under a held
    // finger: this one opens from a tap on its row, so back closes it and a
    // tap outside only closes it.
    private val popup = PopupWindow(
        shadowRoom, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, true
    ).apply {
        setBackgroundDrawable(0.toDrawable())
        isOutsideTouchable = true
        // As the menu: the shadow's gutter may hang off the screen.
        isClippingEnabled = false
    }

    // Where the plate is, in the window: what the widget is kept from.
    private val placed = Rect()

    init {
        arrow(R.string.a11y_move_up, Gravity.TOP or Gravity.CENTER_HORIZONTAL, UP) { onNudge(0, -it) }
        arrow(R.string.a11y_move_left, Gravity.CENTER_VERTICAL or Gravity.LEFT, LEFT) { onNudge(-it, 0) }
        arrow(R.string.a11y_move_right, Gravity.CENTER_VERTICAL or Gravity.RIGHT, RIGHT) { onNudge(it, 0) }
        arrow(R.string.a11y_move_down, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, DOWN) { onNudge(0, it) }
    }

    val isShowing: Boolean get() = popup.isShowing

    fun setOnDismissListener(listener: () -> Unit) = popup.setOnDismissListener { listener() }

    fun dismiss() = popup.dismiss()

    // The widget's place in cells, as the panel reads it out: in hundredths
    // (FineReadout), so a tap changes it by exactly 0.01.
    fun showAt(x: Float, y: Float) {
        val locale = java.util.Locale.getDefault()
        fun read(at: Float) = "%.2f".format(locale, BigDecimal.valueOf(FineReadout.hundredths(at).toLong(), 2))
        readout.text = activity.getString(R.string.fine_position_readout, read(x), read(y))
    }

    // Opens beside `widget` (its rect in the window), as the long-press
    // menu does: below it, else above, else over it.
    fun show(anchor: View, widget: Rect) {
        val pad = dp(SHADOW_PAD_DP)
        shadowRoom.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        popup.width = shadowRoom.measuredWidth
        popup.height = shadowRoom.measuredHeight
        place(anchor, widget)
        (plate.background as? BackdropDrawable)?.let {
            com.supernova.launcher.ui.backdrop.BehindSurface.blurInto(listOf(it), anchor, activity)
        }
        val pivotY = if (placed.top >= widget.bottom) 0f else placed.height().toFloat()
        MenuMotion.show(popup, pad + placed.width() / 2f, pad + pivotY, speed) {
            popup.showAtLocation(activity.window.decorView, Gravity.NO_GRAVITY, placed.left - pad, placed.top - pad)
        }
        // As the long-press menu (SupernovaPopupMenu.speakOpened): a screen
        // reader goes on from the first arrow.
        val reader = activity.getSystemService(android.view.accessibility.AccessibilityManager::class.java)
        if (reader?.isTouchExplorationEnabled == true) cross.getChildAt(0)?.let(SpokenRole::readFrom)
    }

    // The widget moved to `widget`: the panel moves to its other side when
    // the widget would go under it, and stays put otherwise.
    fun keepClear(anchor: View, widget: Rect) {
        if (!popup.isShowing || !Rect.intersects(placed, widget)) return
        place(anchor, widget)
        val pad = dp(SHADOW_PAD_DP)
        popup.update(placed.left - pad, placed.top - pad, popup.width, popup.height)
    }

    private fun place(anchor: View, widget: Rect) {
        val pad = dp(SHADOW_PAD_DP)
        val width = popup.width - pad * 2
        val height = popup.height - pad * 2
        val window = anchor.rootView
        val bars = ViewCompat.getRootWindowInsets(anchor)?.getInsets(WindowInsetsCompat.Type.systemBars())
            ?: androidx.core.graphics.Insets.NONE
        val edge = dp(EDGE_DP)
        val usable = (bars.top + edge)..(window.height - bars.bottom - edge)
        val span = widget.top..widget.bottom
        val slot = MenuSide.of(span, usable, height, dp(GAP_DP), dp(MIN_SIDE_DP))
        val top = MenuSide.top(slot, span, usable, height, dp(GAP_DP))
        val leftmost = bars.left + edge
        val rightmost = maxOf(leftmost, window.width - bars.right - width - edge)
        val left = (widget.centerX() - width / 2).coerceIn(leftmost, rightmost)
        placed.set(left, top, left + width, top + height)
    }

    // The back chevron and the title.
    private fun header(): View = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(glyph(LEFT).apply {
            contentDescription = activity.getString(R.string.back)
            setOnClickListener { dismiss() }
        }, LinearLayout.LayoutParams(dp(BUTTON_DP), dp(BUTTON_DP)))
        addView(TextView(activity).apply {
            setText(R.string.move)
            isAllCaps = true
            letterSpacing = TITLE_SPACING
            typeface = Typeface.create(MEDIUM_FAMILY, Typeface.NORMAL)
            setTextColor(ink)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, TITLE_SP)
            SpokenRole.heading(this)
        })
    }

    // One of the cross's arrows, at `gravity`, moving by `nudge`'s steps.
    // Nebula: on a rounded plate, a tile of the menu's (MenuPlate.tile)
    // that deepens while held, the ripple over it and clipped to it.
    private fun arrow(label: Int, gravity: Int, turn: Float, nudge: (Int) -> Unit) {
        val button = glyph(turn).apply {
            contentDescription = activity.getString(label)
            background = GradientDrawable().apply {
                cornerRadius = dp(PLATE_CORNER_DP).toFloat()
                color = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()),
                    intArrayOf(MenuPlate.tile(ink, pressed = true), MenuPlate.tile(ink))
                )
            }
            foreground = plateRipple.takeIf { it != 0 }?.let(activity::getDrawable)
            clipToOutline = true
        }
        NudgeButton(button, activity.getString(R.string.fine_position_jump), nudge)
        cross.addView(button, FrameLayout.LayoutParams(dp(BUTTON_DP), dp(BUTTON_DP), gravity))
    }

    // The menu's chevron, turned to point the way it moves.
    private fun glyph(turn: Float) = ImageView(activity).apply {
        setImageResource(R.drawable.ic_chevron_down)
        imageTintList = ColorStateList.valueOf(ink)
        rotation = turn
        scaleType = ImageView.ScaleType.CENTER
        background = ripple.takeIf { it != 0 }?.let(activity::getDrawable)
        isClickable = true
        isFocusable = true
    }

    private fun dp(value: Int) = (value * density).toInt()

    private companion object {
        // The chevron points down; these turn it.
        const val DOWN = 0f
        const val LEFT = 90f
        const val UP = 180f
        const val RIGHT = 270f

        const val PAD_DP = 8
        const val HEADER_START_DP = 12
        const val GAP_DP = 4
        const val BUTTON_DP = 48
        // Nebula: the arrows' plates, their corners and the room between them.
        const val PLATE_CORNER_DP = 12
        const val PLATE_GAP_DP = 4
        const val CROSS_DP = BUTTON_DP * 3 + PLATE_GAP_DP * 2
        const val EDGE_DP = 8
        const val READOUT_SP = 14f
        const val TITLE_SP = 13f
        const val TITLE_SPACING = 0.08f
        const val MEDIUM_FAMILY = "sans-serif-medium"
        // The long-press menu's lift and gutter (SupernovaPopupMenu).
        const val ELEVATION_DP = 8
        const val SHADOW_PAD_DP = 22
        // The least room beside the widget it opens in (as MenuSide's callers).
        const val MIN_SIDE_DP = 96

        // The long-press menu's corners, by its style.
        const val BLOCK_CORNER_DP = 20
        const val PILL_CORNER_DP = 24
        const val ANDROID12_CORNER_DP = 28

        fun cornerDp(style: PopupMenuStyle): Int = when (style) {
            PopupMenuStyle.BLOCK -> BLOCK_CORNER_DP
            PopupMenuStyle.PILLS -> PILL_CORNER_DP
            PopupMenuStyle.ANDROID12 -> ANDROID12_CORNER_DP
        }
    }
}

// Nebula: one of Fine positioning's arrows. A tap nudges one step; held, it
// jumps a quarter of a cell, and again every REPEAT_MS while the finger
// stays down. A screen reader's long press (named `jump`) jumps once.
internal class NudgeButton(private val view: View, jump: CharSequence, private val nudge: (Int) -> Unit) {

    private val repeat = object : Runnable {
        override fun run() {
            nudge(FinePlacement.HOLD)
            view.postDelayed(this, REPEAT_MS)
        }
    }

    init {
        view.setOnClickListener { nudge(FinePlacement.TAP) }
        view.setOnLongClickListener {
            nudge(FinePlacement.HOLD)
            if (it.isPressed) it.postDelayed(repeat, REPEAT_MS)
            true
        }
        stopOnLift()
        ViewCompat.replaceAccessibilityAction(view, AccessibilityActionCompat.ACTION_LONG_CLICK, jump, null)
    }

    // The lift ends the repeat. Returns false: the view's own touch handling
    // (the tap, the hold) runs as ever.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun stopOnLift() = view.setOnTouchListener { touched, event ->
        val action = event.actionMasked
        if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
            touched.removeCallbacks(repeat)
        }
        false
    }

    private companion object {
        const val REPEAT_MS = 300L
    }
}
