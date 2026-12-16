package com.supernova.launcher.ui.settings

import android.app.Activity
import android.content.DialogInterface
import android.graphics.Typeface
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DialogField
import com.supernova.launcher.ui.PickSheet
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.PresetSampleView
import com.supernova.launcher.ui.theme.SavedThemes
import com.supernova.launcher.ui.theme.ThemeFile
import com.supernova.launcher.ui.theme.ThemeFiles

// Nebula: My themes, the looks the user saved (SavedThemes), each drawn as
// it would look, the one worn now ringed. A tap wears one; a hold shares,
// exports, renames or deletes it. The first tile saves the look in use, the
// last brings one in from a file.
class ThemesSheet(
    private val activity: Activity,
    private val prefs: () -> LauncherPrefs,
    private val store: SavedThemes,
    private val host: Host
) {

    interface Host {
        // kept: the look in use is saved already, as a theme or a preset.
        fun wear(theme: ThemeFile, kept: Boolean)
        fun share(theme: ThemeFile)
        fun export(theme: ThemeFile)
        fun pickImport()
    }

    fun show() {
        val now = prefs()
        val look = PickerLook.of(activity, now)
        val themes = store.all()
        val current = ThemeFiles.of(now, "")
        val kept = themes.any { ThemeFiles.sameLook(it, current) } || ColorPresets.isUntouched(now)
        val saved = themes.map { theme ->
            val worn = LauncherPreferences.applied(now, ThemeFiles.writes(now, theme))
            SampleSheet.Sample(
                theme.name, PresetSampleView(activity, worn),
                chosen = ThemeFiles.sameLook(theme, current),
                onHold = { menu(look, theme) }
            ) { host.wear(theme, kept) }
        }
        val save = SampleSheet.Sample(activity.getString(R.string.theme_save_tile), glyph(look, SAVE_GLYPH)) {
            val free = SavedThemes.freeName(activity.getString(R.string.theme_default_name), themes.map { it.name })
            askName(R.string.theme_name_title, free, taken = { false }) { name ->
                store.save(ThemeFiles.of(prefs(), name))
                show()
            }
        }
        val bring = SampleSheet.Sample(activity.getString(R.string.theme_import_tile), glyph(look, IMPORT_GLYPH)) {
            host.pickImport()
        }
        SampleSheet(look, COLUMNS, SAMPLE_HEIGHT_DP).show(
            activity.getString(R.string.themes), activity.getString(R.string.themes_about), listOf(save) + saved + bring
        )
    }

    private fun menu(look: PickerLook, theme: ThemeFile) {
        val rows = listOf<Pair<Int, () -> Unit>>(
            R.string.theme_share to { host.share(theme) },
            R.string.theme_export to { host.export(theme) },
            R.string.theme_rename to { rename(theme) },
            R.string.theme_delete to { confirmDelete(theme) }
        )
        PickSheet(look, theme.name, rows.map { activity.getString(it.first) })
            .one(onCancel = ::show) { index -> rows[index].second() }
    }

    private fun rename(theme: ThemeFile) {
        val others = store.all().map { it.name } - theme.name
        askName(R.string.theme_rename, theme.name, taken = { it in others }, onCancel = ::show) { name ->
            if (name != theme.name) store.rename(theme.name, name)
            show()
        }
    }

    private fun confirmDelete(theme: ThemeFile) {
        MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.theme_delete_q, theme.name))
            .setMessage(R.string.theme_delete_message)
            .setPositiveButton(R.string.theme_delete) { _, _ ->
                store.delete(theme.name)
                show()
            }
            .setNegativeButton(R.string.cancel) { _, _ -> show() }
            .show()
    }

    // A name that is not empty and, for a rename, not another theme's. Saving
    // under a theme's own name replaces it, which the dialog says first.
    private fun askName(
        title: Int, start: String, taken: (String) -> Boolean, onCancel: () -> Unit = {}, onName: (String) -> Unit
    ) {
        val input = EditText(activity).apply {
            hint = activity.getString(R.string.theme_name_hint)
            setText(start)
            setSelection(text.length)
            setSingleLine()
            filters = arrayOf(InputFilter.LengthFilter(ThemeFiles.NAME_MAX))
        }
        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setView(DialogField.wrap(input))
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel) { _, _ -> onCancel() }
            .show()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val name = ThemeFiles.clean(input.text?.toString().orEmpty())
            val problem = when {
                name.isEmpty() -> R.string.theme_name_empty
                taken(name) -> R.string.theme_name_taken
                else -> null
            }
            if (problem != null) {
                input.error = activity.getString(problem)
            } else {
                dialog.dismiss()
                onName(name)
            }
        }
    }

    // The tiles that are no theme: a sign on a plate where a theme is drawn.
    private fun glyph(look: PickerLook, sign: String): View = TextView(activity).apply {
        text = sign
        textSize = GLYPH_SP
        typeface = Typeface.DEFAULT
        gravity = Gravity.CENTER
        setTextColor(look.muted)
        background = look.plate(look.tinted, GLYPH_RADIUS_DP)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private companion object {
        const val COLUMNS = 3
        const val SAMPLE_HEIGHT_DP = 150
        const val GLYPH_SP = 34f
        const val GLYPH_RADIUS_DP = 10
        const val SAVE_GLYPH = "+"
        const val IMPORT_GLYPH = "↓"
    }
}
