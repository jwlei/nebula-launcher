package com.jwlei.nebula.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

// An unreadable file is replaced rather than thrown on every read
// (StoreRecovery).
val Context.nebulaStore by preferencesDataStore(
    name = RenamedFiles.SETTINGS,
    produceMigrations = {
        listOf(
            // Nebula: first, so the others see today's names.
            RenamedClasses.Migration { it[StoreKeys.renameToFinish] = true },
            BlurTenths.Migration, IndexButtonMove, RetiredPrefs.Migration, SearchUnify.Migration,
            FolderBehindMove.Migration, EvenRowsMove.Migration, DockPaddingMove.Migration,
            FolderAppsMove.Migration
        )
    },
    corruptionHandler = ReplaceFileCorruptionHandler { failure ->
        StoreRecovery.onCorrupt(failure)
        emptyPreferences()
    }
).whole()

object StoreKeys {
    val model: Preferences.Key<String> = stringPreferencesKey("launcher_model")
    // Set once the first-run grid has been chosen for this screen; see DeviceProfile.
    val deviceProfileApplied: Preferences.Key<Boolean> = booleanPreferencesKey("device_profile_applied")
    val homePromptShown: Preferences.Key<Boolean> = booleanPreferencesKey("home_prompt_shown")

    // When Redraw all icons (Icons and labels) last ran. Every open activity's catalog
    // keeps its own cache, so the request travels through the store.
    // A signal, not a setting: not a backup item.
    val iconCacheCleared: Preferences.Key<Long> = longPreferencesKey("icon_cache_cleared")

    // Nebula: when the labels' own font file last changed (OwnFont), told the
    // same way: the labels are drawn again, the icons stay as they are.
    val labelFontChanged: Preferences.Key<Long> = longPreferencesKey("label_font_changed")

    // Onboarding gate: set once the wizard finishes or is skipped, or written
    // silently for pre-onboarding installs (grandfathering). Device-local
    // state like homePromptShown, not a LauncherPrefs field: it stays out of
    // writeAll and backups so a restored backup on a fresh device still
    // onboards that device.
    val onboardingDone: Preferences.Key<Boolean> = booleanPreferencesKey("onboarding_done")

    // Set once the fresh-install layout - the dock and first page's apps and
    // the search bar under the dock - has been planted, or its one shot
    // spent on a layout that wasn't empty. Device-local like the onboarding
    // gate, so the starting layout is a property of this install and a
    // restored backup never brings it back. See DefaultLayoutBuilder.
    val defaultLayoutSeeded: Preferences.Key<Boolean> = booleanPreferencesKey("default_layout_seeded")

    // Nebula: the step a first run was left on (OnboardingResume), so the
    // home screen opens it there again. Device-local like the onboarding
    // gate, and removed as the first run finishes.
    val onboardingStep: Preferences.Key<Int> = intPreferencesKey("onboarding_step")

    // Nebula: the drawer's settings as they were stored when part of them
    // could not be read and a change was written over them, for a build that
    // can read them, as unreadable_model.json is for the layout.
    val unreadDrawerExtras: Preferences.Key<String> = stringPreferencesKey("unread_drawer_extras")

    // Nebula: this install is from before Nebula's classes were renamed, and
    // what Android kept by them is still to be put back (widget/RenamedWidgets,
    // which removes this as it is done).
    val renameToFinish: Preferences.Key<Boolean> = booleanPreferencesKey("rename_to_finish")

    // Settings > Folders "Sort apps A-Z", retired (#156): it showed every
    // folder A-Z without changing its order, and kept apps from being
    // dragged into an order of their own. Read only to sort the folders of
    // a store or backup that had it on (FolderSort.allSorted), then dropped.
    val retiredFolderSortAz: Preferences.Key<Boolean> = booleanPreferencesKey("folder_sort_az")
}
