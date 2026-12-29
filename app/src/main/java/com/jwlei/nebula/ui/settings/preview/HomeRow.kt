package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import kotlin.random.Random

// Nebula: what the Home strip shows: the top row of icons on the person's
// home page, each in its own column, or, with no icons there, a few apps
// picked at random once per visit to the page, so the strip does not
// reshuffle as settings change.
internal object HomeRow {

    const val RANDOM_APPS = 4

    // The page's top row that holds icons (widgets left out), by column:
    // null for an empty cell; none when the page has no icons.
    fun firstRow(page: List<LauncherItem>, columns: Int): List<LauncherItem?> =
        row(page, columns) { rows -> rows.min() }

    // And its bottom one, for the strip at the home screen's foot (HomeEnd).
    fun lastRow(page: List<LauncherItem>, columns: Int): List<LauncherItem?> =
        row(page, columns) { rows -> rows.max() }

    private fun row(page: List<LauncherItem>, columns: Int, pick: (List<Int>) -> Int): List<LauncherItem?> {
        val icons = page.filter { it.itemType != ItemType.WIDGET && it.cellX in 0 until columns }
        if (icons.isEmpty()) return emptyList()
        val at = pick(icons.map { it.cellY })
        val row = icons.filter { it.cellY == at }.associateBy { it.cellX }
        return List(columns) { row[it] }
    }

    // count of apps, the same ones for the same seed.
    fun <T> random(apps: List<T>, count: Int, seed: Long): List<T> = apps.shuffled(Random(seed)).take(count)
}
