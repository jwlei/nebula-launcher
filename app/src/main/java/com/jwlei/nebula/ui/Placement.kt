package com.jwlei.nebula.ui

import android.graphics.Point
import android.graphics.PointF
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Where show() put the menu, so a row taken out can shrink it in place.
internal data class Placement(
    val left: Int, val top: Int, val height: Int, val above: Boolean, val maxHeight: Int
)

// The system bars and cutouts round the window the menu opens in.
internal fun barsRound(anchor: View): androidx.core.graphics.Insets = ViewCompat.getRootWindowInsets(anchor)?.getInsets(
    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
) ?: androidx.core.graphics.Insets.NONE

// The window over is in, between its bars.
internal fun roomIn(over: View): Rect {
    val window = over.rootView
    val bars = barsRound(over)
    return Rect(bars.left, bars.top, window.width - bars.right, window.height - bars.bottom)
}

// The middle of the window between its bars, and the menu's width there.
// pad: the room round it for its shadow.
internal fun centredIn(over: View, menu: View, pad: Int): Pair<Int, Placement> {
    val room = roomIn(over)
    val (width, height) = measureIn(room, menu, pad)
    return at(room.centerX() - width / 2, room.centerY() - height / 2, width, height, pad)
}

// The launcher's own window or a sheet's, not a card's, which is a panel in one.
internal val View.isApplicationWindow: Boolean
    get() = (layoutParams as? android.view.WindowManager.LayoutParams)?.type in
        android.view.WindowManager.LayoutParams.FIRST_APPLICATION_WINDOW..
        android.view.WindowManager.LayoutParams.LAST_APPLICATION_WINDOW

// The window a menu for the anchor opens in: the sheet it is in, which the
// launcher's own would put the menu under, or else the launcher's.
internal fun applicationWindow(context: android.content.Context, anchor: View): View =
    anchor.rootView.takeIf { it.isApplicationWindow }
        ?: (context as? android.app.Activity)?.window?.decorView ?: anchor

// With the middle of a part of it at press, as near as the room in the window
// lets it, and the menu's width there.
internal fun pressedIn(over: View, menu: View, pad: Int, press: Point, part: View): Pair<Int, Placement> {
    val room = roomIn(over).apply { inset(over.context.dp(EDGE_DP), over.context.dp(EDGE_DP)) }
    val (width, height) = measureIn(room, menu, pad)
    // Its parts have places only once it is laid out.
    menu.layout(0, 0, menu.measuredWidth, menu.measuredHeight)
    val middle = Rect(0, 0, part.width, part.height)
    (menu as ViewGroup).offsetDescendantRectToMyCoords(part, middle)
    return at(
        startUnder(press.x, middle.centerX() - pad, width, room.left..room.right),
        startUnder(press.y, middle.centerY() - pad, height, room.top..room.bottom),
        width, height, pad
    )
}

// A press in the window, within the menu placed there: where it grows from.
internal fun Placement.within(press: Point, width: Int) = PointF(
    (press.x - left).coerceIn(0, width).toFloat(), (press.y - top).coerceIn(0, height).toFloat()
)

// Where something size long starts, along one way of the room, for the point
// part along it to be at press.
internal fun startUnder(press: Int, part: Int, size: Int, room: IntRange): Int =
    (press - part).coerceIn(room.first, maxOf(room.first, room.last - size))

private fun measureIn(room: Rect, menu: View, pad: Int): Pair<Int, Int> {
    menu.measure(
        View.MeasureSpec.makeMeasureSpec(room.width() + pad * 2, View.MeasureSpec.AT_MOST),
        View.MeasureSpec.makeMeasureSpec(room.height() + pad * 2, View.MeasureSpec.AT_MOST)
    )
    return menu.measuredWidth - pad * 2 to menu.measuredHeight - pad * 2
}

private fun at(left: Int, top: Int, width: Int, height: Int, pad: Int) =
    width to Placement(left, top, height, above = false, maxHeight = height + pad * 2)

// How near the edge of its room a menu under a press may go.
private const val EDGE_DP = 4
