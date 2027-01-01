package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout

// Nebula: the point on a ChoiceMenu that leads back to the button it came from,
// for one that a hold opens where several buttons stand side by side. It stands
// in the room round the card, against the card's edge.
@SuppressLint("ViewConstructor", "RtlHardcoded")
internal class MenuPointer private constructor(context: Context, color: Int, private val up: Boolean) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val path = Path()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val (base, tip) = if (up) h.toFloat() to 0f else 0f to h.toFloat()
        path.rewind()
        path.moveTo(0f, base)
        path.lineTo(w / 2f, tip)
        path.lineTo(w.toFloat(), base)
        path.close()
    }

    override fun onDraw(canvas: Canvas) = canvas.drawPath(path, paint)

    companion object {
        private const val WIDTH_DP = 20
        private const val HEIGHT_DP = 9

        // How far down the card moves for it to fit between: up, over its button.
        fun room(context: Context, shown: Boolean, below: Boolean): Int = when {
            !shown -> 0
            below -> context.dp(HEIGHT_DP)
            else -> -context.dp(HEIGHT_DP)
        }

        // room: what the card stands in, at its start. at: how far along the
        // card the button's middle is. up: the card is under it.
        fun add(room: FrameLayout, color: Int, at: Float, cardHeight: Int, up: Boolean) {
            val (width, height) = room.context.dp(WIDTH_DP) to room.context.dp(HEIGHT_DP)
            val pointer = MenuPointer(room.context, color, up)
            pointer.elevation = room.context.dp(OVER_DP).toFloat()
            room.addView(pointer, FrameLayout.LayoutParams(width, height, Gravity.TOP or Gravity.LEFT))
            pointer.translationX = at - width / 2f
            // A hair into the card, so no line shows between.
            pointer.translationY = if (up) 1f - height else cardHeight - 1f
        }

        // Over the card, which would else draw over that hair.
        private const val OVER_DP = 9
    }
}
