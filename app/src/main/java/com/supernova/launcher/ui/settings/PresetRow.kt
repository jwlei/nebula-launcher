package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.PresetName

// Nebula: Presets, first on the Theme page: which one the surfaces wear, its
// name with "changed" once any of them was changed (PresetName), and a tap
// to the gallery (PresetSheet).
object PresetRow {

    fun row(context: Context, onClick: () -> Unit): SettingItem = SettingItem.Row(
        R.string.presets,
        subtitle = { subtitle(context, PresetName.of(it)) },
        onClick = onClick,
        look = SettingItem.RowLook(R.drawable.ic_style_preset)
    ).describedBy(R.string.presets_summary).leadingCard()

    private fun subtitle(context: Context, shown: PresetName.Shown): String {
        val preset = shown.preset ?: return context.getString(R.string.preset_custom)
        val name = context.getString(preset.label)
        return if (shown.changed) context.getString(R.string.preset_changed, name) else name
    }

    // My themes, under it: the looks the user saved (ThemesSheet).
    fun themes(context: Context, onClick: () -> Unit): SettingItem = SettingItem.Row(
        R.string.themes,
        subtitle = { context.getString(R.string.themes_summary) },
        onClick = onClick,
        look = SettingItem.RowLook(R.drawable.ic_style_preset)
    ).describedBy(R.string.themes_summary)
}
