package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.BackupHomePage
import com.supernova.launcher.data.BackupPayload
import com.supernova.launcher.data.ComparedHomes
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PlacedDiff
import com.supernova.launcher.data.PrivateKeys
import com.supernova.launcher.data.Setup
import com.supernova.launcher.data.SetupChanges
import com.supernova.launcher.data.SkippedApps
import com.supernova.launcher.data.isIn
import com.supernova.launcher.modes.HomePieceLabels
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.preview.BackupHomeView
import com.supernova.launcher.ui.settings.preview.BackupIcons
import com.supernova.launcher.ui.theme.PresetName
import com.supernova.launcher.ui.theme.ThemeFile
import com.supernova.launcher.ui.theme.ThemeFiles

// Nebula: what a restore of a backup would change in the setup in use, in
// short lines for its card. Reads and renders, so off the main thread.
internal class AutoBackupFacts(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val index: SettingsSearchIndex,
    private val now: Setup
) {

    // A part of the launcher, by its settings page's name, and what changes there.
    class Group(val title: String, val lines: List<String>)

    // changes: none for the same setup as now; null when that couldn't be told.
    class Details(val changes: List<Group>?, val picture: BackupHomeView.Picture?)

    private val icons = BackupIcons(context, viewModel)
    private val besides = BackupKinds(context, now)

    // payload: what a restore would write (LauncherRepository.backupSetup).
    fun of(payload: BackupPayload): Details {
        val then = Setup(payload.model, payload.prefs)
        val homes = ComparedHomes(then, now)
        // An app that is private or hidden, then or now, is never named or
        // drawn: this page asks for no lock.
        val unnamed = SkippedApps.unnamed(then.prefs) + SkippedApps.unnamed(now.prefs)
        return Details(
            changes = runLogged("compare a backup") { changes(payload, homes, unnamed) }.getOrNull(),
            picture = runLogged("draw a backup's home page") {
                BackupHomePage.of(homes.shown, unnamed).let { BackupHomeView.Picture(it, icons.of(it)) }
            }.getOrNull()
        )
    }

    // The home screen, dock and drawer first, then the look, then every other
    // setting in the order of its page, then by its kind what has no row.
    // None only where a restore would change nothing.
    private fun changes(payload: BackupPayload, homes: ComparedHomes, unnamed: Set<String>): List<Group> {
        val then = homes.then
        val now = homes.now
        val themes = payload.themes
        val lines = LinkedHashMap<String, MutableList<String>>()
        fun add(@StringRes title: Int, texts: List<String>) {
            if (texts.isNotEmpty()) lines.getOrPut(context.getString(title)) { mutableListOf() } += texts
        }
        if (then.mode != now.mode) {
            val (from, to) = listOf(now, then).map { context.getString(HomePieceLabels.of(it.mode)) }
            add(R.string.launcher_style, listOf(change(from, to)))
        }
        add(R.string.settings_section_home, placed(PlacedDiff.home(then, now), unnamed) + pages(then, now))
        add(R.string.settings_section_dock, placed(PlacedDiff.dock(then, now), unnamed))
        add(R.string.settings_section_drawer, drawer(then.prefs))
        val look = look(now.prefs, themes) to look(then.prefs, themes)
        val renamed = look.first != look.second
        if (renamed) add(R.string.style_tab, listOf(change(look.first, look.second)))
        // A theme that goes by another name is one line, not one for each of
        // its colours: the rest is compared with that theme already on.
        val like = if (renamed) dressed(now.prefs, then.prefs) else now.prefs
        val told = SettingsDiff(context, index, namesOf(viewModel.state.value.apps, unnamed)).of(like, then.prefs)
        told.lines.forEach { lines.getOrPut(it.page) { mutableListOf() } += it.text }
        val kinds = besides.of(payload, homes) + BackupKind.untold(like, then.prefs, told.rows, homes.screenKey)
        kinds.sorted().forEach { kind ->
            val text = context.getString(kind.text)
            if (text !in lines[context.getString(kind.title)].orEmpty()) add(kind.title, listOf(text))
        }
        // Whatever else tells two setups apart has a line too.
        if (lines.isEmpty() && SetupChanges.between(then, now).isNotEmpty()) {
            add(BackupKind.SMALLER.title, listOf(context.getString(BackupKind.SMALLER.text)))
        }
        return lines.map { (title, texts) -> Group(title, texts) }
    }

    private fun placed(diff: PlacedDiff, unnamed: Set<String>): List<String> = listOfNotNull(
        named(diff.added, unnamed)?.let { context.getString(R.string.auto_backup_adds, it) },
        named(diff.removed, unnamed)?.let { context.getString(R.string.auto_backup_removes, it) },
        context.getString(R.string.auto_backup_moves).takeIf { diff.moved },
        context.getString(R.string.auto_backup_edits).takeIf { diff.edited }
    )

    // "Maps, Mail +2, 1 widget"; null for none.
    private fun named(items: List<LauncherItem>, unnamed: Set<String>): String? {
        val (widgets, rest) = items.partition { it.itemType == ItemType.WIDGET }
        val names = rest.mapNotNull { item ->
            item.givenName.trim().takeUnless { it.isEmpty() || item.isIn(unnamed) }
        }.take(NAMED)
        val more = rest.size - names.size
        val apps = when {
            names.isEmpty() -> counted(R.plurals.custom_icon_apps, more)
            more > 0 -> names.joinToString(", ") + " +$more"
            else -> names.joinToString(", ")
        }
        return listOfNotNull(apps, counted(R.plurals.widget_count, widgets.size)).joinToString(", ").ifEmpty { null }
    }

    private fun pages(then: Setup, now: Setup): List<String> =
        listOfNotNull(count(R.plurals.auto_backup_pages, now.model.pageCount, then.model.pageCount))

    private fun drawer(then: LauncherPrefs): List<String> {
        if (SetupChanges.compared(then) == SetupChanges.compared(now.prefs)) return emptyList()
        val (from, to) = listOf(now.prefs, then).map { prefs ->
            prefs.drawerGroups.mapNotNull(DrawerGroup::decode).groupingBy { it.type }.eachCount()
        }
        fun count(@PluralsRes text: Int, type: DrawerGroupType) = count(text, from[type] ?: 0, to[type] ?: 0)
        return listOfNotNull(
            count(R.plurals.auto_backup_tabs, DrawerGroupType.TAB),
            count(R.plurals.custom_icon_folders, DrawerGroupType.FOLDER)
        ).ifEmpty { listOf(context.getString(R.string.auto_backup_groups)) }
    }

    // The saved theme or the preset worn, as the Theme page names it.
    private fun look(prefs: LauncherPrefs, themes: List<ThemeFile>): String {
        val worn = ThemeFiles.of(prefs, "")
        val theme = themes.firstOrNull { ThemeFiles.sameLook(it, worn) }?.name
        val preset = PresetName.of(prefs)
        return if (theme == null || PresetRow.namesPreset(preset, theme)) PresetRow.subtitle(context, preset) else theme
    }

    // "2 → 3 pages"; null for as many as now.
    private fun count(@PluralsRes text: Int, from: Int, to: Int): String? =
        if (from == to) null else change("$from", context.resources.getQuantityString(text, to, to))

    private fun change(from: String, to: String) = context.getString(R.string.auto_backup_change, from, to)

    // Null for none of them.
    private fun counted(@PluralsRes text: Int, count: Int): String? =
        if (count > 0) context.resources.getQuantityString(text, count, count) else null

    companion object {
        private const val NAMED = 3
        val NONE = Details(changes = null, picture = null)
    }
}

// Whether a text says the name of one of these apps.
private fun namesOf(apps: List<LaunchableApp>, unnamed: Set<String>): (CharSequence) -> Boolean {
    val labels = apps.filter { PrivateKeys.covers(unnamed, "${it.userSerial}/${it.packageName}/") }
        .map { it.label }.filter { it.isNotBlank() }
    return { text -> labels.any { text.contains(it, ignoreCase = true) } }
}

// The prefs with the theme of `like` put on.
private fun dressed(prefs: LauncherPrefs, like: LauncherPrefs): LauncherPrefs =
    LauncherPreferences.applied(prefs, ThemeFiles.writes(prefs, ThemeFiles.of(like, "")))
