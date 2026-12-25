package com.supernova.launcher.ui

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider

// Nebula: the part of a folder's card that shows while it opens with nothing
// in it scaled: from a square the icon's size to all of it, its width (across)
// and its height (down) each on its own. In the card's px.
internal data class FolderCut(
    val left: Float, val top: Float, val right: Float, val bottom: Float, val cornerPx: Float,
    // How far the card is moved from where it rests: a card on the row beside
    // its icon starts with its nearest edge over the icon.
    val shiftX: Float, val shiftY: Float
) {
    // The icon's box from the card's top left corner at rest.
    data class Icon(val left: Float, val top: Float, val side: Float)

    // The card, and the corners it ends with.
    data class Whole(val width: Float, val height: Float, val cornerPx: Float)

    private data class Edge(val from: Float, val to: Float, val shift: Float)

    companion object {
        // An icon's corners, as a share of its side.
        private const val ICON_CORNER = 0.315f

        fun of(icon: Icon, card: Whole, across: Float, down: Float): FolderCut {
            val x = edge(icon.left, icon.side, card.width, across)
            val y = edge(icon.top, icon.side, card.height, down)
            return FolderCut(
                x.from, y.from, x.to, y.to, mix(icon.side * ICON_CORNER, card.cornerPx, down), x.shift, y.shift
            )
        }

        // One way of it: the icon's stretch, or as near to it as the card
        // reaches, out to the card's.
        private fun edge(icon: Float, iconSide: Float, size: Float, at: Float): Edge {
            val side = iconSide.coerceAtMost(size)
            val nearest = icon.coerceIn(0f, size - side)
            val shift = icon + (iconSide - side) / 2 - nearest
            return Edge(mix(nearest, 0f, at), mix(nearest + side, size, at), shift * (1f - at))
        }
    }
}

// The card cut to that, as its outline: its shadow and its blur follow.
internal class FolderCardCut(private val card: View, private val icon: FolderIconPlace, private val cornerPx: Float) {

    private var cut = FolderCut(0f, 0f, 0f, 0f, 0f, 0f, 0f)
    private var clips = false

    private val outline = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRoundRect(
                cut.left.toInt(), cut.top.toInt(), cut.right.toInt(), cut.bottom.toInt(), cut.cornerPx
            )
        }
    }

    fun clip() {
        clips = true
        card.outlineProvider = outline
        card.clipToOutline = true
    }

    // The card's own background shapes it again.
    fun unclip() {
        clips = false
        card.outlineProvider = ViewOutlineProvider.BACKGROUND
        card.clipToOutline = false
    }

    // restX, restY: the card's translation at rest.
    fun show(across: Float, down: Float, restX: Float, restY: Float) {
        val from = FolderCut.Icon(
            icon.x - icon.side / 2 - card.left - restX, icon.y - icon.side / 2 - card.top - restY, icon.side
        )
        cut = FolderCut.of(
            from, FolderCut.Whole(card.width.toFloat(), card.height.toFloat(), cornerPx), across, down
        )
        card.translationX = restX + cut.shiftX
        card.translationY = restY + cut.shiftY
        if (clips) card.invalidateOutline()
    }
}
