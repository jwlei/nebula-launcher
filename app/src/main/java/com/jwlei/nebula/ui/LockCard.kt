package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Point
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.jwlei.nebula.R

// Nebula: LockPad's card: a padlock to hold, which lock it is, and a tick for
// whether that goes on again as Nebula is left. Shown under a press, the padlock
// is what comes under the finger, so the card turns to suit: near a side of the
// screen the words go beside the padlock, towards the middle, and low on it the
// tick goes over them.
@SuppressLint("ViewConstructor")
class LockCard(
    context: Context,
    private val ink: Int,
    // The menu's colour under it, for the padlock's plate: solid, where the card
    // itself lets what is behind it through.
    surface: Int,
    said: String,
    relocks: Boolean
) : LinearLayout(context) {

    val padlock = PadlockButton(context).apply {
        contentDescription = context.getString(R.string.desktop_unlock)
        wear(MenuPlate.solidTile(surface, ink), ColorUtils.setAlphaComponent(ink, OPAQUE_ALPHA))
        layoutParams = LayoutParams(context.dp(PADLOCK_DP), context.dp(PADLOCK_DP))
    }

    private val lines = listOf(
        line(said, TITLE_SP, strong = true),
        line(context.getString(R.string.lock_pad_hold), SAID_SP)
    )
    private val words = LinearLayout(context).apply {
        orientation = VERTICAL
        layoutParams = ownSize()
        lines.forEach { addView(it, ownSize(side = 0)) }
    }
    private val head = LinearLayout(context).apply { layoutParams = ownSize(side = 0) }
    private val tick = CheckBox(context).apply {
        setText(R.string.desktop_auto_relock)
        isChecked = relocks
        setTextColor(ink)
        buttonTintList = ColorStateList.valueOf(ink)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, SAID_SP)
        maxWidth = context.dp(WIDEST_DP)
        minHeight = context.dp(TOUCH_DP)
        layoutParams = ownSize()
    }

    val relocksAgain: Boolean get() = tick.isChecked

    init {
        orientation = VERTICAL
        val edge = context.dp(EDGE_DP)
        setPadding(edge, edge, edge, edge)
        arrange(PadlockSide.MIDDLE, low = false)
    }

    // press: on the screen. over: a view of the window the menu is placed in.
    fun showUnder(press: Point, menu: NebulaPopupMenu, over: View) {
        val origin = IntArray(2).also(over.rootView::getLocationOnScreen)
        val at = Point(press.x - origin[0], press.y - origin[1])
        val room = roomIn(over)
        measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED)
        arrange(
            PadlockSide.of(at.x, measuredWidth, room.left..room.right),
            low = at.y + measuredHeight - context.dp(PADLOCK_DP) / 2 > room.bottom
        )
        menu.showUnder(at, padlock, over)
    }

    private fun arrange(side: PadlockSide, low: Boolean) {
        val middle = side == PadlockSide.MIDDLE
        val rtl = resources.configuration.layoutDirection == LAYOUT_DIRECTION_RTL
        // As the card is read, which is from the right in some languages.
        val first = if (middle) !low else (side == PadlockSide.LEFT) != rtl
        val towards = if (middle) Gravity.CENTER_HORIZONTAL else if (first) Gravity.START else Gravity.END
        gravity = towards
        words.gravity = towards
        lines.forEach {
            it.gravity = towards
            it.maxWidth = context.dp(if (middle) WIDEST_DP else BESIDE_DP)
        }
        head.orientation = if (middle) VERTICAL else HORIZONTAL
        head.gravity = if (middle) Gravity.CENTER_HORIZONTAL else Gravity.CENTER_VERTICAL
        head.fill(if (first) listOf(padlock, words) else listOf(words, padlock))
        fill(if (low) listOf(tick, head) else listOf(head, tick))
    }

    private fun LinearLayout.fill(views: List<View>) {
        removeAllViews()
        views.forEach(::addView)
    }

    // A line says how wide the card is. Told to fill it, as a column's views are
    // unless asked otherwise, it has no say, and its height is another width's.
    private fun ownSize(side: Int = SIDE_DP) =
        LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginStart = context.dp(side)
            marginEnd = context.dp(side)
        }

    private fun line(said: CharSequence, sp: Float, strong: Boolean = false) = TextView(context).apply {
        text = said
        setTextColor(ink)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        if (strong) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private companion object {
        // With the room its glow takes round it.
        const val PADLOCK_DP = 96
        const val EDGE_DP = 4
        const val SIDE_DP = 12
        const val TOUCH_DP = 48
        const val WIDEST_DP = 260
        const val BESIDE_DP = 160
        const val TITLE_SP = 16f
        const val SAID_SP = 14f
        const val OPAQUE_ALPHA = 0xFF
    }
}

// Where across its card the padlock is, to come under a press there on the screen.
internal enum class PadlockSide {
    MIDDLE, LEFT, RIGHT;

    companion object {
        // card: how wide it is with the padlock in its middle. room: the screen's.
        fun of(press: Int, card: Int, room: IntRange): PadlockSide = when {
            press - card / 2 >= room.first && press + card / 2 <= room.last -> MIDDLE
            press * 2 < room.first + room.last -> LEFT
            else -> RIGHT
        }
    }
}
