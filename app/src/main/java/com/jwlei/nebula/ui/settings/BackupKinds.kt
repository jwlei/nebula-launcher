package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.BackupPayload
import com.jwlei.nebula.data.ComparedHomes
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrefLeaves
import com.jwlei.nebula.data.Setup
import com.jwlei.nebula.data.WidgetPlace
import com.jwlei.nebula.modes.LauncherModes
import com.jwlei.nebula.ui.theme.SavedThemes
import com.jwlei.nebula.widget.KeptLooks
import com.jwlei.nebula.widget.LookChanges

// Nebula: what a restore changes besides the settings and the home screen its
// card compares. now: the setup in use.
internal class BackupKinds(private val context: Context, private val now: Setup) {

    private val themes by lazy { SavedThemes(context).all() }
    private val items by lazy { LauncherModes.itemsOf(now.model) }
    private val looks by lazy { KeptLooks.collect(context, WidgetPlace.ofItems(items)) }

    fun of(payload: BackupPayload, homes: ComparedHomes): Set<BackupKind> {
        val model = payload.model
        val widgets = LauncherModes.itemsOf(model)
        val feed = model.feedCards != now.model.feedCards || model.feedOrder != now.model.feedOrder
        return listOfNotNull(
            BackupKind.OTHER_SCREENS.takeIf { homes.otherScreens },
            BackupKind.OTHER_STYLES.takeIf { homes.otherStyles },
            BackupKind.WIDGET_LOOKS.takeIf { LookChanges.any(widgets, payload.widgetLooks, items, looks) },
            BackupKind.FEED.takeIf { feed },
            BackupKind.THEMES.takeIf { payload.themes.any { SavedThemes.isNew(it, themes) } },
            BackupKind.APP_EDITS.takeIf { model.appOverrides != now.model.appOverrides }
        ).toSet()
    }
}

// Nebula: what a restore changes that no settings row tells of, by its kind,
// for a line on the backup's card (AutoBackupFacts): the part of the launcher
// it is in, and what it is.
internal enum class BackupKind(@StringRes val title: Int, @StringRes val text: Int) {
    OTHER_SCREENS(R.string.settings_section_home, R.string.auto_backup_screens),
    OTHER_STYLES(R.string.settings_section_home, R.string.auto_backup_styles),
    FAVORITES(R.string.settings_section_home, R.string.list_favorites),
    WIDGET_LOOKS(R.string.settings_section_home, R.string.auto_backup_widget_looks),
    TABS(R.string.settings_section_drawer, R.string.auto_backup_groups),
    DRAWER_ORDER(R.string.settings_section_drawer, R.string.auto_backup_order),
    DRAWER_DOCK(R.string.settings_section_drawer, R.string.drawer_dock),
    HIDDEN(R.string.settings_section_drawer, R.string.hidden_apps),
    PRIVATE(R.string.settings_section_drawer, R.string.locked_apps),
    SHORTCUTS(R.string.auto_backup_other, R.string.popup_row_shortcuts),
    FOLDER_LOOKS(R.string.settings_section_folders, R.string.auto_backup_folder_looks),
    GESTURES(R.string.gestures, R.string.auto_backup_gestures),
    FEED(R.string.settings_section_feed, R.string.auto_backup_feed),
    THEMES(R.string.style_tab, R.string.auto_backup_themes),
    APP_EDITS(R.string.auto_backup_other, R.string.auto_backup_app_edits),
    SMALLER(R.string.auto_backup_other, R.string.auto_backup_unlisted);

    companion object {

        // The kinds of the settings that differ and that none of the rows,
        // which have their own lines, tells of. screen: the one whose home
        // screen is compared (ComparedHomes), its grid read as the grid.
        fun untold(now: LauncherPrefs, then: LauncherPrefs, rows: List<SettingItem>, screen: String): Set<BackupKind> {
            val kinds = LinkedHashSet<BackupKind>()
            PrefLeaves.of(now, then).forEach { leaf ->
                val kind = of(leaf.field, leaf.path, screen)
                if (kind != null && kind !in kinds && rows.none { it.tells(leaf, now, then) }) kinds += kind
            }
            return kinds
        }

        // Either way round: a value of a page's own reads as nothing until
        // the page has its own, which is another value.
        private fun SettingItem.tells(leaf: PrefLeaves.Leaf, now: LauncherPrefs, then: LauncherPrefs): Boolean =
            reset?.run { differs(now, leaf.brought) || differs(then, leaf.kept) } == true

        // Null for what the card tells in another way.
        internal fun of(field: String, path: List<String>, screen: String): BackupKind? = when (field) {
            "drawerGroups" -> null
            "hiddenApps" -> HIDDEN
            "shortcutMenus" -> SHORTCUTS
            "lockedApps" -> PRIVATE
            "gestureBindings", "homeButtonAction" -> GESTURES
            "drawerExtras" -> ofDrawer(path)
            "homeScreens" -> ofHome(path, screen)
            else -> SMALLER
        }

        private fun ofDrawer(path: List<String>): BackupKind = when (path.firstOrNull()) {
            "dock" -> if (path.getOrNull(1) == "gestures") GESTURES else DRAWER_DOCK
            "orders" -> DRAWER_ORDER
            "folderLooks" -> FOLDER_LOOKS
            "allTab" -> TABS
            else -> SMALLER
        }

        private fun ofHome(path: List<String>, screen: String): BackupKind? = when (path.firstOrNull()) {
            // The launcher style, a line of its own.
            "mode", "experimental" -> null
            "gestures" -> GESTURES
            "screens" -> OTHER_SCREENS.takeUnless { path.getOrNull(1) == "grids" && path.getOrNull(2) == screen }
            "list" -> if (path.getOrNull(1) == "favorites") FAVORITES else SMALLER
            else -> SMALLER
        }
    }
}
