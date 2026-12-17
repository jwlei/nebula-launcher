package com.supernova.launcher.ui

import android.widget.EditText
import androidx.core.view.isVisible
import com.google.android.material.tabs.TabLayout
import com.supernova.launcher.R

// The add sheet's Widgets / Shortcuts tabs, for edit mode's sheet and the
// menu's alike. The row shows only when both tabs have anything; the
// search above it narrows whichever tab is showing and keeps its text
// across a switch.
class WidgetPickerTabs(
    private val tabs: TabLayout,
    private val search: EditText,
    private val adapter: WidgetPickerAdapter,
    // Whether the sheet shows its list now: edit mode's holds a padlock in
    // its place while the layout is locked, and the tabs go with the list.
    private val listShown: () -> Boolean = { true }
) {
    // Whether more than one tab has anything, so the row is worth showing.
    var wanted = false
        private set

    init {
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                adapter.tab = WidgetPickerTab.entries[tab.position]
                hint()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        adapter.onTabsOffered = { offered ->
            wanted = offered.size > 1
            tabs.isVisible = wanted && listShown()
            tabs.getTabAt(adapter.tab.ordinal)?.takeIf { !it.isSelected }?.select()
            hint()
        }
        hint()
    }

    // The settings pages' colours, as the rest of the sheet wears them.
    fun paint(look: PickerLook) {
        tabs.setTabTextColors(look.muted, look.ink)
        tabs.setSelectedTabIndicatorColor(look.accent)
    }

    private fun hint() = search.setHint(
        if (adapter.tab == WidgetPickerTab.WIDGETS) R.string.search_widgets_hint else R.string.search_shortcuts_hint
    )
}
