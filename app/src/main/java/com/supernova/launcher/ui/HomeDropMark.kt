package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.supernova.launcher.R

// Nebula: while an icon is held in the drawer, a plate lies across the top
// of the list with a house and "Home screen" on it: holding the icon there
// takes it on to the home screen. The plate marks the whole of the place
// that counts (holds), so what shows is what works. It drops in when the
// drag starts, and while the finger is on it a light fill spreads from its
// middle for as long as the hold takes (the controller's exit delay), so the
// wait reads as a wait. Drawn in the host's overlay, over everything and
// touching nothing. motion: whether the launcher animates now. open: false
// while nothing may go on to the home screen (a locked desktop): no plate
// then, and nowhere that counts.
class HomeDropMark(
    private val host: ViewGroup,
    private val list: View,
    private val motion: () -> Boolean,
    private val open: Boolean = true
) {

    private val context get() = host.context

    private val mark = Plate(context)

    private var shown = false
    private var armed = false
    private var entering: ValueAnimator? = null
    private var filling: ValueAnimator? = null

    // Whether a finger at this height on the screen is where a hold takes
    // the icon home: on the plate, or anywhere above it.
    fun holds(rawY: Float): Boolean = open && rawY < bottom()

    // The lower edge of that place, on the screen.
    fun bottom(): Int = top() + context.dp(ZONE_DP)

    // The list's top, or the status bar's lower edge where the list runs
    // under it: the plate is never behind the clock.
    private fun top(): Int {
        val listTop = IntArray(2).also(list::getLocationOnScreen)[1]
        val bars = ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.systemBars())?.top ?: 0
        return maxOf(listTop, bars)
    }

    fun show() {
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        val listAt = IntArray(2).also(list::getLocationOnScreen)
        val side = context.dp(SIDE_DP)
        val gap = context.dp(GAP_DP)
        val left = listAt[0] - hostAt[0] + side
        val top = top() - hostAt[1] + gap
        mark.setBounds(left, top, left + list.width - 2 * side, top + context.dp(ZONE_DP) - 2 * gap)
        armed = false
        mark.filled = 0f
        if (shown || !open) return
        shown = true
        host.overlay.add(mark)
        entering = play(ENTER_MS) { mark.entered = it }
    }

    // The finger is where a hold takes it home, or has left there.
    fun armed(on: Boolean) {
        if (on == armed) return
        armed = on
        filling?.cancel()
        filling = null
        mark.filled = 0f
        if (on) {
            host.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            filling = play(HOLD_MS) { mark.filled = it }
        }
        host.invalidate()
    }

    fun hide() {
        entering?.cancel()
        filling?.cancel()
        entering = null
        filling = null
        host.overlay.remove(mark)
        shown = false
        armed = false
    }

    // From nothing to whole over a time; whole at once with animations off.
    private fun play(ms: Long, set: (Float) -> Unit): ValueAnimator? {
        if (!motion()) {
            set(1f)
            host.invalidate()
            return null
        }
        return ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ms
            addUpdateListener {
                set(it.animatedValue as Float)
                host.invalidate()
            }
            start()
        }
    }

    // A dark plate with a light edge, and on it a house beside the words.
    // entered: how far it has dropped into place. filled: how far the light
    // fill has spread from the middle, the house and words dark on it.
    private class Plate(context: Context) : Drawable() {
        private val iconSize = context.dp(ICON_DP)
        private val between = context.dp(BETWEEN_DP)
        private val radius = context.dp(RADIUS_DP).toFloat()
        private val label = context.getString(R.string.settings_section_home)
        private val lightHouse = house(context, LIGHT)
        private val darkHouse = house(context, DARK)
        private val ground = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PLATE }
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LIGHT }
        private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = context.dp(EDGE_DP).toFloat()
            color = LIGHT
        }
        private val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SP, context.resources.displayMetrics)
            typeface = Typeface.DEFAULT_BOLD
        }
        private val shadow = context.dp(SHADOW_DP).toFloat()
        private val box = RectF()
        private val shape = Path()
        private var words: CharSequence = label

        var entered = 1f
        var filled = 0f

        override fun onBoundsChange(bounds: Rect) {
            val half = edge.strokeWidth / 2
            box.set(bounds)
            box.inset(half, half)
            shape.rewind()
            shape.addRoundRect(box, radius, radius, Path.Direction.CW)
            val room = box.width() - iconSize - between - 2 * radius
            words = TextUtils.ellipsize(label, text, room.coerceAtLeast(0f), TextUtils.TruncateAt.END)
        }

        override fun draw(canvas: Canvas) {
            ground.alpha = (Color.alpha(PLATE) * entered).toInt()
            edge.alpha = (FULL * entered).toInt()
            canvas.withTranslation(0f, (entered - 1f) * bounds.height()) {
                drawPath(shape, ground)
                content(this, lightHouse, LIGHT, entered)
                if (filled > 0f) spread(this)
                drawPath(shape, edge)
            }
        }

        // The white that spreads from the middle while armed, with the
        // house and the words dark over it.
        private fun spread(canvas: Canvas) {
            val reach = box.width() / 2 * filled
            canvas.withClip(shape) {
                clipRect(box.centerX() - reach, box.top, box.centerX() + reach, box.bottom)
                drawRect(box, fill)
                content(this, darkHouse, DARK, 1f)
            }
        }

        // The house and the words side by side, in the middle of the plate.
        private fun content(canvas: Canvas, house: Drawable?, color: Int, shade: Float) {
            val wide = iconSize + between + text.measureText(words, 0, words.length)
            val left = (box.centerX() - wide / 2).toInt()
            val top = (box.centerY() - iconSize / 2f).toInt()
            house?.apply {
                setBounds(left, top, left + iconSize, top + iconSize)
                alpha = (FULL * shade).toInt()
                draw(canvas)
            }
            text.color = color
            text.alpha = (FULL * shade).toInt()
            // The light words keep readable over the icons that show through
            // the plate; the dark ones lie on the solid fill.
            if (color == LIGHT) text.setShadowLayer(shadow, 0f, 0f, SHADOW) else text.clearShadowLayer()
            val baseline = box.centerY() - (text.descent() + text.ascent()) / 2
            canvas.drawText(words, 0, words.length, (left + iconSize + between).toFloat(), baseline, text)
        }

        override fun setAlpha(alpha: Int) = Unit

        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Drawable")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    companion object {
        // How long a finger holds on the plate before the icon goes to the
        // home screen: long enough that passing over it, or dropping on the
        // top row just under it, takes nothing away. The drags that show the
        // plate wait this long (exitDelayMs) and let go early stays put.
        const val HOLD_MS = 600L

        // How far down from the list's top a hold counts; the plate fills
        // it but for GAP_DP above and below and SIDE_DP at each side. Short,
        // so the top row under it is still a place to drop on.
        private const val ZONE_DP = 56
        private const val GAP_DP = 6
        private const val SIDE_DP = 16
        private const val RADIUS_DP = 24
        private const val EDGE_DP = 2
        private const val ICON_DP = 28
        private const val BETWEEN_DP = 10
        private const val TEXT_SP = 17f
        private const val SHADOW_DP = 4
        private const val SHADOW = 0xCC000000.toInt()
        private const val ENTER_MS = 180L
        // Half see-through: the plate lies over the list's top row, which
        // shows through it rather than being hidden.
        private const val PLATE = 0x80101014.toInt()
        private const val LIGHT = 0xFFFFFFFF.toInt()
        private const val DARK = 0xFF101014.toInt()
        private const val FULL = 255

        fun house(context: Context, color: Int): Drawable? =
            AppCompatResources.getDrawable(context, R.drawable.ic_home_house)?.mutate()?.apply { setTint(color) }
    }
}
