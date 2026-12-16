package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.ColorPresets

// Nebula: Presets, first on the Theme page: which one the surfaces wear, or
// Custom once any of them was changed, and a tap to the gallery (PresetSheet).
object PresetRow {

    fun row(context: Context, onClick: () -> Unit): SettingItem = SettingItem.Row(
        R.string.presets,
        subtitle = { context.getString(ColorPresets.of(it)?.label ?: R.string.preset_custom) },
        onClick = onClick,
        look = SettingItem.RowLook(R.drawable.ic_style_preset)
    ).describedBy(R.string.presets_summary).leadingCard()

    // My themes, under it: the looks the user saved (ThemesSheet).
    fun themes(context: Context, onClick: () -> Unit): SettingItem = SettingItem.Row(
        R.string.themes,
        subtitle = { context.getString(R.string.themes_summary) },
        onClick = onClick,
        look = SettingItem.RowLook(R.drawable.ic_style_preset)
    ).describedBy(R.string.themes_summary)
}
