package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.LabelShadow

// Nebula: a place's Label shadow as its rows have it (LabelShadowRows). The
// strength could be set to 0 before the switch was over it, and still can for
// clocks and the List style, which the switch is not for. A label has no
// shadow then, whatever the switch has stored, so shown is what it says.
internal data class ShadowPick(val on: Boolean, val color: String, val strength: Int) {

    val shown: Boolean get() = on && strength > 0

    // On, there is a shadow to see.
    fun switched(on: Boolean): ShadowPick =
        copy(on = on, strength = if (on && strength == 0) LabelShadow.DEFAULT_STRENGTH else strength)

    // The strength alone put back: labels that had no shadow get none by it.
    fun strengthReset(to: Int): ShadowPick = copy(on = shown, strength = to)

    companion object {
        fun shared(prefs: LauncherPrefs) =
            ShadowPick(prefs.labelShadow, prefs.labelShadowColor, prefs.labelShadowStrength)

        // A place's own, what it has none of from the default.
        fun of(own: LabelOverride, prefs: LauncherPrefs): ShadowPick = ShadowPick(
            own.shadow ?: prefs.labelShadow, own.shadowColor ?: prefs.labelShadowColor,
            own.shadowStrength ?: prefs.labelShadowStrength
        )
    }
}

internal fun LabelOverride.wearing(shadow: ShadowPick): LabelOverride =
    copy(shadow = shadow.on, shadowColor = shadow.color, shadowStrength = shadow.strength)
