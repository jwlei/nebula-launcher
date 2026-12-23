package com.supernova.launcher.ui.settings

// Nebula: how deep each row of a page sits among the rows that show, of all
// its items and the ones it shows now: its own nest level, less the rows over
// it that the page hides. A row whose switch is away (the App drawer's Custom
// labels in the List style, which has no Icon labels switch) would else look
// like one of the row before it.
internal fun shownNests(items: List<SettingItem>, shown: List<SettingItem>): Map<SettingItem, Int> {
    val there = shown.toSet()
    // The rows the current one sits under, outermost first.
    val over = ArrayList<SettingItem>()
    return items.associateWith { item ->
        while (over.isNotEmpty() && over.last().nestLevel >= item.nestLevel) over.removeAt(over.lastIndex)
        val depth = item.nestLevel - over.count { it !in there }
        over.add(item)
        depth
    }
}
