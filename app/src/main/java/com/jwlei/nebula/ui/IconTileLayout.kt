package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.jwlei.nebula.R
import com.jwlei.nebula.data.BlankIcon

// An app's or a folder's tile. It shows its press as the finger lands.
//
// Every tile is in something that scrolls (the home pages, a list), where
// Android holds a press back for 100ms in case the touch becomes a scroll. A
// quick tap is over by then: its press began with the click, and what the
// click builds kept it from being drawn. A touch that does become a scroll
// lets the press out when the scroll takes it.
//
// Only how the tile looks is early: the tap keeps Android's own timing, and
// the long-press too unless Settings has a time for it (HoldPress).
class IconTileLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr), HoldTimed {

    // Nebula: its long press, at the time set for it. By lazy: a super
    // constructor may ask before it is there.
    override val holdPress by lazy { HoldPress(this) }

    override fun performLongClick(): Boolean = !holdPress.waiting && super.performLongClick()

    override fun cancelLongPress() {
        super.cancelLongPress()
        holdPress.stop()
    }

    // A folder's: true as a finger lands on it, false as it lifts or a
    // scroll takes the touch. It gets the card's views ready (FolderParts).
    var onTouched: ((down: Boolean) -> Unit)? = null

    // Nebula: how it is set in its cells while it fills them, an item larger
    // than one or one being resized (WorkspaceCanvas.asCells); null while it
    // wraps its icon and label.
    private var arranged: TileArrangement? = null

    // Its icon and label for the cells it now has. From the canvas's measure,
    // ahead of its own.
    internal fun arrange(tile: TileArrangement.Tile, cell: TileArrangement.Cell, fit: WorkspaceCanvas.IconFit) {
        val label = findViewById<TextView>(R.id.label)
        val next = TileArrangement.of(tile, cell, labelled = label.isVisible)
        if (next == arranged) return
        arranged = next
        fit.apply(next.iconPx, cell.iconPx, next.labelRoomPx)
        orientation = if (next.beside) HORIZONTAL else VERTICAL
        gravity = if (next.beside) Gravity.START or Gravity.CENTER_VERTICAL else Gravity.CENTER
        val gap = resources.getDimensionPixelSize(R.dimen.icon_label_gap)
        findViewById<View>(R.id.icon).updateLayoutParams<LayoutParams> {
            marginStart = if (next.beside) next.startPx - paddingStart else 0
        }
        label.gravity = if (next.beside) Gravity.START or Gravity.CENTER_VERTICAL else Gravity.CENTER
        label.updateLayoutParams<LayoutParams> {
            width = if (next.beside) 0 else LayoutParams.MATCH_PARENT
            weight = if (next.beside) 1f else 0f
            topMargin = if (next.beside) 0 else gap
            marginStart = if (next.beside) resources.getDimensionPixelSize(R.dimen.space_sm) else 0
        }
    }

    // In its cells a second label line hangs below, as it does under an icon
    // of one cell (iconAnchorHeight), so the icons of a row share a line.
    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        if (arranged?.beside != false) return
        val hang = (measuredHeight - labelAnchorHeight(this, measuredHeight)) / 2
        if (hang > 0) for (i in 0 until childCount) getChildAt(i).offsetTopAndBottom(hang)
    }

    val fillsCells: Boolean get() = arranged != null

    // Nebula: an app's or a shortcut's, not a folder's: its transparent icon
    // is marked over all the cells it fills, not in its icon's place alone
    // (BlankCells, #19).
    var marksCells = false
    private val blankCells by lazy { BlankCells(this) }

    override fun dispatchDraw(canvas: Canvas) {
        val icon = findViewById<ImageView>(R.id.icon)
        val drawn = icon?.drawable
        if (icon != null && BlankIcon.isIn(drawn)) {
            val cells = marksCells && fillsCells
            BlankIcon.quiet(drawn, cells)
            if (cells && BlankIcon.Marks.shown) blankCells.draw(canvas, icon.width / BlankCells.SQUARES_ACROSS)
        }
        super.dispatchDraw(canvas)
    }

    // The click stays View's own.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (holdPress.onTouch(event)) return true
        val handled = super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> if (handled && isClickable) {
                isPressed = true
                onTouched?.invoke(true)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> onTouched?.invoke(false)
        }
        return handled
    }
}
