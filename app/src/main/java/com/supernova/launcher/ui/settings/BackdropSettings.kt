package com.supernova.launcher.ui.settings

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ClickableSpan
import android.view.View
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.data.BlurTenths
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropAge
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a surface's Background blur slider (ui/backdrop), as the drawer's:
// in tenths of a percent, Off at 0, and live in the page's preview. An
// opaque surface hides its blur, so the row waits on its colours (where
// the opacity is set) while it is. Under it, while blur
// is on, a note when it can't show the wallpaper as it is: the
// accessibility service is off, or the wallpaper's picture is missing or
// of an earlier wallpaper, with a link that takes it (capture).
object BackdropSettings {

    private const val STEP = 1
    private const val FULL_OPACITY = 100

    fun slider(
        context: Context,
        viewModel: LauncherViewModel,
        capture: () -> Unit,
        surface: SurfaceId,
        @StringRes title: Int = R.string.drawer_bg_blur,
        // The page's row that opens the surface's colours.
        @StringRes colorsRow: Int = R.string.surface_colors
    ): SettingItem {
        val pref = requireNotNull(BackdropStrength.pref(surface)) { "No blur for $surface" }
        return SettingItem.Slider(
            title,
            min = 0, max = Pref.BG_BLUR_MAX,
            step = STEP,
            get = { BackdropStrength.of(it, surface) },
            set = { viewModel.set(pref, it) },
            display = { label(context, it) },
            preview = { p, v -> BackdropStrength.with(p, surface, v) },
            visibleIf = { Backdrop.supported() },
            note = { prefs -> if (BackdropStrength.of(prefs, surface) > 0) prompt(context, capture) else null }
        ).waitsOn(colorsRow) { SurfaceOpacity.percent(context, it, surface) >= FULL_OPACITY }
    }

    // Why the blur can't show the wallpaper as it is, with a link that
    // takes its picture; null when it can.
    fun prompt(context: Context, capture: () -> Unit): CharSequence? = when {
        !Backdrop.supported() -> null
        !SupernovaAccessibilityService.isEnabled(context) -> context.getString(R.string.backdrop_needs_service)
        BackdropAge.missing(context) -> withLink(context, R.string.backdrop_capture_prompt, capture)
        BackdropAge.outdated(context) -> withLink(context, R.string.backdrop_capture_prompt_outdated, capture)
        else -> null
    }

    private fun withLink(context: Context, @StringRes why: Int, capture: () -> Unit): CharSequence =
        SpannableStringBuilder(context.getString(why)).append(' ').apply {
            val start = length
            append(context.getString(R.string.backdrop_capture_now))
            setSpan(
                object : ClickableSpan() {
                    override fun onClick(widget: View) = capture()
                },
                start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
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

    // value in tenths of a percent: 125 reads 12.5%, 120 reads 12%.
    fun label(context: Context, value: Int): String = when {
        value == 0 -> context.getString(R.string.mode_off)
        value % BlurTenths.PER_PERCENT == 0 ->
            context.getString(R.string.opacity_percent, value / BlurTenths.PER_PERCENT)
        else -> context.getString(
            R.string.blur_percent,
            String.format(java.util.Locale.getDefault(), "%.1f", value / BlurTenths.PER_PERCENT.toFloat())
        )
    }
}
