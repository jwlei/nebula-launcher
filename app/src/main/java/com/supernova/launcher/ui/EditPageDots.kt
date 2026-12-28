package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import kotlin.math.min
import kotlin.math.roundToInt

// Nebula: the home pages as dots in edit mode's row, the home page's a small
// house, the one in view in the accent. A screen reader hears "Page 2 of 4", and
// which is the home page.
class EditPageDots @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val house = ContextCompat.getDrawable(context, R.drawable.ic_edit_home)?.mutate()
    private var state = EditRowState(page = 0, pages = 1, home = 0, locked = false, maxPages = 1)

    // The state drawn: another than what is stored only while a page is dragged.
    private var dragged = state
    private var accent = Color.WHITE

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    internal fun show(state: EditRowState, accent: Int) {
        if (state.pages != this.state.pages) requestLayout()
        this.state = state
        dragged = state
        this.accent = accent
        contentDescription = if (state.onAddPage) {
            context.getString(R.string.add_page)
        } else {
            pageDescription(context, state.page, state.pages, state.home)
        }
        invalidate()
    }

    // The page in view is in the hand, over that place: drawn so until the next
    // show, or until it is over its own place again.
    internal fun showDragged(to: Int) {
        dragged = state.withMoved(to)
        invalidate()
    }

    // The width every dot at its full spacing asks for.
    val wantedWidth: Int get() = (state.pages * EditDots.SPACING_DP * density).roundToInt()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) = setMeasuredDimension(
        resolveSize(wantedWidth, widthMeasureSpec), getDefaultSize(suggestedMinimumHeight, heightMeasureSpec)
    )

    override fun onDraw(canvas: Canvas) {
        val dots = EditDots.of(dragged.pages, dragged.page, width.toFloat(), density)
        val start = (width - dots.count * dots.spacing) / 2 + dots.spacing / 2
        for (i in 0 until dots.count) {
            val along = start + i * dots.spacing
            val x = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - along else along
            val page = dots.first + i
            val color = if (page == dragged.page) accent else QUIET
            if (page == dragged.home) {
                drawHouse(canvas, x, dots.spacing, color)
            } else {
                drawDot(canvas, x, dots.spacing, color)
            }
        }
    }

    private fun drawDot(canvas: Canvas, x: Float, spacing: Float, color: Int) {
        paint.color = color
        canvas.drawCircle(x, height / 2f, min(DOT_DP * density, spacing * DOT_SHARE) / 2, paint)
    }

    private fun drawHouse(canvas: Canvas, x: Float, spacing: Float, color: Int) {
        val half = min(HOUSE_DP * density, spacing) / 2
        val middle = height / 2f
        house?.apply {
            setTint(ColorUtils.setAlphaComponent(color, OPAQUE))
            alpha = Color.alpha(color)
            setBounds(
                (x - half).roundToInt(), (middle - half).roundToInt(),
                (x + half).roundToInt(), (middle + half).roundToInt()
            )
            draw(canvas)
        }
    }

    private companion object {
        const val DOT_DP = 7f
        const val DOT_SHARE = 0.6f
        const val HOUSE_DP = 16f
        const val OPAQUE = 0xFF

        // A page out of view: white at 60%.
        const val QUIET = 0x99FFFFFF.toInt()
    }
}
