package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Where a greyed row's tap leads.
class NeededRowTest {

    private val prefs = com.jwlei.nebula.data.LauncherPrefs()
    private fun row(title: Int = R.string.folder_badges) = SettingItem.Row(title, onClick = {})

    // The texts named needs_... are the reasons a row gives: one added without
    // a place here would leave its row with a tap that does nothing.
    @Test
    fun everyReasonLeadsSomewhereOrIsKnownNotTo() {
        val reasons = SearchModel.names.filterValues { it.startsWith("needs_") }
        assertTrue(reasons.isNotEmpty())
        val lost = reasons.filterKeys { NeededRow.forReason(it) == null && it !in NeededRow.LEADS_NOWHERE }
        assertEquals(emptyMap(), lost)
    }

    @Test
    fun theRowIsOnThePageItLeadsTo() {
        val onPages = SearchModel.index(SearchModel.english).entries
            .map { it.sectionTitleRes to it.itemTitleRes }.toSet()
        val led = SearchModel.names.keys.mapNotNull(NeededRow::forReason)
            // The list home screen's own pages are not in the model.
            .filter { it.row != 0 && it.page != NeededRow.OWN && it.page != HomeListPage.BEHAVIOR }
        assertTrue(led.isNotEmpty())
        val missing = led.filter { (it.page to it.row) !in onPages }
            .map { "${SearchModel.names[it.page]}: ${SearchModel.names[it.row]}" }
        assertEquals(emptyList(), missing)
    }

    @Test
    fun aReasonComesBeforeARowWaitedOn() {
        val both = row().blockedWhen { R.string.needs_badges }.waitsOn(R.string.dock_enabled) { true }
        assertEquals(NeededRow(R.string.badges, BadgesPage.TITLE), NeededRow.of(both, prefs))
        val waits = row().waitsOn(R.string.dock_enabled) { true }
        assertEquals(NeededRow(R.string.dock_enabled), NeededRow.of(waits, prefs))
        assertNull(NeededRow.of(row(), prefs))
        // A lock has no row on the page: its button is elsewhere.
        val locked = row().waitsOn(R.string.lock_home_layout) { true }
        assertEquals(NeededRow(R.string.lock_home_layout, R.string.settings_section_home), NeededRow.of(locked, prefs))
    }

    @Test
    fun theTabsOwnOrderLeadsToItsOwnSort() {
        fun sort(title: Int) = NeededRow.of(row(title).blockedWhen { R.string.needs_sort_not_custom }, prefs)?.row
        assertEquals(R.string.tab_order_sort, sort(R.string.tab_order_letters))
        assertEquals(R.string.drawer_sort, sort(R.string.drawer_group_letters))
    }

    @Test
    fun aPlaceIsARowAPageOrThePhones() {
        SearchModel.names.keys.mapNotNull(NeededRow::forReason)
            .forEach { if (it.name == 0) assertNotNull(it.phone) }
    }
}
