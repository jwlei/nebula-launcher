package com.supernova.launcher.ui.theme

import android.content.res.ColorStateList
import androidx.appcompat.widget.SwitchCompat
import com.google.android.material.color.MaterialColors
import com.supernova.launcher.R
import kotlin.math.roundToInt

// Nebula: a Settings switch's track. AppCompat's is the accent at 30% when
// on and the text colour at 30% when off, so a grey accent on black (Black
// and graphite's) made an On track darker than an Off one, 1.6:1 on the
// page. The On track takes as much more of the accent as it needs to stand
// MIN_CONTRAST from the page and clearly further than the Off track does;
// the Off and disabled tracks stay AppCompat's. The On thumb is the accent
// whole, as before. The Off thumb (AppCompat's near white on a dark page)
// still made Off the brighter-looking switch there, so it is dimmed to stand
// no further from the page than OFF_SHARE of the On thumb's distance
// (offThumb); where it already does (a light page), it stays AppCompat's.
object SwitchTrack {

    const val MIN_CONTRAST = 3.0

    // How much further from the page than the Off track the On track stands.
    const val CLEAR_OF_OFF = 1.0

    // The On track's opacity over page: the least, from AppCompat's up in
    // twentieths, that stands MIN_CONTRAST from it and CLEAR_OF_OFF more than
    // off (as drawn, its alpha included) does; the accent whole if none does.
    fun onAlpha(accent: Int, page: Int, off: Int): Float {
        val solidPage = page or OPAQUE
        val goal = maxOf(MIN_CONTRAST, onPage(off, solidPage) + CLEAR_OF_OFF)
        val step = (STOCK_STEPS..STEPS).first { it == STEPS || onPage(withAlpha(accent, it), solidPage) >= goal }
        return step / STEPS.toFloat()
    }

    // Of the On thumb's distance from the page (contrast above 1:1), the
    // most an Off thumb stands at.
    const val OFF_SHARE = 0.5

    // The Off thumb on page: normal (AppCompat's) if it stands no further
    // than OFF_SHARE of the On thumb's (accent's) distance, else normal laid
    // over the page at the most opacity, in twentieths, that keeps it there;
    // opaque either way, as a thumb is.
    fun offThumb(normal: Int, accent: Int, page: Int): Int {
        val solidPage = page or OPAQUE
        val goal = 1 + (onPage(accent or OPAQUE, solidPage) - 1) * OFF_SHARE
        if (onPage(normal or OPAQUE, solidPage) <= goal) return normal or OPAQUE
        val step = (STEPS downTo 0).first { it == 0 || onPage(withAlpha(normal, it), solidPage) <= goal }
        return ContrastRatio.over(withAlpha(normal, step), solidPage)
    }

    // Settings' switch: its track worked out on the page and on the cards,
    // its Off thumb on the cards, where the switches are.
    // PrivateResource: colorSwitchThumbNormal is the attribute AppCompat's own switch
    // reads for its Off thumb; no public one says the same.
    @android.annotation.SuppressLint("PrivateResource")
    fun inSettings(switch: SwitchCompat) {
        val context = switch.context
        val accent = MaterialColors.getColor(switch, androidx.appcompat.R.attr.colorControlActivated)
        val text = MaterialColors.getColor(switch, android.R.attr.colorForeground)
        val off = withAlpha(text, STOCK_STEPS)
        val on = listOf(R.color.settingsPage, R.color.settingsCard).maxOf { onAlpha(accent, context.getColor(it), off) }
        val states = arrayOf(
            intArrayOf(-android.R.attr.state_enabled), intArrayOf(android.R.attr.state_checked), intArrayOf()
        )
        switch.trackTintList = ColorStateList(
            states, intArrayOf(withAlpha(text, DISABLED_STEPS), withAlpha(accent, (on * STEPS).roundToInt()), off)
        )
        val normal = MaterialColors.getColor(switch, androidx.appcompat.R.attr.colorSwitchThumbNormal)
        val offThumb = offThumb(normal, accent, context.getColor(R.color.settingsCard))
        // Disabled, on or off, the Off thumb: dim, as AppCompat's is.
        switch.thumbTintList = ColorStateList(states, intArrayOf(offThumb, accent, offThumb))
    }

    // How far a track of this colour, as drawn over the page, stands from it.
    private fun onPage(track: Int, page: Int): Double = ContrastRatio.of(ContrastRatio.over(track, page), page)

    // color at step twentieths of full opacity.
    private fun withAlpha(color: Int, step: Int): Int = (step * MAX_ALPHA / STEPS shl ALPHA_SHIFT) or (color and RGB)

    private const val STEPS = 20
    // AppCompat's track, 30%.
    private const val STOCK_STEPS = 6
    // AppCompat's disabled track, 10%.
    private const val DISABLED_STEPS = 2
    private const val MAX_ALPHA = 255
    private const val ALPHA_SHIFT = 24
    private const val RGB = 0xFFFFFF
    private const val OPAQUE = 0xFF shl ALPHA_SHIFT
}
