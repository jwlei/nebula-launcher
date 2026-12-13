package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.core.content.edit
import com.supernova.launcher.R

// Nebula: what folds rows away on a settings page (an Advanced section, the
// Label group, a switch or row with rows nested under it), by the page it is
// on and its title. group is its card's label where the page has more than
// one of that title (Theme has a Border per kind), so each keeps its own; 0
// where the title is enough.
data class FoldKey(val page: Int, val group: Int, val title: Int) {

    companion object {
        // The key of every item that folds, in the page's order.
        fun of(page: Int, items: List<SettingItem>, folds: (SettingItem) -> Boolean): Map<SettingItem, FoldKey> {
            val repeated = items.filter(folds).groupingBy { it.title }.eachCount().filterValues { it > 1 }.keys
            val keys = java.util.IdentityHashMap<SettingItem, FoldKey>()
            var group = 0
            for (item in items) {
                if (item is SettingItem.Header || item.headsCard) group = item.title
                if (folds(item)) keys[item] = FoldKey(page, if (item.title in repeated) group else 0, item.title)
            }
            return keys
        }
    }
}

// The open ones; everything starts closed. As triples of ids they go across a
// recreate, and by name across launches: ids can change between builds.
object OpenFolds {

    fun toIds(open: Set<FoldKey>): IntArray = open.flatMap { listOf(it.page, it.group, it.title) }.toIntArray()

    fun fromIds(ids: IntArray): Set<FoldKey> =
        ids.toList().windowed(PARTS, PARTS).map { (page, group, title) -> FoldKey(page, group, title) }.toSet()

    // "page/title", or "page/group/title" with a group. Null when an id has
    // no name.
    fun nameOf(key: FoldKey, name: (Int) -> String?): String? {
        val page = if (key.page == 0) "" else name(key.page)
        val group = if (key.group == 0) "" else name(key.group)?.let { "$it/" }
        val title = name(key.title)
        return if (page == null || group == null || title == null) null else "$page/$group$title"
    }

    // Null for a name no string has any more.
    fun parse(saved: String, id: (String) -> Int?): FoldKey? {
        val ids = saved.split('/').mapNotNull { if (it.isEmpty()) 0 else id(it) }
        return when {
            ids.size != saved.count { it == '/' } + 1 || ids.last() == 0 -> null
            ids.size == 2 -> FoldKey(ids[0], 0, ids[1])
            ids.size == PARTS -> FoldKey(ids[0], ids[1], ids[2])
            else -> null
        }
    }

    fun save(context: Context, store: String, ids: IntArray) {
        val names = fromIds(ids).mapNotNull { key ->
            nameOf(key) { runCatching { context.resources.getResourceEntryName(it) }.getOrNull() }
        }
        runCatching {
            context.getSharedPreferences(store, Context.MODE_PRIVATE).edit { putStringSet(KEY, names.toSet()) }
        }
    }

    @android.annotation.SuppressLint("DiscouragedApi")
    fun load(context: Context, store: String): IntArray {
        val names = runCatching {
            context.getSharedPreferences(store, Context.MODE_PRIVATE).getStringSet(KEY, null)
        }.getOrNull().orEmpty()
        val owner = context.resources.getResourcePackageName(R.string.advanced)
        val open = names.mapNotNull { saved ->
            parse(saved) { name -> context.resources.getIdentifier(name, "string", owner).takeIf { it != 0 } }
        }
        return toIds(open.toSet())
    }

    private const val PARTS = 3
    private const val KEY = "open_accordions"
}
