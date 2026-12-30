package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.NebulaAccessibilityService
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.backdrop.Backdrop
import com.jwlei.nebula.ui.backdrop.BackdropAge
import com.jwlei.nebula.ui.backdrop.CaptureMethod
import com.jwlei.nebula.ui.backdrop.PictureAge.Fault
import kotlin.math.roundToInt

// Nebula: what a surface's blur (ui/backdrop) shows with it, set in its
// colour sheet (StyleSheetBackdrop): its value, as a share of the widest
// with Off at 0, and the Settings home page's warning.
object BackdropSettings {

    // Nebula: why a blur set somewhere can't show the wallpaper as it is: its
    // picture is missing or of an earlier wallpaper, and whether the
    // accessibility service has to go on for a new one. Null while it can, or
    // while nothing blurs. The service off is no fault by itself: a picture
    // taken is drawn without it.
    @StringRes
    fun warning(context: Context, prefs: com.jwlei.nebula.data.LauncherPrefs): Int? {
        return when {
            !Backdrop.supported() || !blurs(prefs) -> null
            fault(context, prefs) == null -> null
            needsService(context, prefs) -> R.string.backdrop_warning_service
            fault(context, prefs) == Fault.MISSING -> R.string.backdrop_warning_missing
            else -> R.string.backdrop_warning_outdated
        }
    }

    fun blurs(prefs: com.jwlei.nebula.data.LauncherPrefs): Boolean =
        com.jwlei.nebula.ui.backdrop.BackdropStrength.surfaces
            .any { com.jwlei.nebula.ui.backdrop.BackdropStrength.picture(prefs, it) > 0 } ||
            com.jwlei.nebula.widget.BlurPanels.anyBlur

    private fun fault(context: Context, prefs: com.jwlei.nebula.data.LauncherPrefs): Fault? =
        BackdropAge.of(context).fault(CaptureMethod.of(context, prefs))

    private fun needsService(context: Context, prefs: com.jwlei.nebula.data.LauncherPrefs): Boolean =
        CaptureMethod.of(context, prefs) == CaptureMethod.SERVICE && !NebulaAccessibilityService.isEnabled(context)

    // Home screen's rows for the wallpaper's picture, under Wallpaper: whether
    // it is taken, and a tap that takes it; under it, Capture method (rows).
    fun captureRow(context: Context, capture: () -> Unit) = SettingItem.Row(
        R.string.backdrop_capture,
        subtitle = { context.getString(captureState(context, it)) },
        onClick = capture,
        look = SettingItem.RowLook(end = 0, positive = { fault(context, it) == null })
    )

    @StringRes
    private fun captureState(context: Context, prefs: com.jwlei.nebula.data.LauncherPrefs): Int = when {
        fault(context, prefs) == null -> R.string.backdrop_capture_taken
        needsService(context, prefs) -> R.string.backdrop_capture_needs_service
        fault(context, prefs) == Fault.MISSING -> R.string.backdrop_capture_missing
        else -> R.string.backdrop_capture_outdated
    }

    // value in tenths of a dp (BlurTenths), read as a share of the widest
    // blur: 300 reads 50%, anything past the widest 100%.
    fun label(context: Context, value: Int): String =
        if (value == 0) {
            context.getString(R.string.mode_off)
        } else {
            context.getString(R.string.blur_dp, percent(value).toString())
        }

    // The share, rounded, but never 0% for a blur that is on.
    fun percent(value: Int): Int =
        (value * FULL_PERCENT / Pref.BG_BLUR_MAX.toFloat()).roundToInt().coerceIn(if (value > 0) 1 else 0, FULL_PERCENT)

    // The blur a share comes to, percent's other way round. The sliders run
    // in percent: steps of a whole number of tenths end at 99%.
    fun strength(percent: Int): Int = (percent * Pref.BG_BLUR_MAX / FULL_PERCENT.toFloat()).roundToInt()

    const val FULL_PERCENT = 100
}
