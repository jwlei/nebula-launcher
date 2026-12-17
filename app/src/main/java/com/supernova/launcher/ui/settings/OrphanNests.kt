package com.supernova.launcher.ui.settings

// Nebula: rows nested under nothing that folds them: a row deeper than the
// row before it, where that row is not a switch or a row one level up. The
// adapter would show such a row on its own in a block (E6); the catalogue's
// debug builds log each one.
internal fun orphanNests(items: List<SettingItem>): List<SettingItem> {
    val orphans = ArrayList<SettingItem>()
    for ((index, item) in items.withIndex()) {
        if (item.nestLevel == 0) continue
        val over = items.subList(0, index).lastOrNull { it.nestLevel < item.nestLevel }
        // A kind's row on the Theme page heads its surfaces' block too.
        val folds = over is SettingItem.Toggle || over is SettingItem.Row || over is SettingItem.StyleTarget
        if (over == null || !folds || over.nestLevel != item.nestLevel - 1) orphans.add(item)
    }
    return orphans
}
