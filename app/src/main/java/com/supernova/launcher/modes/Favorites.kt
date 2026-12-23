package com.supernova.launcher.modes

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel

// An app's identity in the list's settings, as LauncherViewModel.hiddenKey.
object AppKeys {

    fun of(app: LaunchableApp): String = of(app.userSerial, app.packageName, app.className)

    fun of(userSerial: Long, packageName: String, className: String): String = "$userSerial/$packageName/$className"

    // The app for each key. An update may rename an app's activity, so one
    // that is gone is found by its package.
    fun resolve(keys: List<String>, apps: List<LaunchableApp>): List<LaunchableApp> {
        val byKey = apps.associateBy(::of)
        val byPackage = apps.groupBy { "${it.userSerial}/${it.packageName}" }
        return keys.mapNotNull { key -> byKey[key] ?: byPackage[key.substringBeforeLast('/')]?.singleOrNull() }
            .distinct()
    }

    // Each key as its app has it now; one whose app is gone stays as it is.
    fun current(keys: List<String>, apps: List<LaunchableApp>): List<String> =
        keys.map { key -> resolve(listOf(key), apps).firstOrNull()?.let(::of) ?: key }.distinct()
}

// The list's favorites and what can be done to them. An uninstalled app's
// stays stored, and shows again if the app comes back.
object Favorites {

    private const val SEED_MAX = 8

    // What the list opens with: the dock's apps, then the default page's, in
    // reading order, their folders with them.
    fun seed(model: LauncherModel): List<Favorite> {
        val dock = model.items.filter { it.container == ContainerType.DOCK }.sortedBy { it.rank }
        val page = model.items.filter { it.container == ContainerType.WORKSPACE && it.page == model.defaultPage }
            .sortedWith(compareBy({ it.cellY }, { it.cellX }))
        return (dock + page).mapNotNull { favorite(it, model.items) }.distinct().take(SEED_MAX)
    }

    private fun favorite(item: LauncherItem, all: List<LauncherItem>): Favorite? = when (item.itemType) {
        ItemType.APP -> key(item)?.let { Favorite(app = it) }
        ItemType.FOLDER -> {
            val held = all.filter { it.container == ContainerType.FOLDER && it.folderId == item.id }
                .sortedBy { it.rank }.mapNotNull(::key)
            Favorite(folder = item.label, apps = held).takeIf { held.isNotEmpty() }
        }
        else -> null
    }

    private fun key(item: LauncherItem): String? {
        val packageName = item.packageName
        val className = item.className
        val whole = item.itemType == ItemType.APP && packageName != null && className != null
        return if (whole) AppKeys.of(item.userSerial, packageName, className) else null
    }

    // On the list by itself; one in a folder isn't.
    fun has(favorites: List<Favorite>, key: String): Boolean = favorites.any { it.app == key }

    fun toggled(favorites: List<Favorite>, key: String): List<Favorite> =
        if (has(favorites, key)) favorites.filterNot { it.app == key } else favorites + Favorite(app = key)

    // The apps ticked in a picker that offered `offered`: those that stay
    // keep their place, new ones follow, and one the picker didn't offer (a
    // hidden or uninstalled app) is left as it was.
    fun picked(favorites: List<Favorite>, offered: List<String>, ticked: List<String>): List<Favorite> {
        val off = offered.toSet() - ticked.toSet()
        val kept = favorites.filterNot { !it.isFolder && it.app in off }
        return kept + ticked.filterNot { has(kept, it) }.map { Favorite(app = it) }
    }

    // The same for the apps held in a folder.
    fun pickedInFolder(held: List<String>, offered: List<String>, ticked: List<String>): List<String> {
        val off = offered.toSet() - ticked.toSet()
        return held.filterNot { it in off } + ticked.filterNot { it in held }
    }

    fun moved(favorites: List<Favorite>, from: Int, to: Int): List<Favorite> {
        if (from !in favorites.indices || to !in favorites.indices) return favorites
        return favorites.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun without(favorites: List<Favorite>, index: Int): List<Favorite> = favorites.filterIndexed { i, _ -> i != index }

    // A folder made or edited at index (null: a new one); left with no apps,
    // it goes.
    fun withFolder(favorites: List<Favorite>, index: Int?, name: String, apps: List<String>): List<Favorite> {
        val folder = Favorite(folder = name, apps = apps)
        return when {
            index == null -> if (apps.isEmpty()) favorites else favorites + folder
            apps.isEmpty() -> without(favorites, index)
            else -> favorites.mapIndexed { i, old -> if (i == index) folder else old }
        }
    }
}
