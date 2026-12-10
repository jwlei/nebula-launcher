package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the Style tab's Blur group (ui/backdrop): which surfaces blur the
// wallpaper behind them, how strongly, and, while the accessibility service
// that takes the wallpaper's picture is off, a row that turns it on.
object BackdropSettings {

    private val surfaces = listOf(
        SurfaceId.DOCK to R.string.backdrop_dock,
        SurfaceId.FOLDER to R.string.backdrop_folder,
        SurfaceId.DRAWER to R.string.backdrop_drawer,
        SurfaceId.POPUP to R.string.backdrop_popup,
        SurfaceId.SEARCH_BAR to R.string.backdrop_search_bar,
        SurfaceId.CARDS to R.string.backdrop_cards
    )

    private const val STEP = 5
    private const val MAX = 100

    fun items(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions): List<SettingItem> {
        if (!Backdrop.supported()) return emptyList()
        val toggles = surfaces.map { (surface, title) ->
            SettingItem.Toggle(
                title,
                get = { surface.name in it.backdropBlur },
                set = { on ->
                    val now = viewModel.state.value.prefs.backdropBlur
                    viewModel.set(Pref.backdropBlur, if (on) now + surface.name else now - surface.name)
                }
            )
        }
        return listOf(
            SettingItem.Header(R.string.backdrop_group),
            SettingItem.Row(
                R.string.backdrop_needs_service,
                subtitle = { context.getString(R.string.backdrop_needs_service_summary) },
                onClick = actions.explainAccessibility,
                look = SettingItem.RowLook(icon = R.drawable.ic_settings_warn, warn = true),
                visibleIf = { it.backdropBlur.isNotEmpty() && !SupernovaAccessibilityService.isEnabled(context) }
            )
        ) + toggles + SettingItem.Slider(
            R.string.backdrop_strength,
            min = 0, max = MAX,
            step = STEP,
            get = { it.backdropBlurStrength },
            set = { viewModel.set(Pref.backdropBlurStrength, it) },
            display = { context.getString(R.string.opacity_percent, it) },
            visibleIf = { it.backdropBlur.isNotEmpty() }
        )
    }
}
