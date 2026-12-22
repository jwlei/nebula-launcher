package com.supernova.launcher.ui

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Nebula: where edit mode puts everything, worked out from the window and the
// heights its controls came to. Pure, in px, for tests. From the top: the bar
// with the title and Done, the page, the row under it (home page, dots,
// remove) and the bar of actions; with the layout locked, the padlock's panel
// between the last two. The controls keep their size: where height is short
// the page is what gets smaller.

// The window, its system bars and which way it reads.
internal class EditRoom(
    val width: Int,
    val height: Int,
    val bars: Bars,
    val density: Float,
    val rtl: Boolean = false
) {
    class Bars(val left: Int = 0, val top: Int = 0, val right: Int = 0, val bottom: Int = 0)

    fun dp(value: Int): Int = (value * density).roundToInt()

    // The widest a bar, a row or a panel is laid out at.
    fun controlWidth(maxDp: Int): Int =
        min(width - bars.left - bars.right - 2 * dp(SIDE_DP), dp(maxDp)).coerceAtLeast(0)

    // Too low a window for the bar of actions at its full height.
    val low: Boolean get() = height - bars.top - bars.bottom < dp(LOW_DP)

    private companion object {
        const val SIDE_DP = 16
        const val LOW_DP = 480
    }
}

// The controls' heights; panel is 0 while the layout is unlocked.
internal class EditHeights(val top: Int, val row: Int, val actions: Int, val panel: Int = 0)

// The small home screen: the window at scale, its corner at (left, top).
internal data class EditCard(val scale: Float, val left: Float, val top: Float) {

    // Part way (0 to 1) from this one to another.
    fun toward(to: EditCard, share: Float) = EditCard(
        scale + (to.scale - scale) * share, left + (to.left - left) * share, top + (to.top - top) * share
    )

    companion object {
        // The home screen as it is outside edit mode.
        val FULL = EditCard(1f, 0f, 0f)
    }
}

// A control's box in the window.
internal data class EditBox(val left: Int, val top: Int, val width: Int, val height: Int) {
    val bottom: Int get() = top + height
    val right: Int get() = left + width
}

internal class EditLayout(val card: EditCard, val row: EditBox, val actions: EditBox, val panel: EditBox?)

internal object EditArrange {

    // rowNeeds: the width the row's dots and buttons ask for.
    fun of(room: EditRoom, heights: EditHeights, rowNeeds: Int = 0): EditLayout {
        val stacked = stacked(room, heights, rowNeeds, tight = heights.panel > 0)
        val short = pageHeight(room, stacked) < room.dp(ROOMY_PAGE_DP)
        return when {
            !short -> stacked
            heights.panel > 0 && room.width - room.bars.left - room.bars.right >= room.dp(BESIDE_DP) ->
                beside(room, heights, rowNeeds)
            else -> stacked(room, heights, rowNeeds, tight = true)
        }
    }

    private fun pageHeight(room: EditRoom, layout: EditLayout): Int = (room.height * layout.card.scale).roundToInt()

    // One above the other.
    private fun stacked(room: EditRoom, heights: EditHeights, rowNeeds: Int, tight: Boolean): EditLayout {
        val gaps = if (tight) Gaps.TIGHT else Gaps.ROOMY
        val actions = actions(room, heights, gaps)
        val top = room.bars.top + room.dp(TOP_DP) + heights.top + room.dp(gaps.overPage)
        // What the page would be left with at the panel's full height; a
        // panel that takes too much of it is cut, and scrolls.
        val panelGap = if (heights.panel > 0) room.dp(PANEL_GAP_DP) else 0
        val free = actions.top - top - heights.row - room.dp(gaps.overRow + gaps.underRow) - panelGap
        val panel = min(heights.panel, max(0, free - room.dp(LEAST_PAGE_DP)))
        val rowTop = actions.top - panel - panelGap - room.dp(gaps.underRow) - heights.row
        val whole = EditBox(room.bars.left, top, room.width - room.bars.left - room.bars.right, 0)
        val card = card(room, whole.copy(height = rowTop - room.dp(gaps.overRow) - top))
        val panelBox = box(room, whole, actions.top - panelGap - panel, room.controlWidth(PANEL_DP), panel)
        return EditLayout(
            card, row(room, whole, card, EditBox(0, rowTop, rowNeeds, heights.row)), actions,
            panelBox.takeIf { heights.panel > 0 }
        )
    }

