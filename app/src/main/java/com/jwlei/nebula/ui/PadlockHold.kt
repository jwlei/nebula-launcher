package com.jwlei.nebula.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import com.jwlei.nebula.R

// Nebula: a padlock that a hold opens, on LockPad's card and in edit mode: a
// ring fills round it for as long as the hold takes, the time an icon is held
// at the drawer's top to go home (HomeDropMark). Let go early it shakes and
// stays shut. A screen reader or a keyboard opens it with an ordinary click.
internal class PadlockHold(
    private val padlock: ImageView,
    private val motion: () -> Boolean,
    private val onOpened: () -> Unit
) {
    private val ring = HoldRing(padlock.resources.displayMetrics.density)
    private val open = Runnable(::opened)
    private var filling: ValueAnimator? = null
    private var held = false

    init {
        padlock.foreground = ring
        padlock.setOnClickListener { opened() }
        watch()
    }

    fun ink(color: Int) = ring.ink(color)

    // Shut again, for one that is shown more than once.
    fun reset() {
        held = false
        ring.filled = 0f
        padlock.setImageResource(R.drawable.ic_padlock)
    }

    // A finger's click would open it at once: only its hold does.
    @SuppressLint("ClickableViewAccessibility")
    private fun watch() = padlock.setOnTouchListener { _, ev ->
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> start()
            MotionEvent.ACTION_UP -> stop(shake = true)
            MotionEvent.ACTION_CANCEL -> stop(shake = false)
        }
        true
    }

    private fun start() {
        padlock.parent?.requestDisallowInterceptTouchEvent(true)
        held = true
        padlock.postDelayed(open, HomeDropMark.holdMs)
        if (!motion()) return
        filling = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = HomeDropMark.holdMs
            interpolator = null
            addUpdateListener { ring.filled = it.animatedValue as Float }
            start()
        }
    }

    private fun stop(shake: Boolean) {
        if (!held) return
        held = false
        padlock.removeCallbacks(open)
        filling?.cancel()
        ring.filled = 0f
        if (shake) refuse()
    }

    private fun refuse() {
        Haptics.drop(padlock, landed = false)
        if (!motion()) return
        val by = padlock.context.dp(SHAKE_DP).toFloat()
        ObjectAnimator.ofFloat(padlock, View.TRANSLATION_X, 0f, -by, by, -by, 0f).setDuration(SHAKE_MS).start()
    }

    private fun opened() {
        held = false
        padlock.removeCallbacks(open)
        ring.filled = 1f
        padlock.setImageResource(R.drawable.ic_lock_open)
        Haptics.drop(padlock, landed = true)
        onOpened()
    }

    private companion object {
        const val SHAKE_DP = 4
        const val SHAKE_MS = 220L
    }
}

// The ring inside the padlock's round edge: faint all round, strong as far as
// the hold has come.
private class HoldRing(density: Float) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = WIDTH_DP * density
    }

    var filled = 0f
        set(value) {
            field = value
            invalidateSelf()
        }

    fun ink(color: Int) {
        paint.color = color
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val edge = paint.strokeWidth
        val (w, h) = bounds.width().toFloat() to bounds.height().toFloat()
        val full = paint.alpha
        paint.alpha = (full * FAINT).toInt()
        canvas.drawArc(edge, edge, w - edge, h - edge, 0f, ROUND, false, paint)
        paint.alpha = full
        if (filled > 0f) canvas.drawArc(edge, edge, w - edge, h - edge, TOP, ROUND * filled, false, paint)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(filter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val WIDTH_DP = 3.5f
        const val FAINT = 0.28f
        const val ROUND = 360f
        const val TOP = -90f
    }
}
