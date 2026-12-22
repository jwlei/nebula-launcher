package com.supernova.launcher.onboarding

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Build
import androidx.annotation.RequiresApi
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.PaletteSourceMode
import com.supernova.launcher.ui.theme.StyleConfig

// Nebula: the colour step's System, the phone's own colours: its palette and
// accent, with Material You on so every surface wears them. Another colour
// picked turns Material You off again, which would otherwise win over it.
internal object SystemColour {

    // Android 12 brought the system's palette.
    fun isOffered(sdk: Int = Build.VERSION.SDK_INT): Boolean = sdk >= Build.VERSION_CODES.S

    fun isChosen(prefs: LauncherPrefs, offered: Boolean = isOffered()): Boolean =
        offered && prefs.paletteSource == PaletteSourceMode.SYSTEM && (MaterialSurfaces.on(prefs) || wearsPreset(prefs))

    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.paletteSource, PaletteSourceMode.SYSTEM),
        PrefWrite(Pref.accentColor, AccentColor.SYSTEM)
    ) + material(prefs, on = true)

    // The system palette's first two accents, null before Android 12.
    fun accents(context: Context): Pair<Int, Int>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getColor(android.R.color.system_accent1_300) to context.getColor(android.R.color.system_accent2_600)
    } else {
        null
    }

    // The system palette's three accents, a third of the circle each.
    @RequiresApi(Build.VERSION_CODES.S)
    fun swatch(context: Context) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        gradientType = GradientDrawable.SWEEP_GRADIENT
        val (one, two, three) = listOf(
            android.R.color.system_accent1_300, android.R.color.system_accent2_600, android.R.color.system_accent3_300
        ).map(context::getColor)
        setColors(intArrayOf(one, one, two, two, three, three), THIRDS)
    }

    // Where each of the three starts and ends round the circle.
    private const val THIRD = 1 / 3f
    private val THIRDS = floatArrayOf(0f, THIRD, THIRD, 2 * THIRD, 2 * THIRD, 1f)

    // Nothing while it is already so: the style config is one stored value,
    // and writing it back would undo another change to it in the same edit.
    fun material(prefs: LauncherPrefs, on: Boolean): List<PrefWrite<*>> {
        val styles = StyleConfig.decode(prefs.styleConfig)
        // A preset says itself whether the palette is on its surfaces: the
        // colour picked after it is its accent.
        val next = if (wearsPreset(prefs)) ColorPresets.recolored(styles) else styles.copy(material = on)
        return if (next == styles) emptyList() else listOf(PrefWrite(Pref.styleConfig, next.encode()))
    }

    private fun wearsPreset(prefs: LauncherPrefs): Boolean = ColorPresets.of(prefs)?.theme != null
}
