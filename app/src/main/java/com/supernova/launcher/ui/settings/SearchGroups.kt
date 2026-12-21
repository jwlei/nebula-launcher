package com.supernova.launcher.ui.settings

// Nebula: the settings search's hits as the results list lays them out:
// under their page's name rather than each naming its page, the pages in
// the order of their best hit, each with its first few rows and the rest
// behind a "more" row. A row found only by its description waits behind one
// row at the end, so a word in passing doesn't bury the rows named by it.
internal object SearchGroups {

    // A page's rows shown before its "more" row.
    const val PAGE_ROWS = 4

    class Page(val titleRes: Int, val label: String, val hits: List<SettingsSearchIndex.Hit>) {
        // All of them once opened, or where "more" would hide just one.
        fun shown(open: Boolean): List<SettingsSearchIndex.Hit> =
            if (open || hits.size <= PAGE_ROWS + 1) hits else hits.take(PAGE_ROWS)
    }

    class Layout(
        // Links to the pages the query names, before everything.
        val leads: List<SettingsSearchIndex.Hit>,
        val pages: List<Page>,
        val mentions: List<SettingsSearchIndex.Hit>
    )

    fun of(hits: List<SettingsSearchIndex.Hit>): Layout {
        val (leads, rows) = hits.partition { it.leads }
        val (mentions, named) = rows.partition { it.byDescription }
        // groupBy keeps first appearance: the pages go by their best hit.
        val pages = named.groupBy { it.entry.sectionTitleRes to it.entry.sectionLabel }
            .map { (page, found) -> Page(page.first, page.second, found) }
        return Layout(leads, pages, mentions)
    }
}
