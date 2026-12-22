package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.theme.WidgetRoom
import kotlin.math.roundToInt

// Nebula: the sizes in a widget's page's preview (WidgetPagePreview), in
// px: the widget's cell, the widget inside its margins in it, and how far
// the cell is shrunk to fit the preview.
internal object WidgetFit {

    data class Box(val width: Int, val height: Int)

    // Margins in px: at the sides, above, below.
    data class Room(val side: Int, val top: Int, val bottom: Int) {
        companion object {
            fun of(room: WidgetRoom, density: Float) = Room(
                (room.side * density).roundToInt(), (room.top * density).roundToInt(),
                (room.bottom * density).roundToInt()
            )
        }
    }

    // The view's size from the size last told to the widget (dp, the room
    // inside its padding at its zoom: WidgetSizing.laidOutSize); null when
    // none was told.
    fun reported(widthDp: Int, heightDp: Int, density: Float, scale: Float, padding: Box): Box? {
        if (widthDp <= 0 || heightDp <= 0) return null
        return Box(
            (widthDp * density * scale).roundToInt() + padding.width,
            (heightDp * density * scale).roundToInt() + padding.height
        )
    }

    // The box of the stack a widget's view is in, with this padding round it.
    fun stack(view: Box, inset: Int) = Box(view.width + 2 * inset, view.height + 2 * inset)

    // The cell round a widget's view, or its stack's, in these margins.
    fun cell(view: Box, room: Room) = Box(view.width + 2 * room.side, view.height + room.top + room.bottom)

    // The widget's view in its cell, in these margins: never below a pixel.
    fun inside(cell: Box, room: Room) = Box(
        (cell.width - 2 * room.side).coerceAtLeast(1),
        (cell.height - room.top - room.bottom).coerceAtLeast(1)
    )

    // How far the cell is shrunk to fit this room; never enlarged.
    fun scale(cell: Box, width: Int, height: Int): Float {
        if (minOf(cell.width, cell.height, width, height) <= 0) return 1f
        return minOf(1f, width / cell.width.toFloat(), height / cell.height.toFloat())
    }
}
