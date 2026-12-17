package com.supernova.launcher.widget

import android.app.WallpaperManager
import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.GradientDirection
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.WallpaperGradient

// Nebula: what a Clock widget's style asks of Nebula's host view
// (SupernovaWidgetHostView) beyond the widget's own views: the font, the
// spacing of the digits, the gradient on its text and the shadow. Put on
// after each update; the widget's updates set none of these, so they stay.
object ClockDecor {

    private const val TIGHT_SPACING = -0.04f
    // The shadow's blur and drop, as shares of the text's size.
    private const val SHADOW_RADIUS = 0.08f
    private const val SHADOW_DROP = 0.03f
    private const val SHADOW = 0x99000000.toInt()
    private const val GRADIENT_LIGHTNESS = 0.72f
    private const val GRADIENT_MIN_SATURATION = 0.45f
    private const val OPAQUE = 0xFF000000.toInt()
    private const val ALPHA_SHIFT = 24
    private const val FALLBACK_TINT = 0xFF6EA0FF.toInt()
    private const val HSL_SIZE = 3
    private const val SATURATION = 1
    private const val LIGHTNESS = 2

    // The colour at that opacity, in percent.
    fun withOpacity(color: Int, percent: Int): Int =
        ColorUtils.setAlphaComponent(color, (color ushr ALPHA_SHIFT) * percent / ClockStyle.MAX_OPACITY)

    fun isClock(context: Context, info: android.appwidget.AppWidgetProviderInfo?): Boolean =
        info?.provider?.packageName == context.packageName &&
            info.provider.className == ClockWidgetProvider::class.java.name

    // content: the widget's views as applied; does nothing to anything else.
    fun decorate(content: View, widgetId: Int) {
        val time = content.findViewById<TextView>(R.id.widgetClockTime) ?: return
        val style = ClockStyles.of(content.context, widgetId)
        val face = Typeface.create(style.font.family, Typeface.NORMAL)
        val dates = listOfNotNull(
            content.findViewById<TextView>(R.id.widgetClockDate),
            content.findViewById<TextView>(R.id.widgetClockDateAbove)
        )
        time.typeface = face
        time.letterSpacing = if (style.tight) TIGHT_SPACING else 0f
        dates.forEach { it.typeface = face }
        val lines = listOf(time) + dates + listOfNotNull(content.findViewById<TextView>(R.id.widgetClockAlarm))
        // The look's content colour is the text's (WidgetLooks), at the
        // style's opacity; else the widget's own colour stays.
        val look = BlurPanels.takeIf { it.has(content.context, widgetId) }?.of(content.context, widgetId)
        val chosen = look?.contentColor?.let(HexColor::parse)?.takeIf { it ushr ALPHA_SHIFT > 0 }
        if (chosen != null) lines.forEach { it.setTextColor(withOpacity(chosen, style.opacity)) }
        // The shadow, as large as the text it is under, to show on any size.
        lines.forEach { line ->
            val size = line.textSize
            if (style.shadow) {
                com.supernova.launcher.ui.LabelShadow.layer(line, size * SHADOW_RADIUS, size * SHADOW_DROP, SHADOW)
            } else {
                line.setShadowLayer(0f, 0f, 0f, 0)
            }
        }
        // The gradient on every line of the clock, each across its own
        // width: the wallpaper gradient picked as its colour, or with the
        // style's Gradient, from its colour to the wallpaper's.
        val pick = look?.contentGradient
        val ends = pick?.let { WallpaperGradient.ends(content.context, it) }
        val end = if (pick == null && style.gradient) gradientEnd(content.context) else null
        val direction = pick?.direction ?: GradientDirection.DEFAULT
        lines.forEach { Gradient.on(it, ends, end, direction) }
    }

    // The far end of the gradient: the wallpaper's own colour, made light
    // and coloured enough to read as the time over that same wallpaper.
    private fun gradientEnd(context: Context): Int {
        val wallpaper = runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()
        val base = (wallpaper?.secondaryColor ?: wallpaper?.primaryColor)?.toArgb() ?: FALLBACK_TINT
        val hsl = FloatArray(HSL_SIZE).also { ColorUtils.colorToHSL(base, it) }
        hsl[SATURATION] = hsl[SATURATION].coerceAtLeast(GRADIENT_MIN_SATURATION)
        hsl[LIGHTNESS] = GRADIENT_LIGHTNESS
        return ColorUtils.HSLToColor(hsl)
    }

    // The text painted from the lower left to the upper right: between ends,
    // or from its own colour to end; laid again whenever the text's box
    // changes. The paint's alpha (the text colour's) keeps the opacity.
    private object Gradient {
        fun on(view: TextView, ends: IntArray?, end: Int?, direction: Int) {
            // Its two ends, then the way it runs.
            view.setTag(
                R.id.tag_clock_gradient,
                (ends ?: end?.let { intArrayOf(view.currentTextColor, it) })?.plus(direction)
            )
            if (view.getTag(R.id.tag_clock_gradient_listener) == null) {
                view.setTag(R.id.tag_clock_gradient_listener, true)
                view.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> paint(v as TextView) }
            }
            paint(view)
        }

        private fun paint(view: TextView) {
            val ends = view.getTag(R.id.tag_clock_gradient) as? IntArray
            if (ends == null || view.width == 0) {
                if (view.paint.shader != null) {
                    view.paint.shader = null
                    view.invalidate()
                }
                return
            }
            val line = GradientDirection.line(ends[2], view.width.toFloat(), view.height.toFloat())
            view.paint.shader = LinearGradient(
                line.x0, line.y0, line.x1, line.y1, ends[0] or OPAQUE, ends[1] or OPAQUE, Shader.TileMode.CLAMP
            )
            view.invalidate()
        }
    }
}
