package com.jwlei.nebula.ui.settings

import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ActivitySettingsBinding

// Nebula: the Changed settings list is the main list's search with nothing
// typed (SettingsActivity.changedItems). It is a page of its own to the
// person using it: it has its own title, and another tab ends it (R-006).
internal object ChangedPage {

    fun shows(searchActive: Boolean, query: CharSequence?): Boolean = searchActive && query.isNullOrBlank()

    // Whether the list was made before the last change: listed has not one of
    // the rows changed now, or still has a value put back to its default. A
    // switch put back stays listed, and so do the rows it holds back.
    fun isOld(listed: List<SettingItem>, changed: List<SettingItem>, prefs: LauncherPrefs): Boolean =
        changed.any { it !in listed } ||
            listed.any { it !is SettingItem.Toggle && it !in changed && it.worksIn(prefs) }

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
    // reset: Backup, About, Permissions and Manage tabs and folders have not,
    // and it would only say they are at their defaults. item is the page of
    // one folder or widget, which resets what it keeps outside the prefs.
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
    }
}
