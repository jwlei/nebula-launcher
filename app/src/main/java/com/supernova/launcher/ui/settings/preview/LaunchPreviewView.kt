package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.view.animation.Transformation
import android.widget.FrameLayout
import com.supernova.launcher.R
import com.supernova.launcher.ui.LaunchAnimation
import com.supernova.launcher.ui.PressScale
import kotlin.math.sin

// The App animation picker's preview (#260): a mini home page whose icon
// is tapped and opens a mini app in the chosen style, which then closes, on
// a loop. The styles the launcher hands the system as window animations of
// its own (Slide up, Blink, Slide left) play from the same anim resources;
// the ones the system builds from the icon (Reveal, Zoom) and the
// launcher's own (Circle, Adaptive icon) are drawn to their curves
// (LaunchStage). It shows what each style asks for: a phone's own system
// may play its own open animation instead (One UI does for most).
// Built in code with its icons, never from a layout. Nebula: it plays at
// the speeds an open has on this phone, the launcher's own part at the
// Animation speed set and the system's animator scale, the system's part at
// its transition animation scale; when either is not normal, a pill in its
// corner plays it at normal speed instead.
@android.annotation.SuppressLint("ViewConstructor")
internal class LaunchPreviewView(
    context: Context,
    icons: List<Drawable>,
    columns: Int,
    // The tapped app's colour: Circle's fill and the mini app's bar; null
    // when it has none.
    appColor: Int?,
    // The speeds an open plays at here.
    private val speeds: LaunchPreviewTime.Speeds = LaunchPreviewTime.Speeds.NORMAL_SPEEDS
) : FrameLayout(context) {

    private val home = MotionPreviewParts.page(context, icons, columns)
    // The icon that is tapped: the second one, clear of the box's corner.
    private val target: View? = ((home.getChildAt(0) as? ViewGroup)?.getChildAt(0) as? ViewGroup)
        ?.let { row -> row.getChildAt(minOf(1, row.childCount - 1)) }
    private val stage = LaunchStage(this, home, target, appColor)

    private var style = LaunchAnimation.ADAPTIVE_ICON
    private var enter: Animation? = null
    private var exit: Animation? = null
    // Time into an anim-resource open, or -1 when none is playing.
    private var openElapsed = -1L
    // The speeds shown: the phone's, or normal by the pill.
    private var shown = speeds
    // On the wall's clock: each part is stretched by its own scale.
    private val clock = PreviewClock(this, ::onFrame, systemScaled = false)

    init {
        setStaticTransformationsEnabled(true)
        stage.speeds = speeds
        stage.reset()
        // The mini page says nothing to a screen reader; the pill does.
        home.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        if (LaunchPreviewTime.offersNormal(speeds)) {
            // Your speed | Normal speed: which the launcher's own part plays at.
            val pill = ChoicePill(context)
            pill.labels(
                context.getString(R.string.launch_preview_your_speed),
                context.getString(R.string.launch_preview_normal_speed)
            )
            pill.describe = { normal ->
                context.getString(if (normal) R.string.launch_preview_at_normal else R.string.launch_preview_at_yours)
            }
            pill.showsSecond = false
            pill.onToggle = { normal: Boolean ->
                shown = if (normal) LaunchPreviewTime.Speeds.NORMAL_SPEEDS else speeds
                stage.speeds = shown
                replay()
            }
            // Clear of the box's round corner.
            val edge = (PILL_EDGE_DP * resources.displayMetrics.density).toInt()
            addView(pill, LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply { marginEnd = edge })
        }
    }

    // Nebula: Open from icon as set (ui/OpenFromIcon): off, Adaptive icon
    // lifts its icon first and nothing settles on the way back.
    var openFromIcon: Boolean by stage::fromIcon

    // Nebula: Home steps back as set (ui/HomeStepsBack).
    var homeStepsBack: Boolean
        get() = stage.behind.stepsBack
        set(value) {
            stage.behind.stepsBack = value
        }

    fun show(style: LaunchAnimation) {
        this.style = style
        val (enterRes, exitRes) = when (style) {
            LaunchAnimation.SLIDE_UP -> R.anim.launch_slide_up_enter to R.anim.launch_slide_up_exit
            LaunchAnimation.BLINK -> R.anim.launch_blink_enter to R.anim.launch_blink_exit
            LaunchAnimation.SLIDE_LEFT -> R.anim.launch_slide_left_enter to R.anim.launch_slide_left_exit
            else -> 0 to 0
        }
        enter = enterRes.takeIf { it != 0 }?.let { AnimationUtils.loadAnimation(context, it) }
        exit = exitRes.takeIf { it != 0 }?.let { AnimationUtils.loadAnimation(context, it) }
        sizeAnimations()
        replay()
    }

    fun replay() {
        openElapsed = -1
        stage.reset()
        if (isAttachedToWindow) clock.restart()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        clock.restart()
    }

    override fun onDetachedFromWindow() {
        clock.stop()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        sizeAnimations()
    }

    private fun sizeAnimations() {
        if (width == 0) return
        enter?.apply { initialize(width, height, width, height); startTime = 0 }
        exit?.apply { initialize(width, height, width, height); startTime = 0 }
    }

    // The window anims play on this view's own clock, not the animation
    // framework's, so the system's animation scale can't skip them.
    override fun getChildStaticTransformation(child: View, t: Transformation): Boolean {
        val animation = when {
            openElapsed < 0 -> null
            child === stage.window -> enter
            child === home -> exit
            else -> null
        }
        animation?.let {
            t.clear()
            it.getTransformation(openElapsed, t)
        }
        return animation != null
    }

    private fun targetRect(): Rect? = target?.takeIf { it.width > 0 }?.let { view ->
        // The icon's own square, centred in its wider cell.
        val side = minOf(view.width, view.height)
        val left = (view.width - side) / 2
        val top = (view.height - side) / 2
        Rect(left, top, left + side, top + side).also { offsetDescendantRectToMyCoords(view, it) }
    }

    private fun onFrame(elapsed: Long) {
        // The open is given as long as its slower part takes.
        val openMs = LaunchPreviewTime.scaled(OPEN_MS.toFloat(), shown.slowest).coerceAtMost(OPEN_MOST_MS)
        val closeAt = OPEN_AT + openMs + HOLD_MS
        val closeMs = stage.closeMs
        val t = elapsed % (closeAt + closeMs + REST_MS)
        openElapsed = -1
        stage.reset()
        val icon = targetRect() ?: return
        when {
            t < IDLE_MS -> Unit
            t < OPEN_AT -> {
                // The tap: the icon dips and comes back.
                stage.reset(1f - PRESS_DEPTH * sin(Math.PI * (t - IDLE_MS) / PRESS_MS).toFloat())
            }
            t < closeAt -> {
                stage.behind.out(style, LaunchPreviewTime.atNormal(t - OPEN_AT, stage.speeds.own), icon)
                open(t - OPEN_AT, icon)
            }
            t < closeAt + closeMs -> {
                stage.open(style, DONE_MS, icon)
                stage.behind.back(style, LaunchPreviewTime.atNormal(t - closeAt, stage.speeds.own), icon)
                stage.closing(style, t - closeAt)
            }
            else -> Unit
        }
        invalidate()
    }

    private fun open(o: Long, icon: Rect) {
        if (enter != null) {
            stage.window.visibility = VISIBLE
            // The window anims are the system's to play, at its scale.
            openElapsed = LaunchPreviewTime.atNormal(o, shown.system).coerceAtMost(DONE_MS.toFloat()).toLong()
        } else {
            stage.open(style, o, icon)
        }
    }

    private companion object {
        const val IDLE_MS = 700L
        const val PRESS_MS = 160L
        const val OPEN_AT = IDLE_MS + PRESS_MS
        // Long enough for the slowest style, Blink (300ms out, then 240ms in).
        const val OPEN_MS = 600L
        const val HOLD_MS = 900L
        const val REST_MS = 90L
        // The longest an open is waited for, however slow the phone is set.
        const val OPEN_MOST_MS = 6000L
        // Past the end of any open: everything in its place.
        const val DONE_MS = 60_000L
        // As far as a pressed icon really dips.
        const val PRESS_DEPTH = 1f - PressScale.ICON_PRESSED
        const val PILL_EDGE_DP = 8
        const val WRAP = LayoutParams.WRAP_CONTENT
    }
}
