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

        // The stored text with each app's key as `to` has it, and what the added
        // ones open as `target` has it; as it was with none changed.
        fun moved(stored: String, to: (String) -> String, target: (String) -> String): String =
            edited(stored) { (app, menu) -> to(app) to menu.withAdded { it.copy(target = target(it.target)) } }

        // The same with what each added one opens, and its name, as `follow` has
        // them. holder: which one it is, the same each time.
        fun followed(stored: String, follow: (holder: String, GesturePick) -> GesturePick): String =
            edited(stored) { (app, menu) ->
                app to menu.withAdded {
                    val pick = follow("$app/${it.id}", GesturePick(it.target, it.label))
                    it.copy(target = pick.target ?: it.target, label = pick.label ?: it.label)
                }
            }

        private fun edited(
            stored: String, edit: (Map.Entry<String, ShortcutMenu>) -> Pair<String, ShortcutMenu>
        ): String {
            val menus = decode(stored)
            val next = ShortcutMenus(menus.apps.entries.associate(edit))
            return if (next == menus) stored else next.encode()
        }

        private fun key(userSerial: Long, packageName: String) = "$userSerial/$packageName"
    }
}

// Kept by name too: an app stops publishing one (a chat gone quiet) and it is
// still listed under Hidden, to be shown again.
@Serializable
data class HiddenShortcut(val id: String = "", val label: String = "")

// One the user added to an app's menu (#74). target: what it opens, as an icon's
// swipe keeps it (launchTarget). Its id is its own, not made from the target:
// that changes as a page is moved or a backup restored, and the order goes by id.
@Serializable
data class AddedShortcut(val id: String = "", val target: String = "", val label: String = "")

@Serializable
data class ShortcutMenu(
    val hidden: List<HiddenShortcut> = emptyList(),
    // Ids as dragged; one that isn't here comes after them, in the app's order.
    val order: List<String> = emptyList(),
    // Any not in `known` is hidden, without being written down: a messaging app
    // goes through a sender a day.
    val hideNew: Boolean = false,
    val known: List<String> = emptyList(),
    val added: List<AddedShortcut> = emptyList()
) {
    fun hides(id: String): Boolean =
        hidden.any { it.id == id } || (hideNew && id !in known && added.none { it.id == id })

    // The ones to list out of what the app publishes, which is in its own order,
    // with the added ones before them where the menu lists those.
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

    // First in the menu, where it is seen: last, it could land under More shortcuts.
    fun adding(target: String, label: String): ShortcutMenu {
        val id = generateSequence(1) { it + 1 }.map { "$ADDED$it" }.first { id -> added.none { it.id == id } }
        return copy(
            added = listOf(AddedShortcut(id, target, label)) + added,
            // With no order of the user's, the added ones come first as it is.
            order = if (order.isEmpty()) order else listOf(id) + order
        )
    }

    // shown: those listed now, as dragged. One that isn't (hidden, or not
    // published right now) keeps its place, after the one it came after.
    fun reordered(shown: List<String>): ShortcutMenu {
        val next = shown.toMutableList()
        order.forEachIndexed { at, id ->
            if (id !in shown) next.add(if (at == 0) 0 else next.indexOf(order[at - 1]) + 1, id)
        }
        return copy(order = next)
    }

    fun dropping(id: String): ShortcutMenu = copy(added = added.filterNot { it.id == id }, order = order - id)

    fun withAdded(to: (AddedShortcut) -> AddedShortcut): ShortcutMenu = copy(added = added.map(to))

    // Reset: as the app has them. The added ones are the user's own, and stay.
    fun asPublished(): ShortcutMenu = ShortcutMenu(added = added)

    companion object {
        private const val ADDED = "nebula:added:"
    }
}
