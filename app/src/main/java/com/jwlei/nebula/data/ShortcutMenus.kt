package com.jwlei.nebula.data

import com.jwlei.nebula.Diagnostics
import kotlinx.serialization.Serializable

// Nebula (#69): which of an app's own shortcuts the launcher lists, and in what
// order, set on Manage shortcuts in the app's Edit and by Hide in a shortcut's
// own menu. One for an app in a profile, so each of its icons has the same. An
// app with none of its own is as it publishes them.
@Serializable
data class ShortcutMenus(val apps: Map<String, ShortcutMenu> = emptyMap()) {

    fun of(userSerial: Long, packageName: String): ShortcutMenu = apps[key(userSerial, packageName)] ?: NONE

    fun with(userSerial: Long, packageName: String, menu: ShortcutMenu): ShortcutMenus {
        val key = key(userSerial, packageName)
        return copy(apps = if (menu == NONE) apps - key else apps + (key to menu))
    }

    fun encode(): String = json.encode(this)

    companion object {
        private val DEFAULT = ShortcutMenus()
        private val NONE = ShortcutMenu()
        private val json = JsonPref(serializer(), DEFAULT) { Diagnostics.caught("read shortcut menus", it) }
        private val last = LastRead(DEFAULT, json::decode)

        fun decode(stored: String): ShortcutMenus = last.of(stored)

        fun of(prefs: LauncherPrefs): ShortcutMenus = decode(prefs.privacy.shortcutMenus)

        // The stored text with each app's key as `to` has it; as it was with none changed.
        fun moved(stored: String, to: (String) -> String): String {
            val menus = decode(stored)
            val moved = ShortcutMenus(menus.apps.mapKeys { to(it.key) })
            return if (moved == menus) stored else moved.encode()
        }

        private fun key(userSerial: Long, packageName: String) = "$userSerial/$packageName"
    }
}

// Kept by name too: an app stops publishing one (a chat gone quiet) and it is
// still listed under Hidden, to be shown again.
@Serializable
data class HiddenShortcut(val id: String = "", val label: String = "")

@Serializable
data class ShortcutMenu(
    val hidden: List<HiddenShortcut> = emptyList(),
    // Ids as dragged; one that isn't here comes after them, in the app's order.
    val order: List<String> = emptyList(),
    // Any not in `known` is hidden, without being written down: a messaging app
    // goes through a sender a day.
    val hideNew: Boolean = false,
    val known: List<String> = emptyList()
) {
    fun hides(id: String): Boolean = hidden.any { it.id == id } || (hideNew && id !in known)

    // The ones to list out of what the app publishes, which is in its own order.
    fun <T> arranged(published: List<T>, id: (T) -> String): List<T> {
        val listed = published.filterNot { hides(id(it)) }
        if (order.isEmpty()) return listed
        val places = order.withIndex().associate { (at, one) -> one to at }
        return listed.sortedBy { places[id(it)] ?: Int.MAX_VALUE }
    }

    fun hiding(shortcut: HiddenShortcut): ShortcutMenu =
        copy(hidden = hidden.filterNot { it.id == shortcut.id } + shortcut, known = known - shortcut.id)

    fun showing(id: String): ShortcutMenu =
        copy(hidden = hidden.filterNot { it.id == id }, known = if (hideNew) (known - id) + id else known)

    // on: what the app publishes now is not new.
    fun hidingNew(on: Boolean, published: List<String>): ShortcutMenu =
        copy(hideNew = on, known = if (on) published.filterNot(::hides) else emptyList())
}
