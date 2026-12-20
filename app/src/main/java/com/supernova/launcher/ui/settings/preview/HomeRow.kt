package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import kotlin.random.Random

// Nebula: what the Home strip shows: the top row of icons on the person's
// home page, each in its own column, or, with no icons there, a few apps
// picked at random once per visit to the page, so the strip does not
// reshuffle as settings change.
internal object HomeRow {

    // The apps shown when the home page has no icons.
    const val RANDOM_APPS = 4

    // The page's top row that holds icons (widgets left out), by column:
    // null for an empty cell; none when the page has no icons.
    fun firstRow(page: List<LauncherItem>, columns: Int): List<LauncherItem?> {
        val icons = page.filter { it.itemType != ItemType.WIDGET && it.cellX in 0 until columns }
        val top = icons.minOfOrNull { it.cellY } ?: return emptyList()
        val row = icons.filter { it.cellY == top }.associateBy { it.cellX }
        return List(columns) { row[it] }
    }

    // count of apps, the same ones for the same seed.
    fun <T> random(apps: List<T>, count: Int, seed: Long): List<T> = apps.shuffled(Random(seed)).take(count)
}
