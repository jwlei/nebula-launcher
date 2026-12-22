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
import com.supernova.launcher.ui.destructive
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.PresetSampleView
import com.supernova.launcher.ui.theme.SavedThemes
import com.supernova.launcher.ui.theme.ThemeFile
import com.supernova.launcher.ui.theme.ThemeFiles

// Nebula: My themes, the looks the user saved (SavedThemes), each drawn as
// it would look, large, in a page-tall carousel, the one worn now ringed. As
// presets, a tap only looks: Apply theme, under them, asks first, then wears
// the one in the middle. A hold updates, shares, exports, renames or deletes
// it. The first tile saves the look in use, the last brings one in from a
// file: those run on a tap.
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

        // A whole backup, the saved themes in it; onEnd once it is over,
        // made or not.
        fun makeBackup(onEnd: () -> Unit)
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
        val saveName = activity.getString(R.string.theme_save_tile)
        val save = SampleSheet.Sample(saveName, glyph(look, SAVE_GLYPH), direct = true) {
            val names = themes.map { it.name }
            val free = SavedThemes.freeName(activity.getString(R.string.theme_default_name), names)
            askName(R.string.theme_name_title, free, ThemeNameCheck.Rule(names, replacing = true)) { name ->
                store.save(ThemeFiles.of(prefs(), name))
                show()
            }
        }
        val bringName = activity.getString(R.string.theme_import_tile)
        val bring = SampleSheet.Sample(bringName, glyph(look, IMPORT_GLYPH), direct = true) { host.pickImport() }
        val all = listOf(save) + saved + bring
        val set = SampleSheet.Apply(activity.getString(R.string.theme_set)) { index, close ->
            // Save and Import are never picked: a tap runs them.
            themes.getOrNull(index - 1)?.let { theme ->
                confirm(theme) {
                    close()
                    all[index].onPick()
                }
            }
        }
        SampleSheet(look).showCarousel(
            activity.getString(R.string.themes), activity.getString(R.string.themes_about), all, set
        )
    }

    // A theme replaces every colour picked, as a preset does: asked first.
    private fun confirm(theme: ThemeFile, onYes: () -> Unit) {
        MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.theme_set_q, theme.name))
            .setMessage(R.string.theme_set_message)
            .setPositiveButton(R.string.theme_set) { _, _ -> onYes() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun menu(look: PickerLook, theme: ThemeFile) {
        val rows = listOf<Pair<Int, () -> Unit>>(
            R.string.theme_share to { host.share(theme) },
            R.string.theme_export to { host.export(theme) },
            R.string.theme_update to { confirmUpdate(theme) },
            R.string.theme_rename to { rename(theme) },
            R.string.theme_delete to { confirmDelete(theme) }
        )
        PickSheet(look, theme.name, rows.map { activity.getString(it.first) })
            .one(onCancel = ::show) { index -> rows[index].second() }
    }

    // The look the theme holds is gone for good, so it is asked first. Make a
    // backup leaves the question open to come back to, and Replace waits for
    // it: the backup has to be written with the theme's old look in it.
    private fun confirmUpdate(theme: ThemeFile) {
        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.theme_update_q, theme.name))
            .setMessage(R.string.theme_update_message)
            .setPositiveButton(R.string.theme_update_yes) { _, _ -> update(theme) }
            .setNegativeButton(R.string.cancel) { _, _ -> show() }
            .setNeutralButton(R.string.theme_update_backup, null)
            .show()
            .destructive()
        val replace = dialog.getButton(DialogInterface.BUTTON_POSITIVE)
        val backup = dialog.getButton(DialogInterface.BUTTON_NEUTRAL)
        fun allow(on: Boolean) = listOf(replace, backup).forEach {
            it.isEnabled = on
            it.alpha = if (on) 1f else WAITING_ALPHA
        }
        // Set here, not in the builder, whose buttons close the dialog.
        backup.setOnClickListener {
            allow(false)
            host.makeBackup { allow(true) }
        }
    }

    // Nebula: the look in use kept under the theme's name, in place of the
    // one it held, so a theme can be tuned without saving a copy.
    private fun update(theme: ThemeFile) {
        store.save(ThemeFiles.of(prefs(), theme.name))
        show()
    }

    private fun rename(theme: ThemeFile) {
        val others = store.all().map { it.name } - theme.name
        val rule = ThemeNameCheck.Rule(others, replacing = false)
        askName(R.string.theme_rename, theme.name, rule, onCancel = ::show) { name ->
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
            .destructive()
    }

    // A name that is not empty and, for a rename, not another theme's. Saving
    // under a theme's own name replaces it, which the dialog says first
    // (ThemeNameCheck): Save again goes ahead.
    private fun askName(
        title: Int, start: String, rule: ThemeNameCheck.Rule, onCancel: () -> Unit = {}, onName: (String) -> Unit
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
        var warned: String? = null
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val name = ThemeFiles.clean(input.text?.toString().orEmpty())
            val problem = ThemeNameCheck.problem(name, rule, warned)
            warned = name.takeIf { problem == ThemeNameCheck.Problem.REPLACES }
            if (problem != null) {
                input.error = activity.getString(
                    when (problem) {
                        ThemeNameCheck.Problem.EMPTY -> R.string.theme_name_empty
                        ThemeNameCheck.Problem.TAKEN -> R.string.theme_name_taken
                        ThemeNameCheck.Problem.REPLACES -> R.string.theme_name_replaces
                    }
                )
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
        const val WAITING_ALPHA = 0.38f
        const val GLYPH_SP = 56f
        const val GLYPH_RADIUS_DP = 10
        const val SAVE_GLYPH = "+"
        const val IMPORT_GLYPH = "↓"
    }
}
