package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.PresetName
import com.supernova.launcher.ui.theme.SavedThemes
import com.supernova.launcher.ui.theme.ThemeNames
import com.supernova.launcher.ui.theme.WornTheme

// Nebula: Presets, first on the Theme page: which one the surfaces wear, its
// name with "changed" once any of them was changed (PresetName), and a tap
// to the gallery (PresetSheet). A theme keeps the name of the preset it grew
// from, so while one is worn My themes names it, and Presets says only what
// it is rather than calling the theme a changed preset.
object PresetRow {

    // Both, asking the same WornTheme.
    fun rows(context: Context, onPresets: () -> Unit, onThemes: () -> Unit): List<SettingItem> {
        val worn = WornTheme(SavedThemes(context), ThemeNames(context))
        return listOf(row(context, worn, onPresets), themes(context, worn, onThemes))
    }

    private fun row(context: Context, worn: WornTheme, onClick: () -> Unit): SettingItem = SettingItem.Row(
        R.string.presets,
        subtitle = { prefs ->
            val shown = PresetName.of(prefs)
            if (namesPreset(shown, worn.name(prefs))) subtitle(context, shown)
            else context.getString(R.string.presets_summary)
        },
        onClick = onClick,
        look = SettingItem.RowLook(R.drawable.ic_style_preset)
    ).describedBy(R.string.presets_summary).leadingCard()

    // A preset worn to the letter is named whichever theme has the same look.
    internal fun namesPreset(shown: PresetName.Shown, theme: String?): Boolean =
        theme == null || shown.preset != null && !shown.changed

    // An automatic backup's card names its look so too (AutoBackupFacts).
    internal fun subtitle(context: Context, shown: PresetName.Shown): String {
        val preset = shown.preset ?: return context.getString(R.string.preset_custom)
        val name = context.getString(preset.label)
        return if (shown.changed) context.getString(R.string.preset_changed, name) else name
    }

    // My themes, under it: the looks the user saved (ThemesSheet), by the
    // name of the one worn.
    private fun themes(context: Context, worn: WornTheme, onClick: () -> Unit): SettingItem = SettingItem.Row(
        R.string.themes,
        subtitle = { worn.name(it) ?: context.getString(R.string.themes_summary) },
        onClick = onClick,
        look = SettingItem.RowLook(R.drawable.ic_style_preset)
    ).describedBy(R.string.themes_summary)
}
