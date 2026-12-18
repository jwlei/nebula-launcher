package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropAge
import kotlin.math.roundToInt

// Nebula: what a surface's blur (ui/backdrop) shows with it, set in its
// colour sheet (StyleSheetBackdrop): its value, as a share of the widest
// with Off at 0, and while some surface blurs, the Settings home page's
// warning when it can't show the wallpaper as it is: the accessibility
// service is off, or the wallpaper's picture is missing or of an earlier
// wallpaper.
object BackdropSettings {

    // Nebula: why a blur set somewhere can't show the wallpaper as it is,
    // for the warning on the Settings home page; null while it can, or
    // while nothing blurs.
    @StringRes
    fun warning(context: Context, prefs: com.supernova.launcher.data.LauncherPrefs): Int? {
        val blurs = com.supernova.launcher.ui.backdrop.BackdropStrength.surfaces
            .any { com.supernova.launcher.ui.backdrop.BackdropStrength.picture(prefs, it) > 0 } ||
            com.supernova.launcher.widget.BlurPanels.anyBlur
        return when {
            !Backdrop.supported() || !blurs -> null
            !SupernovaAccessibilityService.isEnabled(context) -> R.string.backdrop_warning_service
            BackdropAge.missing(context) -> R.string.backdrop_warning_missing
            BackdropAge.outdated(context) -> R.string.backdrop_warning_outdated
            else -> null
        }
    }

    // The Permissions page's row for the wallpaper's picture, under
    // Accessibility: whether it is taken, and a tap that takes it.
    fun captureRow(context: Context, capture: () -> Unit) = SettingItem.Row(
        R.string.backdrop_capture,
        subtitle = { context.getString(captureState(context)) },
        onClick = capture,
        visibleIf = { Backdrop.supported() },
        look = SettingItem.RowLook(end = 0, positive = { captureState(context) == R.string.backdrop_capture_taken })
    )

    @StringRes
    private fun captureState(context: Context): Int = when {
        !SupernovaAccessibilityService.isEnabled(context) -> R.string.backdrop_capture_needs_service
        BackdropAge.missing(context) -> R.string.backdrop_capture_missing
        BackdropAge.outdated(context) -> R.string.backdrop_capture_outdated
        else -> R.string.backdrop_capture_taken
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
