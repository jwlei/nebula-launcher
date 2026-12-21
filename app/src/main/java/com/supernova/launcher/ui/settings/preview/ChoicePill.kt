package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.View
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.ui.SpokenRole

// Nebula: a two-way pill over a preview, as the Settings look preview's
// Light | Dark: the one shown marked in the accent, and a tap shows the
// other (Theme samples' light or dark, the App animation's speed). Its
// state is the view's, never a setting. Read from the start, so the first
// label leads in either direction.
internal class ChoicePill(context: Context) : View(context) {

    // Its two labels, read from the start.
    private var first = ""
    private var second = ""

    fun labels(first: String, second: String) {
        this.first = first
        this.second = second
        contentDescription = describe(showsSecond)
        requestLayout()
        invalidate()
    }

    // What it is drawn with: its plate, the shown label's ink, the other's,
    // and the mark under the shown one.
    data class Colors(val plate: Int, val ink: Int, val muted: Int, val accent: Int)

    var colors = Colors(PLATE, INK, MUTED, INK)
        set(value) {
            field = value
            invalidate()
        }

    // Whether the second label is the one shown.
    var showsSecond = false
        set(value) {
            field = value
            contentDescription = describe(value)
            invalidate()
        }

    // What a screen reader says for each state; what a tap does with the new one.
    var describe: (Boolean) -> String = { if (it) second else first }
    var onToggle: (Boolean) -> Unit = {}

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SP, resources.displayMetrics)
        textAlign = Paint.Align.CENTER
    }
    private val box = RectF()

    init {
        isClickable = true
        isFocusable = true
        SpokenRole.button(this)
        contentDescription = describe(false)
        setOnClickListener {
            showsSecond = !showsSecond
            onToggle(showsSecond)
        }
    }

    private fun widthOf(label: String): Float = text.measureText(label) + GAP_DP * density * 2

    // As wide as its labels, and tall enough to touch.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((widthOf(first) + widthOf(second)).toInt() + 1, (TOUCH_DP * density).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val height = PILL_DP * density
        val top = (this.height - height) / 2
        val radius = height / 2
        box.set(0f, top, width.toFloat(), top + height)
        paint.color = colors.plate
        canvas.drawRoundRect(box, radius, radius, paint)
        // The first label at the start: on the left, or the right in a
        // right-to-left language.
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val firstW = widthOf(first)
        val firstLeft = if (rtl) width - firstW else 0f
        val secondLeft = if (rtl) 0f else firstW
        val shownLeft = if (showsSecond) secondLeft else firstLeft
        box.set(shownLeft, top, shownLeft + if (showsSecond) widthOf(second) else firstW, top + height)
        paint.color = ColorUtils.setAlphaComponent(colors.accent, MARK_ALPHA)
        canvas.drawRoundRect(box, radius, radius, paint)
        val baseline = top + height / 2 - (text.ascent() + text.descent()) / 2
        text.color = if (showsSecond) colors.muted else colors.ink
        canvas.drawText(first, firstLeft + firstW / 2, baseline, text)
        text.color = if (showsSecond) colors.ink else colors.muted
        canvas.drawText(second, secondLeft + widthOf(second) / 2, baseline, text)
    }

    private companion object {
        const val TEXT_SP = 11f
        const val GAP_DP = 10f
        const val PILL_DP = 24f
        const val TOUCH_DP = 48f
        const val MARK_ALPHA = 0x40
        // On a picture of the wallpaper, as the Sample wallpaper label is.
        const val PLATE = 0x66000000
        const val INK = 0xFFFFFFFF.toInt()
        const val MUTED = 0xB3FFFFFF.toInt()
    }
}
