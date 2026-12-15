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

// Nebula: what a Clock widget's style asks of Nebula's host view
// (SupernovaWidgetHostView) beyond the widget's own views: the font, the
// spacing of the digits, the gradient on its text and the shadow. Put on
// after each update; the widget's updates set none of these, so they stay.
object ClockDecor {

    private const val TIGHT_SPACING = -0.04f
    private const val TIME_SHADOW = 6f
    private const val DATE_SHADOW = 4f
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
        val shadow = if (style.shadow) content.context.getColor(R.color.widgetTextShadow) else 0
        fun TextView.shade(radius: Float) = setShadowLayer(if (style.shadow) radius else 0f, 0f, 1f, shadow)
        time.shade(TIME_SHADOW)
        dates.forEach { it.shade(DATE_SHADOW) }
        content.findViewById<TextView>(R.id.widgetClockAlarm)?.shade(DATE_SHADOW)
        // The gradient on every line of the clock: the time, the date and
        // the next alarm, each across its own width.
        val end = if (style.gradient) gradientEnd(content.context) else null
        (listOf(time) + dates + listOfNotNull(content.findViewById<TextView>(R.id.widgetClockAlarm)))
            .forEach { Gradient.on(it, end) }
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

    // The time's text painted from its own colour at the lower left to end
    // at the upper right, laid again whenever the text's box changes. The
    // paint's alpha (the text colour's) keeps the style's opacity.
    private object Gradient {
        fun on(view: TextView, end: Int?) {
            view.setTag(R.id.tag_clock_gradient, end)
            if (view.getTag(R.id.tag_clock_gradient_listener) == null) {
                view.setTag(R.id.tag_clock_gradient_listener, true)
                view.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> paint(v as TextView) }
            }
            paint(view)
        }

        private fun paint(view: TextView) {
            val end = view.getTag(R.id.tag_clock_gradient) as? Int
            if (end == null || view.width == 0) {
                if (view.paint.shader != null) {
                    view.paint.shader = null
                    view.invalidate()
                }
                return
            }
            view.paint.shader = LinearGradient(
                0f, view.height.toFloat(), view.width.toFloat(), 0f,
                view.currentTextColor or OPAQUE, end or OPAQUE, Shader.TileMode.CLAMP
            )
            view.invalidate()
        }
    }
}
