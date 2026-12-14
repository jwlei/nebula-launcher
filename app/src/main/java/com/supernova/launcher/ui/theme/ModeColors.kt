package com.supernova.launcher.ui.theme

import kotlinx.serialization.Serializable

// Nebula: a style's colours by night, where they are others than by day
// (SurfaceStyle.night). A colour is picked for the mode it is picked in, so
// the other one keeps what it had: the theme's, or a pick of its own. The
// rest of a style (opacity, blur, border, corners) is for both.
@Serializable
data class ModeColors(
    val surface: ColorSpec = ColorSpec(),
    val text: ColorSpec = ColorSpec(),
    val accent: ColorSpec = ColorSpec(),
    val textAlpha: Float? = null,
    val accentAlpha: Float? = null,
    val borderColor: String? = null
)

// The style as one mode draws and edits it, with that mode's colours alone.
fun SurfaceStyle.inMode(night: Boolean): SurfaceStyle {
    val own = this.night ?: return this
    return if (night) wearing(own).copy(night = null) else copy(night = null)
}

// This style with what was edited in one mode (inMode) put back: the colours
// in that mode only, the rest in both.
fun SurfaceStyle.editedIn(night: Boolean, edited: SurfaceStyle): SurfaceStyle {
    val byDay = if (night) inMode(false).colors() else edited.colors()
    val byNight = if (night) edited.colors() else inMode(true).colors()
    return edited.wearing(byDay).copy(night = byNight.takeIf { it != byDay })
}

private fun SurfaceStyle.colors() = ModeColors(surface, text, accent, textAlpha, accentAlpha, borderColor)

private fun SurfaceStyle.wearing(colors: ModeColors): SurfaceStyle = copy(
    surface = colors.surface, text = colors.text, accent = colors.accent,
    textAlpha = colors.textAlpha, accentAlpha = colors.accentAlpha, borderColor = colors.borderColor
)
