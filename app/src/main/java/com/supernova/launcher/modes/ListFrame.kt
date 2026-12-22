package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.view.isVisible
import com.supernova.launcher.ui.dp

// Nebula: the List launcher as it stands on a home screen. One piece, moved
// and resized as a whole like a widget: the shelf (the favorites and every
// app) fills it, the letters run down one side, the search button sits
// under them. The whole list's background is drawn by the shelf
// (ListBackgrounds), so the shelf goes in first, under the other two.
@SuppressLint("ViewConstructor") // Only ever made in code.
class ListFrame(
    context: Context,
    val shelf: ListPiece,
    val letters: LettersPiece,
    val search: SearchPiece
) : HomePieceFrame(context) {

    // Back in sight: the launcher back in front, or the list's page turned to.
    var onShown: () -> Unit = {}

    private var arranged = Arrangement()

    init {
        for (piece in listOf(shelf, letters, search)) {
            addView(piece)
            // Each piece knows where it has nothing of its own to hold; held
            // there, the whole frame lifts.
            piece.onHold = { onHold(this) }
        }
    }

    // The pieces hold for it.
    override fun holdsAt(x: Float, y: Float): Boolean = false

    fun arrange(list: HomeList) {
        val next = Arrangement(list.letters.onLeft, list.letters.width, list.search.shown)
        if (next == arranged) return
        arranged = next
        search.isVisible = next.search
        requestLayout()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) onShown()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        val parts = ListFrameParts.of(width, height, dp(arranged.columnDp), dp(SEARCH_DP), arranged.search)
        shelf.measure(exactly(parts.shelfWidth), exactly(height))
        letters.measure(exactly(parts.column), exactly(parts.lettersHeight))
        search.measure(exactly(parts.column), exactly(parts.searchHeight))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val width = right - left
        val height = bottom - top
        val parts = ListFrameParts.of(width, height, dp(arranged.columnDp), dp(SEARCH_DP), arranged.search)
        val columnLeft = if (arranged.onLeft) 0 else width - parts.column
        val shelfLeft = if (arranged.onLeft) parts.column else 0
        shelf.layout(shelfLeft, 0, shelfLeft + parts.shelfWidth, height)
        letters.layout(columnLeft, 0, columnLeft + parts.column, parts.lettersHeight)
        search.layout(columnLeft, parts.lettersHeight, columnLeft + parts.column, height)
    }

    private fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size.coerceAtLeast(0), MeasureSpec.EXACTLY)

    private data class Arrangement(val onLeft: Boolean = false, val columnDp: Int = 64, val search: Boolean = true)

    private companion object {
        const val SEARCH_DP = 64
    }
}

// How the frame's room is shared, in pixels: kept apart from the view so
// it can be tested. The column takes at most a third of the width, the
// search button at most a third of the height.
internal data class ListFrameParts(
    val column: Int,
    val shelfWidth: Int,
    val lettersHeight: Int,
    val searchHeight: Int
) {
    companion object {
        fun of(width: Int, height: Int, column: Int, search: Int, searchShown: Boolean): ListFrameParts {
            val columnWidth = column.coerceIn(0, width / MAX_SHARE)
            val searchHeight = if (searchShown) search.coerceIn(0, height / MAX_SHARE) else 0
            return ListFrameParts(columnWidth, width - columnWidth, height - searchHeight, searchHeight)
        }

        private const val MAX_SHARE = 3
    }
}
