package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ActivitySettingsBinding

// Nebula: the Changed settings list is the main list's search with nothing
// typed (SettingsActivity.changedItems). It is a page of its own to the
// person using it: it has its own title, and another tab ends it (R-006).
internal object ChangedPage {

    // Whether the main list shows the Changed list now.
    fun shows(searchActive: Boolean, query: CharSequence?): Boolean = searchActive && query.isNullOrBlank()

    // The main list's title: the tab's, or Changed settings over that list.
    @StringRes
    fun title(styleTab: Boolean, changed: Boolean): Int = when {
        changed -> R.string.changed_settings
        styleTab -> R.string.style_tab
        else -> R.string.settings
    }

    // Nebula (Q9): shown as a page, as any sub-page is: the toolbar with its
    // back arrow and the list's title, no tabs. Only over the main lists: a
    // page's own search is a search in that page.
    fun asPage(searchActive: Boolean, query: CharSequence?, inSection: Boolean): Boolean =
        !inSection && shows(searchActive, query)

    // Nebula (B13): the Theme list, opened from its row on the main list, is
    // shown as a page too, as the rows beside it open theirs; the Theme tab
    // still shows it as a tab. Null over a main list shown as itself.
    @StringRes
    fun pageTitle(changed: Boolean, themeFromRow: Boolean): Int? = when {
        changed -> R.string.changed_settings
        themeFromRow -> R.string.style_tab
        else -> null
    }

    // Whether a page's More menu, Reset this page, has anything it could
    // reset: Backup, About, Permissions and Drawer tabs and folders have
    // not, and it only ever said they were at their defaults. item is the
    // page of one folder or widget, which resets what it keeps outside the
    // prefs.
    fun canReset(section: SettingsSection?, item: ItemPage?): Boolean =
        section != null && (section.title == item?.section?.title || section.items.any { it.reset != null })

    // The toolbar for the page showing; title for a main list shown as a
    // page (pageTitle), which has neither search nor a page menu. A page's
    // menu (menu, where it has one) goes while its search is open.
    fun toolbar(binding: ActivitySettingsBinding, @StringRes title: Int?, searchActive: Boolean, menu: Boolean) {
        binding.settingsSearchButton.isVisible = title == null
        binding.settingsMoreButton.isVisible = menu && !searchActive && title == null
        if (title == null) return
        binding.settingsTitleBox.isVisible = true
        binding.settingsTitle.setText(title)
        binding.settingsTitlePlace.isVisible = false
        binding.settingsTitle.updatePadding(bottom = 0)
    }
}
