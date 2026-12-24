package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.AutoBackupSummary
import com.supernova.launcher.data.BackupHomePage
import com.supernova.launcher.data.BackupPayload
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Setup
import com.supernova.launcher.data.SetupChanges
import com.supernova.launcher.data.SkippedApps
import com.supernova.launcher.modes.HomePieceLabels
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.ListWords
import com.supernova.launcher.ui.settings.preview.BackupHomeView
import com.supernova.launcher.ui.settings.preview.BackupIcons
import com.supernova.launcher.ui.theme.AccentTheme
import com.supernova.launcher.ui.theme.PresetName
import com.supernova.launcher.ui.theme.ThemeFile
import com.supernova.launcher.ui.theme.ThemeFiles

// Nebula: what a backup holds, in the words its card says it in, beside what
// is in use now. Reads and renders, so off the main thread.
internal class AutoBackupFacts(private val context: Context, viewModel: LauncherViewModel, private val now: Setup) {

    // dot: a colour shown before the text.
    class Fact(@param:StringRes val label: Int, val text: String, @param:ColorInt val dot: Int? = null)

    // changes: where it differs from the setup now; null when that couldn't
    // be told.
    class Details(
        val facts: List<Fact>,
        val changes: List<SetupChanges.Part>?,
        val picture: BackupHomeView.Picture?
    )

    private val catalog = viewModel.appCatalog()
    private val icons = BackupIcons(context, viewModel)

    fun of(payload: BackupPayload): Details {
        val setup = Setup(payload.model, payload.prefs)
        // An app that is private or hidden, then or now, is never named or
        // drawn: this page asks for no lock.
        val unnamed = SkippedApps.unnamed(setup.prefs) + SkippedApps.unnamed(now.prefs)
        val summary = AutoBackupSummary.of(setup, unnamed)
        return Details(
            facts = listOf(
                Fact(R.string.settings_section_home, home(summary)),
                Fact(R.string.settings_section_dock, dock(summary)),
                Fact(R.string.settings_section_drawer, drawer(summary)),
                Fact(R.string.launcher_style, context.getString(HomePieceLabels.of(summary.mode))),
                Fact(R.string.style_tab, look(setup.prefs, payload.themes), AccentTheme.color(context, setup.prefs)),
                Fact(R.string.icon_pack, iconPack(setup.prefs))
            ),
            changes = runLogged("compare a backup") { SetupChanges.between(setup, now) }.getOrNull(),
            picture = runLogged("draw a backup's home page") {
                BackupHomePage.of(setup, unnamed).let { BackupHomeView.Picture(it, icons.of(it)) }
            }.getOrNull()
        )
    }

    private fun home(summary: AutoBackupSummary): String {
        val pages = context.resources.getQuantityString(R.plurals.auto_backup_pages, summary.pages, summary.pages)
        val grid = summary.grid?.let { (cols, rows) -> context.getString(R.string.onboarding_grid_size, cols, rows) }
        val items = joined(
            counted(R.plurals.custom_icon_apps, summary.apps),
            counted(R.plurals.custom_icon_folders, summary.folders),
            counted(R.plurals.widget_count, summary.widgets)
        )
        return joined(pages, grid) + "\n" + items.ifEmpty { context.getString(R.string.group_empty) }
    }

    private fun dock(summary: AutoBackupSummary): String = when {
        !summary.dockEnabled -> context.getString(R.string.mode_off)
        summary.dock.isEmpty() -> context.getString(R.string.group_empty)
        else -> summary.dockLine.ifEmpty { counted(R.plurals.drawer_dock_entries_count, summary.dock.size).orEmpty() }
    }

    private fun drawer(summary: AutoBackupSummary): String = joined(
        counted(R.plurals.auto_backup_tabs, summary.tabs),
        counted(R.plurals.custom_icon_folders, summary.drawerFolders)
    ).ifEmpty { context.getString(R.string.auto_backup_drawer_plain) }

    // The saved theme or the preset worn, as the Theme page names it, and
    // light or dark.
    private fun look(prefs: LauncherPrefs, themes: List<ThemeFile>): String {
        val worn = ThemeFiles.of(prefs, "")
        val theme = themes.firstOrNull { ThemeFiles.sameLook(it, worn) }?.name
        val preset = PresetName.of(prefs)
        val name = if (theme == null || PresetRow.namesPreset(preset, theme)) {
            PresetRow.subtitle(context, preset)
        } else {
            theme
        }
        return joined(name, context.getString(EnumLabels.of(prefs.themeMode)))
    }

    private fun iconPack(prefs: LauncherPrefs): String =
        prefs.iconPack.ifEmpty { null }?.let(catalog::iconPackLabel) ?: context.getString(R.string.icon_pack_system)

    // Null for none of them.
    private fun counted(@androidx.annotation.PluralsRes text: Int, count: Int): String? =
        if (count > 0) context.resources.getQuantityString(text, count, count) else null

    private fun joined(vararg parts: String?): String =
        parts.filterNotNull().joinToString(context.getString(R.string.separator))

    companion object {
        val NONE = Details(emptyList(), changes = null, picture = null)

        // How it compares to the setup now, for the foot of its card.
        fun comparison(context: Context, changes: List<SetupChanges.Part>): String =
            if (changes.isEmpty()) {
                context.getString(R.string.auto_backup_same)
            } else {
                val parts = changes.map { context.getString(name(it)) }
                context.getString(R.string.auto_backup_differs, ListWords.join(context, parts))
            }

        @StringRes
        private fun name(part: SetupChanges.Part): Int = when (part) {
            SetupChanges.Part.HOME -> R.string.auto_backup_part_home
            SetupChanges.Part.DOCK -> R.string.auto_backup_part_dock
            SetupChanges.Part.DRAWER -> R.string.auto_backup_part_drawer
            SetupChanges.Part.LOOK -> R.string.auto_backup_part_look
            SetupChanges.Part.OTHER -> R.string.auto_backup_part_other
        }
    }
}
