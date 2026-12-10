package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a surface's Background blur slider (ui/backdrop), as the drawer's:
// in fives, Off at 0, and live in the page's preview. Under it, while
// Nebula's accessibility service is off, a note that the blur needs it to
// take the wallpaper's picture.
object BackdropSettings {

    private const val STEP = 5

    fun slider(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        @StringRes title: Int = R.string.drawer_bg_blur
    ): SettingItem.Slider {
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
            note = { prefs ->
                context.getString(R.string.backdrop_needs_service).takeIf {
                    BackdropStrength.of(prefs, surface) > 0 && !SupernovaAccessibilityService.isEnabled(context)
                }
            }
        )
    }

    fun label(context: Context, value: Int): String =
        if (value == 0) context.getString(R.string.mode_off) else context.getString(R.string.opacity_percent, value)
}
