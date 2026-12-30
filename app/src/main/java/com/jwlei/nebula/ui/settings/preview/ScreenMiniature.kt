package com.jwlei.nebula.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.RoundOutline
import com.jwlei.nebula.ui.dp
import kotlin.math.roundToInt

// Nebula: a whole screen in small: content is laid out at the screen's own
// size and drawn as large as fits, whole, with a phone's round corners and a
// thin line round it. One stop for a screen reader, and nothing in it is
// tapped.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class ScreenMiniature(
    context: Context,
    private val screenWidth: Int,
    private val screenHeight: Int,
    private val content: View
) : FrameLayout(context) {

    init {
        addView(content)
        val radius = context.dp(RADIUS_DP).toFloat()
        outlineProvider = RoundOutline(radius)
        clipToOutline = true
        foreground = GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            cornerRadius = radius
            setStroke(context.dp(LINE_DP), LINE)
        }
        contentDescription = context.getString(R.string.a11y_preview)
        content.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val scale = scale(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
        content.measure(
            MeasureSpec.makeMeasureSpec(screenWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(screenHeight, MeasureSpec.EXACTLY)
        )
        content.pivotX = 0f
        content.pivotY = 0f
        content.scaleX = scale
        content.scaleY = scale
        setMeasuredDimension((screenWidth * scale).roundToInt(), (screenHeight * scale).roundToInt())
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) =
        content.layout(0, 0, content.measuredWidth, content.measuredHeight)

    private fun scale(width: Int, height: Int): Float =
        minOf(width / screenWidth.toFloat(), height / screenHeight.toFloat(), 1f)

    private companion object {
        const val RADIUS_DP = 20
        const val LINE_DP = 1
        const val LINE = 0x66808080
    }
}
