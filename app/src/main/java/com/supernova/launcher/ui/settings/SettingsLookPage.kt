package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.inMode

// Nebula: everything that colours Settings itself, on one page under its
// preview, opened from the Theme page. Its colours are greyed while the
// palette has them.
object SettingsLookPage {

    fun section(
        context: Context,
        viewModel: LauncherViewModel,
        actions: SettingsCatalogue.Actions
    ) = SettingsSection(
        R.string.settings_look,
        listOf(
            SettingItem.Preview(PreviewKind.SETTINGS),
            SettingItem.Header(R.string.surface_colors),
            SettingsColorsRow.row(context, viewModel, actions.pickChoice),
            SettingItem.StyleTarget(
                R.string.settings_own_colors, SurfaceId.SETTINGS, { actions.openStylePicker(SurfaceId.SETTINGS) }
            ).waitsOn(R.string.color_palette, MaterialSurfaces::inSettings),
            // Nebula: kept with Settings' own state, not the launcher's (PreviewFold).
            SettingItem.Toggle(
                R.string.preview_auto_collapse,
                get = { PreviewFold.autoCollapse(context) },
                set = { PreviewFold.setAutoCollapse(context, it) },
                subtitle = R.string.preview_auto_collapse_summary
            )
        )
    )

    // Its row on the Theme page.
    fun link(context: Context, actions: SettingsCatalogue.Actions): SettingItem = SettingItem.Row(
        R.string.settings_look,
        subtitle = { prefs ->
            val own = StyleConfig.decode(prefs.styleConfig).styleFor(SurfaceId.SETTINGS)
                .inMode(ThemedColors.isNight(context))
            context.getString(
                when {
                    MaterialSurfaces.inSettings(prefs) || own.isEmpty() -> SettingsColorsRow.label(prefs.settingsColors)
                    else -> R.string.palette_custom
                }
            )
        },
        onClick = { actions.showSurface(R.string.settings_look, 0) },
        look = SettingItem.RowLook(icon = R.drawable.ic_tab_style)
    )
}
