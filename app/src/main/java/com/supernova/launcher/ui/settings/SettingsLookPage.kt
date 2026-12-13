package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: everything that colours Settings itself, on one page under its
// preview, opened from the Theme page. Each row is greyed while one over it
// has the colours: Material You over all of them, a picked background over
// the page colour.
object SettingsLookPage {

    // mode: the Light or dark row, the catalogue's to build.
    fun section(
        context: Context,
        viewModel: LauncherViewModel,
        actions: SettingsCatalogue.Actions,
        mode: SettingItem
    ) = SettingsSection(
        R.string.settings_look,
        listOf(
            SettingItem.Preview(PreviewKind.SETTINGS),
            SettingItem.Header(R.string.surface_colors),
            mode,
            SettingsColorsRow.material(viewModel),
            SettingsColorsRow.row(context, viewModel, actions.pickSolidColor)
                .blockedWhen { prefs -> R.string.settings_background_covers.takeIf { hasBackground(prefs) } }
                .waitsOn(R.string.material_surfaces, MaterialSurfaces::inSettings),
            SettingItem.StyleTarget(
                R.string.settings_own_colors, SurfaceId.SETTINGS, { actions.openStylePicker(SurfaceId.SETTINGS) }
            ).waitsOn(R.string.material_surfaces, MaterialSurfaces::inSettings)
        )
    )

    // Its row on the Theme page.
    fun link(context: Context, actions: SettingsCatalogue.Actions): SettingItem = SettingItem.Row(
        R.string.settings_look,
        subtitle = { prefs ->
            val mode = context.getString(prefs.settingsScheme.label)
            if (MaterialSurfaces.inSettings(prefs)) {
                context.getString(R.string.settings_look_material, mode)
            } else {
                mode
            }
        },
        onClick = { actions.showSurface(R.string.settings_look, 0) }
    )

    private fun hasBackground(prefs: LauncherPrefs): Boolean =
        !MaterialSurfaces.settingsStyle(StyleConfig.decode(prefs.styleConfig), prefs).surface.isDefault
}
