package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: everything that colours Settings itself, on one page under its
// preview, opened from the Theme page. Its colours are greyed while Material
// You has them.
object SettingsLookPage {

    // mode: the Light or dark row, the catalogue's to build.
    fun section(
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
        onClick = { actions.showSurface(R.string.settings_look, 0) },
        look = SettingItem.RowLook(icon = R.drawable.ic_tab_style)
    )
}
