package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle

// Nebula: the rows for a surface's outline (SurfaceBorder) on its page: its
// width, then its colour while it has one. Both are kept in the surface's
// style, as its corner radius is.
object BorderSettings {

    // The catalogue's colour row (Rows.color), which this can't build itself.
    fun interface ColorRow {
        fun build(title: Int, current: (LauncherPrefs) -> String, default: Int, onPick: (String) -> Unit): SettingItem
    }

    fun width(context: Context, viewModel: LauncherViewModel, surface: SurfaceId): SettingItem.Slider =
        SettingItem.Slider(
            R.string.surface_border,
            min = 0, max = SurfaceBorder.MAX_DP,
            get = { styleOf(it, surface).borderWidth ?: 0 },
            set = { v -> edit(viewModel, surface) { it.copy(borderWidth = v.takeIf { v > 0 }) } },
            display = {
                if (it == 0) context.getString(R.string.mode_off) else context.getString(R.string.padding_dp_value, it)
            },
            preview = { p, v ->
                p.copy(styleConfig = withStyle(p, surface) { it.copy(borderWidth = v.takeIf { v > 0 }) })
            }
        )

    // Default: the surface's text, faint, as drawn without a colour.
    // hidden: why the surface's background isn't there to outline.
    fun color(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        hidden: (LauncherPrefs) -> SettingItem.HiddenBy? = { null },
        row: ColorRow
    ): SettingItem = row.build(
        R.string.surface_border_color,
        { styleOf(it, surface).borderColor.orEmpty() },
        SurfaceBorder.color(SurfaceStyle(), Styles.resolve(context, viewModel.state.value.prefs).of(surface).text)
    ) { hex -> edit(viewModel, surface) { it.copy(borderColor = hex.ifEmpty { null }) } }
        .hiddenWhen { prefs ->
            hidden(prefs) ?: SettingItem.HiddenBy(R.string.surface_border, SettingItem.HiddenBy.Needs.ON)
                .takeIf { (styleOf(prefs, surface).borderWidth ?: 0) == 0 }
        }

    private fun styleOf(prefs: LauncherPrefs, surface: SurfaceId): SurfaceStyle =
        StyleConfig.decode(prefs.styleConfig).styleFor(surface)

    private fun withStyle(prefs: LauncherPrefs, surface: SurfaceId, change: (SurfaceStyle) -> SurfaceStyle): String {
        val config = StyleConfig.decode(prefs.styleConfig)
        return config.with(surface, change(config.styleFor(surface))).encode()
    }

    private fun edit(viewModel: LauncherViewModel, surface: SurfaceId, change: (SurfaceStyle) -> SurfaceStyle) =
        viewModel.set(Pref.styleConfig, withStyle(viewModel.state.value.prefs, surface, change))
}
