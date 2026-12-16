package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.search.CardSearchProvider
import com.supernova.launcher.search.ContactSearchProvider
import com.supernova.launcher.search.FolderSearchProvider
import com.supernova.launcher.search.MathSearchProvider
import com.supernova.launcher.search.PhoneSettingsProvider
import com.supernova.launcher.search.QuickActionProvider
import com.supernova.launcher.search.ShortcutSearchProvider
import com.supernova.launcher.search.SiteAppProvider
import com.supernova.launcher.search.WebSearchProvider

// Nebula: which search providers run, by the settings of the search they run
// in (WebSearch.session); out of SearchController, which is big enough.
internal object SearchSwitches {

    fun on(id: String, prefs: LauncherPrefs, hasCards: Boolean): Boolean = when (id) {
        MathSearchProvider.ID -> prefs.searchCalculator
        // "Open in <app>" is a quick action too.
        QuickActionProvider.ID, SiteAppProvider.ID -> SearchBarConfig.decode(prefs.searchBarConfig).finds.actions
        PhoneSettingsProvider.ID -> SearchBarConfig.decode(prefs.searchBarConfig).finds.phoneSettings
        ShortcutSearchProvider.ID -> prefs.searchShortcuts
        FolderSearchProvider.ID -> prefs.searchFolders
        CardSearchProvider.ID -> prefs.searchCards && hasCards
        ContactSearchProvider.ID -> prefs.searchContacts
        WebSearchProvider.ID -> prefs.searchWeb
        else -> true
    }
}