    // A wide, low window (a phone on its side): the panel at the end of the
    // page rather than under it.
    private fun beside(room: EditRoom, heights: EditHeights, rowNeeds: Int): EditLayout {
        val gaps = Gaps.TIGHT
        val actions = actions(room, heights, gaps)
        val top = room.bars.top + room.dp(TOP_DP) + heights.top + room.dp(gaps.overPage)
        val bottom = actions.top - room.dp(gaps.underRow)
        val width = room.dp(PANEL_BESIDE_DP)
        val side = room.dp(BESIDE_GAP_DP)
        val inside = room.width - room.bars.left - room.bars.right
        val panelLeft = if (room.rtl) room.bars.left + side else room.width - room.bars.right - side - width
        val pageLeft = if (room.rtl) panelLeft + width + side else room.bars.left
        val pages = EditBox(pageLeft, top, inside - width - 2 * side, 0)
        val rowTop = bottom - heights.row
        val card = card(room, pages.copy(height = rowTop - room.dp(gaps.overRow) - top))
        return EditLayout(
            card, row(room, pages, card, EditBox(0, rowTop, rowNeeds, heights.row)), actions,
            EditBox(panelLeft, top, width, min(heights.panel, max(0, bottom - top)))
        )
    }

    private fun actions(room: EditRoom, heights: EditHeights, gaps: Gaps): EditBox {
        val whole = EditBox(room.bars.left, 0, room.width - room.bars.left - room.bars.right, 0)
        val top = room.height - room.bars.bottom - room.dp(gaps.underActions) - heights.actions
        return box(room, whole, top, room.controlWidth(ACTIONS_DP), heights.actions)
    }

    // The page as large as its area lets it be, with room left at both sides
    // for the pages beside it.
    private fun card(room: EditRoom, area: EditBox): EditCard {
        val byHeight = area.height / room.height.coerceAtLeast(1).toFloat()
        val byWidth = area.width * PAGE_SHARE / room.width.coerceAtLeast(1)
        val scale = minOf(byHeight, byWidth, MAX_SCALE).coerceAtLeast(MIN_SCALE)
        return EditCard(
            scale,
            area.left + (area.width - room.width * scale) / 2,
            area.top + (area.height - room.height * scale) / 2
        )
    }

    // The row under the page: as wide as the page, but never too narrow for
    // its buttons, and wider for more dots.
    private fun row(room: EditRoom, area: EditBox, card: EditCard, asked: EditBox): EditBox {
        val width = maxOf((room.width * card.scale).roundToInt(), room.dp(ROW_DP), asked.width)
        return box(room, area, asked.top, min(width, min(room.controlWidth(ROW_MAX_DP), area.width)), asked.height)
    }

    // Centred in the area, in whole px.
    private fun box(room: EditRoom, area: EditBox, top: Int, width: Int, height: Int): EditBox =
        EditBox((area.left + (area.width - width) / 2).coerceIn(0, room.width), top, width, height)

    // The room between them, in dp.
    private enum class Gaps(val overPage: Int, val overRow: Int, val underRow: Int, val underActions: Int) {
        ROOMY(overPage = 12, overRow = 12, underRow = 22, underActions = 12),
        TIGHT(overPage = 4, overRow = 4, underRow = 4, underActions = 6)
    }

    const val TOP_DP = 6
    private const val PANEL_GAP_DP = 8

    // A page lower than this has the gaps round it cut.
    private const val ROOMY_PAGE_DP = 240

    // What a panel leaves of the page at least.
    private const val LEAST_PAGE_DP = 96

    // Wide enough for the panel beside the page.
    private const val BESIDE_DP = 560
    private const val PANEL_BESIDE_DP = 300
    private const val BESIDE_GAP_DP = 16

    const val ACTIONS_DP = 480
    const val PANEL_DP = 420
    private const val ROW_DP = 244
    private const val ROW_MAX_DP = 420

    private const val PAGE_SHARE = 0.72f
    private const val MAX_SCALE = 0.72f
    private const val MIN_SCALE = 0.05f
}
