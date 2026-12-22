package com.supernova.launcher.widget

import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.SurfaceStyle
import kotlin.math.roundToInt

// Nebula: a widget look's colours as the Style sheet edits every surface's
// (SurfaceStyle), and the sheet's picks back onto the look. The background
// is the surface slot (a colour or a wallpaper gradient, its opacity, its
// blur), the content colour the text slot (a Clock's text, a tint on any
// other widget), each with its opacity. Pure, for a plain unit test.
object LookColors {

    // The colours the picks are drawn in, opacity aside: what the sheet's
    // strip shows (ui/settings/WidgetLookRows resolves them).
    data class Drawn(val surface: Int, val text: Int)

    // The look as the sheet opens on it; a content colour it has none of is
    // left unset, which the sheet shows as the Widgets look's text.
    fun style(look: BlurPanelConfig): SurfaceStyle {
        val background = HexColor.parse(look.color) ?: 0
        val content = look.contentColor?.let(HexColor::parse)
        return SurfaceStyle(
            surface = look.gradientPick()?.let {
                ColorSpec(
                    gradient = true, gradientIndex = it.index, gradientLight = it.light,
                    gradientFlip = it.flip, gradientAngle = it.angle
                )
            } ?: ColorSpec(fixed = opaque(background)),
            alpha = alphaOf(background),
            blur = BlurPanelConfig.strength(look.blur),
            text = content?.let { ColorSpec(fixed = opaque(it)) } ?: ColorSpec(),
            textAlpha = content?.let(::alphaOf)
        )
    }

    // What changed from opened onto the look. A colour picked while the
    // look takes its colours from elsewhere makes them its own, starting
    // from the ones it wore; a blur alone leaves that as it is, and is only
    // the blur no longer the folder card's.
    fun picked(
        look: BlurPanelConfig,
        worn: BlurPanelConfig,
        opened: SurfaceStyle,
        picked: SurfaceStyle,
        drawn: Drawn
    ): BlurPanelConfig {
        val background = picked.surface != opened.surface || picked.alpha != opened.alpha
        val content = picked.text != opened.text || picked.textAlpha != opened.textAlpha
        var next = if ((background || content) && look.source != LookSource.OWN) worn.from(LookSource.OWN) else look
        if (background) next = withBackground(next, picked, drawn.surface)
        if (content) {
            next = next.copy(contentColor = HexColor.format(argb(picked.textAlpha, drawn.text)), contentGradient = null)
        }
        if (picked.blur != opened.blur) {
            next = next.copy(blur = percentOf(picked.blur ?: 0), blurFollows = false)
        }
        return next
    }

    private fun withBackground(look: BlurPanelConfig, picked: SurfaceStyle, rgb: Int): BlurPanelConfig {
        val spec = picked.surface
        val color = HexColor.format(argb(picked.alpha, rgb))
        if (!spec.gradient) return look.copy(color = color, gradient = false)
        return look.copy(
            color = color, gradient = true, gradientIndex = spec.gradientIndex, gradientLight = spec.gradientLight,
            gradientFlip = spec.gradientFlip, gradientAngle = spec.gradientAngle
        )
    }

    // A surface's blur (tenths of a dp) as a look's (percent of the widest).
    internal fun percentOf(strength: Int): Int = (
        strength.toFloat() * BlurPanelConfig.BLUR_MAX / com.supernova.launcher.data.Pref.BG_BLUR_MAX
        ).roundToInt().coerceIn(0, BlurPanelConfig.BLUR_MAX)

    private fun argb(alpha: Float?, rgb: Int): Int =
        (((alpha ?: 1f) * OPAQUE).roundToInt().coerceIn(0, OPAQUE) shl ALPHA_SHIFT) or (rgb and RGB)

    private fun alphaOf(argb: Int): Float = (argb ushr ALPHA_SHIFT) / OPAQUE.toFloat()

    private fun opaque(argb: Int): String = HexColor.format(argb or (OPAQUE shl ALPHA_SHIFT))

    private const val OPAQUE = 0xFF
    private const val ALPHA_SHIFT = 24
    private const val RGB = 0x00FFFFFF
}
