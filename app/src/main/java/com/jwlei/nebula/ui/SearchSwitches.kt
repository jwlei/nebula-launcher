package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.search.CardSearchProvider
import com.jwlei.nebula.search.ContactSearchProvider
import com.jwlei.nebula.search.FolderSearchProvider
import com.jwlei.nebula.search.MathSearchProvider
import com.jwlei.nebula.search.PhoneSettingsProvider
import com.jwlei.nebula.search.QuickActionProvider
import com.jwlei.nebula.search.ShortcutSearchProvider
import com.jwlei.nebula.search.SiteAppProvider
import com.jwlei.nebula.search.WebSearchProvider

// Nebula: which search providers run, by the Search page's settings, the
// same for every search.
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
