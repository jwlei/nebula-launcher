package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.view.children
import androidx.core.view.isGone
import androidx.core.view.marginEnd
import androidx.core.view.marginStart

// Nebula: the drawer's search bar: the magnifier, the text and the buttons at
// its end. With Search by index and Sort among those or beside the bar, a
// narrow screen left the text a few dp: its buttons then stand closer, the
// icons as large as ever, until the text has room again.
class SearchPill @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    LinearLayout(context, attrs) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED) {
            fit(MeasureSpec.getSize(widthMeasureSpec) - paddingStart - paddingEnd)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun fit(inside: Int) {
        // The magnifier comes first.
        val rest = children.drop(1).filterNot { it.isGone }.toList()
        val buttons = rest.filterIsInstance<ImageView>()
        if (buttons.isEmpty()) return
        val taken = fixedWidth(getChildAt(0)) + (rest - buttons.toSet()).sumOf(::fixedWidth)
        val width = buttonWidth(
            inside - taken, buttons.size,
            text = context.dp(TEXT_DP), least = context.dp(LEAST_DP), full = context.dp(SearchBarButtons.BUTTON_DP)
        )
        val pad = (width - context.dp(ICON_DP)) / 2
        for (button in buttons) {
            // The padding too: the Sort button is put back with what it had.
            if (button.layoutParams.width == width && button.paddingLeft == pad) continue
            button.layoutParams.width = width
            button.setPadding(pad, button.paddingTop, pad, button.paddingBottom)
        }
    }

    // What a child takes whatever is left: of the text, only its margins.
    private fun fixedWidth(child: View): Int {
        val params = child.layoutParams as LayoutParams
        val own = when {
            params.weight > 0f -> 0
            params.width >= 0 -> params.width
            else -> {
                val any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
                child.measure(any, any)
                child.measuredWidth
            }
        }
        return own + child.marginStart + child.marginEnd
    }

    companion object {
        private const val TEXT_DP = 48
        private const val LEAST_DP = 24
        private const val ICON_DP = 20

        // room: what the text and the buttons (count) share.
        fun buttonWidth(room: Int, count: Int, text: Int, least: Int, full: Int): Int =
            ((room - text) / count).coerceIn(least, full)
    }
}
