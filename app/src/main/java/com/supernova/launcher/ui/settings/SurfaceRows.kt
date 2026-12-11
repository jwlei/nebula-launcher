package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId

// The rows for a surface's colours on its own page: its Colors row, and
// (Nebula) whether it has a style of its own or follows its kind's general
// one. Its row on the Theme page is ThemeCards'.
object SurfaceRows {

    // First in the surface's Appearance group: the colour sheet (surface,
    // text, accent, opacity).
    fun colors(actions: SettingsCatalogue.Actions, surface: SurfaceId): SettingItem =
        SettingItem.StyleTarget(R.string.surface_colors, surface, { actions.openStylePicker(surface) })
            .ownOnly(surface)

    // Nebula: first in a surface's Appearance group. On, the rows under it
    // set the surface's own style; off, it is drawn with its kind's general
    // one, set on the Theme page.
    fun own(context: Context, viewModel: LauncherViewModel, surface: SurfaceId): SettingItem {
        val group = requireNotNull(SurfaceGroup.of(surface)) { "$surface has no general style" }
        return SettingItem.Toggle(
            R.string.surface_own_style,
            get = { isOwn(it, surface) },
            set = { on ->
                val config = StyleConfig.decode(viewModel.state.value.prefs.styleConfig)
                viewModel.set(Pref.styleConfig, config.withOwn(surface, on).encode())
            },
            subtitleText = { prefs ->
                if (isOwn(prefs, surface)) {
                    context.getString(R.string.surface_own_style_on)
                } else {
                    context.getString(R.string.surface_own_style_off, context.getString(EnumLabels.of(group)))
                }
            }
        )
    }

    // While the surface follows it: the general style, and a tap that goes
    // to it on the Theme page.
    fun general(actions: SettingsCatalogue.Actions, surface: SurfaceId): SettingItem {
        val group = requireNotNull(SurfaceGroup.of(surface)) { "$surface has no general style" }
        return SettingItem.StyleTarget(
            EnumLabels.of(group), surface, { actions.showSurface(R.string.style_tab, EnumLabels.of(group)) },
            visibleIf = { !isOwn(it, surface) },
            group = group
        )
    }

    fun isOwn(prefs: LauncherPrefs, surface: SurfaceId): Boolean = StyleConfig.decode(prefs.styleConfig).isOwn(surface)
}

// Nebula: a row that sets the surface's own style, there only while it has
// one (SurfaceRows.own).
fun SettingItem.ownOnly(surface: SurfaceId): SettingItem = hiddenWhen { prefs ->
    SettingItem.HiddenBy(R.string.surface_own_style, SettingItem.HiddenBy.Needs.ON)
        .takeIf { !SurfaceRows.isOwn(prefs, surface) }
}
