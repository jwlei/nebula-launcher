package com.supernova.launcher.widget

import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.SurfaceStyle
import kotlin.math.roundToInt

// Nebula: a widget look's colours as the Style sheet edits every surface's
// (SurfaceStyle), and the sheet's picks back onto the look. The background
// is the surface slot (a colour or a wallpaper gradient, its opacity, its
// blur), the content colour the text slot (what it goes on: LookText), each
// with its opacity. Pure, for a plain unit test.
object LookColors {

    // The colours the picks are drawn in, opacity aside: what the sheet's
    // strip shows (ui/settings/WidgetLookRows resolves them). No text for
    // a content colour that isn't picked (textUnset): the widget's own.
    data class Drawn(val surface: Int, val text: Int?)

    // How strong a tint starts: solid, it would paint over all the widget
    // shows.
    const val FIRST_TINT = 0.3f

    // The look the sheet edits: as worn, so nothing moves before a pick, but
    // for the content colour, which only words that wear the source's text
    // have from it. Any other widget's is the one picked for it, or none, so
    // a background picked doesn't colour what stands on it.
    fun edited(look: BlurPanelConfig, worn: BlurPanelConfig, words: LookText): BlurPanelConfig =
        if (words == LookText.WORN) {
            worn
        } else {
            worn.copy(contentColor = look.contentColor, contentGradient = look.contentGradient)
        }

    // Whether the text slot is as it opened with nothing picked, or put back
    // there (Default, Revert).
    fun textUnset(style: SurfaceStyle): Boolean =
        style.text.isDefault && (style.textAlpha == null || style.textAlpha == FIRST_TINT)

    // The look as the sheet opens on it; a content colour it has none of is
    // left unset, which the sheet shows as the Widgets look's text, at the
    // opacity a first pick is to have (null: solid).
    fun style(look: BlurPanelConfig, firstOpacity: Float? = null): SurfaceStyle {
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
            textAlpha = if (content == null) firstOpacity else alphaOf(content)
        )
    }

    // What changed from opened onto the look. A colour picked while the
    // look takes its colours from elsewhere makes them its own, starting
    // from the ones it wore (edited, above); a blur alone leaves that as it is, and is only
    // the blur no longer the folder card's.
    fun picked(
        look: BlurPanelConfig,
        edited: BlurPanelConfig,
        opened: SurfaceStyle,
        picked: SurfaceStyle,
        drawn: Drawn
    ): BlurPanelConfig {
        val background = picked.surface != opened.surface || picked.alpha != opened.alpha
        val content = picked.text != opened.text || picked.textAlpha != opened.textAlpha
        var next = if ((background || content) && look.source != LookSource.OWN) edited.from(LookSource.OWN) else look
        if (background) next = withBackground(next, picked, drawn.surface)
        if (content) {
            val color = drawn.text?.let { HexColor.format(argb(picked.textAlpha, it)) }
            next = next.copy(contentColor = color, contentGradient = null)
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
