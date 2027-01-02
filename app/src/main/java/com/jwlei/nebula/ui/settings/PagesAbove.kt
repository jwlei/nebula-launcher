package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R

// Nebula: where each settings page stands, for the toolbar's arrow: one level
// up, whatever led to the page. Back is the one that returns the way the pages
// were opened (PageTrail). A page not named here is on the main list.
internal object PagesAbove {

    // Each page opened from a row on another page, to the page it is a part
    // of. One linked from several stands under the surface it is about.
    private val above: Map<Int, Int> = mapOf(
        R.string.desktop_search_bar to R.string.settings_section_home,
        R.string.widgets_page to R.string.settings_section_home,
        EditModePage.TITLE to R.string.settings_section_home,
        // One widget's page, and one folder's.
        WidgetStylePage.TITLE to R.string.widgets_page,
        FolderStylePage.TITLE to R.string.settings_section_folders,
        R.string.drawer_search_bar to R.string.settings_section_drawer,
        R.string.drawer_tabs_folders to R.string.settings_section_drawer,
        R.string.smart_folders_tabs to R.string.settings_section_drawer,
        R.string.action_index_search to R.string.settings_section_drawer,
        R.string.drawer_dock to R.string.settings_section_drawer,
        TabBarPage.TITLE to R.string.settings_section_drawer,
        MenuItemsPage.TITLE to R.string.group_popup,
        BadgesPage.TITLE to R.string.settings_section_icons
    )

    // The pages the main list leaves out.
    val subPages: Set<Int> get() = above.keys

    fun of(page: Int): Int = above[page] ?: PageTrail.ROOT

    // Every page over this one, the main list first.
    fun all(page: Int): List<Int> =
        generateSequence(page) { at -> of(at).takeIf { at != PageTrail.ROOT } }.drop(1).toList().reversed()
}
