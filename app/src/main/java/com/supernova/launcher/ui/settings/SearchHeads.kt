package com.supernova.launcher.ui.settings

import java.util.IdentityHashMap

// Nebula: in the settings search's results, a row that others hang under
// comes before them: a switch before the rows it opens, and a page's own
// switch before the rows that wait on it. "badges" ranked Badge style, Badge
// color and the rest first, for starting with the word, and left the switch,
// Notification badges, behind the page's "more"; "dock" did the same to Show
// dock. Only a row whose title holds every word typed is moved: one found by
// its other words stays where its rank put it.
internal object SearchHeads {

    // The rows each of a page's rows hangs under, the nearest last: those
    // before it that are less deep (SettingItem.nested), up to the label or
    // fold that starts its group. A row at no depth hangs under none.
    fun over(items: List<SettingItem>): Map<SettingItem, List<SettingItem>> {
        val over = IdentityHashMap<SettingItem, List<SettingItem>>()
        var above = emptyList<SettingItem>()
        for (item in items) {
            val starts = item is SettingItem.Header || item is SettingItem.Accordion || item is SettingItem.Preview
            above = if (starts) emptyList() else above.filter { it.nestLevel < item.nestLevel }
            if (above.isNotEmpty()) over[item] = above
            if (!starts) above = above + item
        }
        return over
    }

    // hits: in the order of their rank. words: the query's (SearchMatch.words).
    // Each row is moved to just before the first that hangs under it, and
    // again while one over it has since been moved: Hide status bar before
    // Transparent status bar, which went before Status bar icon color.
    fun first(hits: List<SettingsSearchIndex.Hit>, words: List<List<String>>): List<SettingsSearchIndex.Hit> {
        val heads = hits.filter { head -> head.isNamedBy(words) && hits.any { it.hangsUnder(head) } }
        val ordered = hits.toMutableList()
        repeat(heads.size) {
            for (head in heads) {
                val at = ordered.indexOf(head)
                val under = ordered.indexOfFirst { it.hangsUnder(head) }
                if (under in 0 until at) ordered.add(under, ordered.removeAt(at))
            }
        }
        return ordered
    }

    // A row itself, not a control inside one or a link to a page, with every
    // word in its title.
    private fun SettingsSearchIndex.Hit.isNamedBy(words: List<List<String>>): Boolean =
        !byDescription && !leads && !entry.inside && words.all { forms -> forms.any(entry.title::contains) }

    private fun SettingsSearchIndex.Hit.hangsUnder(head: SettingsSearchIndex.Hit): Boolean {
        val row = head.entry.row
        return !byDescription && entry.row !== row && entry.sectionTitleRes == head.entry.sectionTitleRes &&
            (entry.under.any { it === row } || row.title in entry.row.waitsFor)
    }
}
