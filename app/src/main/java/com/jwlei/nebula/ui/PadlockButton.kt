package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

// Nebula: a padlock that a hold opens, on LockPad's card and in edit mode. It
// sinks in under the finger, a ring fills round it and a glow grows out past the
// finger for as long as the hold takes, which is the time an icon is held at the
// drawer's top to go home (HomeDropMark), and the shackle springs open at the
// end. Let go early, the ring runs back and it shakes. A screen reader or a
// keyboard opens it with an ordinary click.
class PadlockButton @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val face = PadlockFace()
    private val motion = PadlockMotion(this, face)

    // Animations.factor.
    var speed: () -> Float by motion::speed

    // Once it has been seen to open.
    var onOpened: () -> Unit = {}

    private val opens = Runnable(::open)
    private val done = Runnable { onOpened() }
    private var held = false
    private var opened = false

    init {
        SpokenRole.button(this)
        setOnClickListener { open() }
    }

    fun wear(plate: Int, ink: Int) {
        face.wear(plate, ink)
        invalidate()
    }

    // Shut again, for one that is shown more than once.
    fun reset() {
        removeCallbacks(opens)
        removeCallbacks(done)
        motion.stop()
        face.shut()
        held = false
        opened = false
        invalidate()
    }

    // A finger's click would open it at once: only its hold does.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> press()
            MotionEvent.ACTION_UP -> letGo(early = true)
            MotionEvent.ACTION_CANCEL -> letGo(early = false)
        }
        return true
    }

    private fun press() {
        if (opened) return
        parent?.requestDisallowInterceptTouchEvent(true)
        held = true
        postDelayed(opens, HomeDropMark.holdMs)
        motion.press()
    }

    private fun letGo(early: Boolean) {
        if (!held) return
        held = false
        removeCallbacks(opens)
        motion.back()
        if (!early) return
        Haptics.drop(this, landed = false)
        motion.shake()
    }

    private fun open() {
        if (opened) return
        opened = true
        held = false
        removeCallbacks(opens)
        Haptics.drop(this, landed = true)
        postDelayed(done, motion.open())
    }

    // Closed under the finger, or while it opens: nothing is unlocked.
    override fun onDetachedFromWindow() {
        reset()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) = face.draw(canvas, width)
}
