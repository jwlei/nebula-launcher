package com.supernova.launcher.ui.settings.preview

import android.animation.TimeInterpolator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import com.supernova.launcher.R
import com.supernova.launcher.ui.CardPlace
import com.supernova.launcher.ui.CardSpot
import com.supernova.launcher.ui.IconLanding
import com.supernova.launcher.ui.IconLift
import com.supernova.launcher.ui.LaunchAnimation
import com.supernova.launcher.ui.LaunchCard
import com.supernova.launcher.ui.LaunchPrelude
import com.supernova.launcher.ui.Motion
import kotlin.math.hypot
import kotlin.math.max

// The App animation preview's actors over its mini home page - the
// circle, the mini app and the lifted icon - and how each style the
// launcher or the system draws from the icon moves them at a time into the
// open (LaunchPreviewView keeps the clock and the anim-resource styles).
// Nebula: Circle and Adaptive icon move on the launcher's own curves and
// timeline (LaunchPrelude, IconLift), at the launcher's speed; what the
// system plays, at the system's (LaunchPreviewTime.Speeds).
internal class LaunchStage(
    private val host: FrameLayout,
    home: View,
    private val target: View?,
    // The tapped app's colour, null when it has none: Circle then fills
    // white, as the launcher does.
    appColor: Int?
) {
    private val context: Context = host.context
    private val density = context.resources.displayMetrics.density
    private val targetIcon = (target as? ImageView)?.drawable
    private val landing = target?.let(::IconLanding)
    private val circle = CircleView(context, appColor ?: Color.WHITE)
    // Nebula: Icon to card's and Rising card's card, its icon the lifted one.
    private val card = CardView(context, appColor ?: Color.WHITE)
    val window: FrameLayout = appWindow(appColor ?: context.getColor(R.color.textSecondary))
    private val liftSize = (MotionPreviewParts.ICON_DP * density).toInt().toFloat()
    private val lift = ImageView(context).apply {
        targetIcon?.constantState?.newDrawable(context.resources)?.mutate()?.let(::setImageDrawable)
        scaleType = ImageView.ScaleType.FIT_CENTER
        pivotX = 0f
        pivotY = 0f
    }
    // Nebula: what the page behind them all does itself.
    val behind = HomeStage(host, home, target)
    private val placed = RectF()
    private val from = RectF()

    // How long each part takes against normal speed.
    var speeds = LaunchPreviewTime.Speeds.NORMAL_SPEEDS

    // Nebula: Open from icon, for Adaptive icon (ui/OpenFromIcon).
    var fromIcon = true

    // Nebula: the icon settles at the launcher's speed (LaunchPrelude), so
    // the way back lasts that long, and never less than the app's fade.
    private val settleMs: Long get() = LaunchPreviewTime.scaled(IconLanding.SETTLE_MS.toFloat(), speeds.own)
    val closeMs: Long get() = if (fromIcon) maxOf(FADE_OUT_MS.toLong(), settleMs) else FADE_OUT_MS.toLong()

    private val decelerate = DecelerateInterpolator(DECELERATE)
    private val accelerateCubic = AccelerateInterpolator(ACCELERATE_CUBIC)

    init {
        val match = FrameLayout.LayoutParams.MATCH_PARENT
        host.addView(home, FrameLayout.LayoutParams(match, match))
        host.addView(circle, FrameLayout.LayoutParams(match, match))
        host.addView(card, FrameLayout.LayoutParams(match, match))
        host.addView(window, FrameLayout.LayoutParams(match, match))
        val size = (MotionPreviewParts.ICON_DP * density).toInt()
        host.addView(lift, FrameLayout.LayoutParams(size, size))
    }

    // Everything at rest: the home page alone, its tapped icon at `press`
    // of its size.
    fun reset(press: Float = 1f) {
        behind.reset()
        listOf(window, circle, card, target).forEach { view ->
            view ?: return@forEach
            view.alpha = 1f
            view.scaleX = 1f
            view.scaleY = 1f
            view.translationX = 0f
            view.translationY = 0f
            view.clipBounds = null
        }
        lift.alpha = 1f
        window.pivotX = 0f
        window.pivotY = 0f
        window.visibility = View.INVISIBLE
        lift.visibility = View.INVISIBLE
        circle.radius = 0f
        circle.visibility = View.INVISIBLE
        card.visibility = View.INVISIBLE
        target?.scaleX = press
        target?.scaleY = press
    }

    // `o` ms into the open of a style drawn here.
    fun open(style: LaunchAnimation, o: Long, icon: Rect) {
        window.visibility = View.VISIBLE
        when (style) {
            LaunchAnimation.ADAPTIVE_ICON -> adaptive(o, icon)
            LaunchAnimation.CIRCLE -> circle(o, icon)
            LaunchAnimation.ICON_CARD, LaunchAnimation.RISING_CARD -> LaunchCard.of(style)?.let { card(it, o, icon) }
            LaunchAnimation.ZOOM, LaunchAnimation.NEIGHBOURS_PART ->
                scaleUp(fraction(o, speeds.bySystem(ZOOM_MS), decelerate), RectF(icon))
            // Reveal, and System, whose launch is the same clip reveal. The
            // anim-resource styles end with the window in place, as here.
            else -> window.reveal(fraction(o, speeds.bySystem(REVEAL_MS), decelerate), icon)
        }
    }

    // Preview button Back, with the app fading over the home page.
    fun closing(style: LaunchAnimation, elapsed: Long) {
        window.visibility = View.VISIBLE
        window.alpha = 1f - (elapsed / FADE_OUT_MS).coerceAtMost(1f)
        circle.alpha = window.alpha
        card.visibility = View.INVISIBLE
        lift.visibility = View.INVISIBLE
        target?.alpha = 1f
        if (fromIcon && style == LaunchAnimation.ADAPTIVE_ICON) {
            landing?.place(LaunchPreviewTime.fraction(elapsed, settleMs))
        }
    }

    private fun fraction(o: Long, duration: Long, curve: TimeInterpolator): Float =
        curve.getInterpolation(LaunchPreviewTime.fraction(o, duration))

    // The window grows out of the bounds it starts from.
    private fun scaleUp(f: Float, start: RectF) {
        window.scaleX = lerp(start.width() / host.width, 1f, f)
        window.scaleY = lerp(start.height() / host.height, 1f, f)
        window.translationX = lerp(start.left, 0f, f)
        window.translationY = lerp(start.top, 0f, f)
    }

    // The launcher's lifted icon (IconLift): it heads for the center,
    // swelling as it fades, while the system scales the app up from the
    // tapped icon's place.
    private fun adaptive(o: Long, icon: Rect) {
        target?.alpha = 0f
        lift.visibility = View.VISIBLE
        val start = RectF(icon)
        // The tapped cell's height stands in for Launcher3's, as in the launcher.
        val cell = target?.height?.toFloat()?.takeIf { it > 0f } ?: start.height()
        val timeline = IconLift(
            start.left, start.top, start.width(), start.height(), host.width.toFloat(), host.height.toFloat(), cell
        )
        val ms = LaunchPreviewTime.atNormal(o, speeds.own).coerceAtMost(IconLift.TOTAL_MS)
        timeline.place(ms, start, placed)
        lift.translationX = placed.left
        lift.translationY = placed.top
        lift.scaleX = placed.width() / liftSize
        lift.scaleY = placed.height() / liftSize
        lift.alpha = timeline.alpha(ms)
        if (fromIcon) {
            window.alpha = 1f - lift.alpha
            scaleUp(fraction(o, speeds.bySystem(ZOOM_MS), decelerate), start)
        } else {
            afterLift(o, timeline, start)
        }
    }

    // Nebula: Open from icon off: once the lifted icon is nearly gone the
    // system scales the app up from where it has got to.
    private fun afterLift(o: Long, timeline: IconLift, start: RectF) {
        val handOff = LaunchPreviewTime.scaled(timeline.handOffMs, speeds.own)
        if (o < handOff) {
            window.visibility = View.INVISIBLE
        } else {
            timeline.place(timeline.handOffMs, start, from)
            scaleUp(fraction(o - handOff, speeds.bySystem(ZOOM_MS), decelerate), from)
        }
    }

    // The icon's colour fills the screen as a circle from it, on the
    // launcher's curve, then the app fades in (launch_fade_enter).
    private fun circle(o: Long, icon: Rect) {
        circle.visibility = View.VISIBLE
        circle.cx = icon.exactCenterX()
        circle.cy = icon.exactCenterY()
        val far = hypot(max(circle.cx, host.width - circle.cx), max(circle.cy, host.height - circle.cy))
        val fillMs = LaunchPreviewTime.scaled(LaunchPrelude.CIRCLE_FILL_MS.toFloat(), speeds.own)
        circle.radius = far * fraction(o, fillMs, LaunchPrelude.CIRCLE_EASE)
        window.alpha = fraction(o - fillMs, speeds.bySystem(FADE_MS), accelerateCubic)
    }

    // Nebula: the card on its way (LaunchCard), then the app at once over
    // it. The icon grows as far as the mini app shows it.
    private fun card(kind: LaunchCard, o: Long, icon: Rect) {
        val fillMs = LaunchPreviewTime.scaled(LaunchCard.FILL_MS.toFloat(), speeds.own)
        val at = CardSpot(
            icon.left.toFloat(), icon.top.toFloat(), icon.width().toFloat(), icon.height().toFloat(),
            grown = APP_ICON_DP * density
        )
        kind.place(
            fraction(o, fillMs, Motion.OUT), at, host.width.toFloat(), host.height.toFloat(),
            LaunchCard.RISING_CORNER_DP * density, card.place
        )
        card.visibility = View.VISIBLE
        card.invalidate()
        lift.visibility = View.VISIBLE
        val size = card.place.iconScale * APP_ICON_DP * density
        lift.scaleX = size / liftSize
        lift.scaleY = size / liftSize
        lift.translationX = card.place.iconX - size / 2f
        lift.translationY = card.place.iconY - size / 2f
        window.alpha = if (o < fillMs) 0f else 1f
    }

    // The mini app: a bar in its colour over a screen of its tint with its icon
    // in the middle, as a splash screen shows it.
    private fun appWindow(appColor: Int): FrameLayout = FrameLayout(context).apply {
        // Tinted with its colour, so it stands off the sheet's own surface.
        val screen = androidx.core.graphics.ColorUtils.blendARGB(context.getColor(R.color.surface), appColor, APP_TINT)
        setBackgroundColor(screen)
        addView(
            View(context).apply { setBackgroundColor(appColor) },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, (BAR_DP * density).toInt())
        )
        val size = (APP_ICON_DP * density).toInt()
        addView(
            ImageView(context).apply {
                targetIcon?.constantState?.newDrawable(context.resources)?.mutate()?.let(::setImageDrawable)
                scaleType = ImageView.ScaleType.FIT_CENTER
            },
            FrameLayout.LayoutParams(size, size, Gravity.CENTER)
        )
    }

    private class CircleView(context: Context, color: Int) : View(context) {
        var cx = 0f
        var cy = 0f
        var radius = 0f
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

        override fun onDraw(canvas: Canvas) {
            if (radius > 0f) canvas.drawCircle(cx, cy, radius, paint)
        }
    }

    private class CardView(context: Context, color: Int) : View(context) {
        val place = CardPlace()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

        override fun onDraw(canvas: Canvas) = canvas.drawRoundRect(
            place.left, place.top, place.right, place.bottom, place.corner, place.corner, paint
        )
    }

    private companion object {
        const val FADE_OUT_MS = 240f
        const val REVEAL_MS = 350L
        const val ZOOM_MS = 300L
        // launch_fade_enter's length.
        const val FADE_MS = 150L
        const val DECELERATE = 1.5f
        const val ACCELERATE_CUBIC = 1.5f
        const val BAR_DP = 28
        const val APP_ICON_DP = 48
        const val APP_TINT = 0.14f
    }
}

// The window's clip grows from the icon's bounds to the whole screen.
private fun View.reveal(f: Float, icon: Rect) {
    clipBounds = Rect(
        lerp(icon.left.toFloat(), 0f, f).toInt(), lerp(icon.top.toFloat(), 0f, f).toInt(),
        lerp(icon.right.toFloat(), width.toFloat(), f).toInt(), lerp(icon.bottom.toFloat(), height.toFloat(), f).toInt()
    )
}

private fun lerp(a: Float, b: Float, f: Float): Float = a + (b - a) * f
