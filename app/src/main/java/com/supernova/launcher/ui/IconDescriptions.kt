package com.supernova.launcher.ui

import android.content.Context
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.view.View
import com.supernova.launcher.R

// What a screen reader says for an app, shortcut or folder icon: its name
// first, so a swipe through a page is heard name by name (#602), then
// "folder" for a folder, then its notification count while it shows a
// badge (#603): "Social, folder, 5 notifications". As Launcher3, the count
// is said with every badge style, a dot's too, since the number is known
// even where none is drawn; with no badge nothing is added.
object IconDescriptions {

    // The words, from resources in the app and fakes in tests. Each is a
    // whole sentence with placeholders, so a language can order it its way.
    interface Words {
        fun folder(): String
        fun namedFolder(name: String): String
        fun withNotifications(name: String, count: Int): String
        fun folderWithNotifications(name: String, count: Int): String
    }

    fun describe(name: String, folder: Boolean, notifications: Int, words: Words): String {
        val counted = notifications > 0
        return when {
            !folder -> if (counted) words.withNotifications(name, notifications) else name
            // A folder its user left unnamed is just "Folder".
            name.isBlank() -> if (counted) words.withNotifications(words.folder(), notifications) else words.folder()
            counted -> words.folderWithNotifications(name, notifications)
            else -> words.namedFolder(name)
        }
    }
}

private class ResourceWords(private val res: Resources) : IconDescriptions.Words {
    override fun folder() = res.getString(R.string.folder)
    override fun namedFolder(name: String) = res.getString(R.string.folder_named_desc, name)
    override fun withNotifications(name: String, count: Int) =
        res.getQuantityString(R.plurals.icon_notifications_desc, count, name, count)
    override fun folderWithNotifications(name: String, count: Int) =
        res.getQuantityString(R.plurals.folder_notifications_desc, count, name, count)
}

internal fun Context.iconDescription(name: String, folder: Boolean, notifications: Int = 0): String =
    IconDescriptions.describe(name, folder, notifications, ResourceWords(resources))

// The folder to a screen reader: "Games, folder", or just "Folder" unnamed.
internal fun Context.folderDescription(label: String): String = iconDescription(label, folder = true)

// An icon view's name, kept so a redraw (a badge moved) can say it again.
private class IconName(val name: String, val folder: Boolean)

// Describes an icon view by its name and the icon it shows: the count is the
// one the shown badge carries, so what is heard is what is drawn.
internal fun View.describeIcon(name: String, folder: Boolean, icon: Drawable?) {
    setTag(R.id.tag_icon_name, IconName(name, folder))
    contentDescription = context.shownDescription(name, folder, icon)
}

// Says the view's name again over a newly drawn icon, its badge's count with
// it. A view never described is left alone.
internal fun View.redescribeIcon(icon: Drawable?) {
    val named = getTag(R.id.tag_icon_name) as? IconName ?: return
    contentDescription = context.shownDescription(named.name, named.folder, icon)
}

private fun Context.shownDescription(name: String, folder: Boolean, icon: Drawable?): String =
    iconDescription(resources.withNew(name, BadgeDrawable.marksNew(icon)), folder, BadgeDrawable.countOf(icon))

// Nebula: an icon's spoken name with its badge count, where the count comes
// from the item and not from a drawn icon: the A-Z list's rows, the drawer's
// tiles. The badge is only drawn, so TalkBack never said an app had
// notifications waiting.
internal fun Resources.withBadgeCount(description: String, count: Int): String =
    if (count > 0) getQuantityString(R.plurals.a11y_badge_count, count, description, count) else description

// Nebula: a paused app's name with "paused" after it. Its icon is greyed
// (PausedIcon), which is only seen, and a tap on it doesn't open the app.
// Given to describeIcon as the name, it is said again with every redraw.
internal fun Resources.withPaused(description: String, paused: Boolean): String =
    if (paused) getString(R.string.a11y_paused_app, description) else description

// Nebula: a new app's name with "new" after it, while its dot shows.
internal fun Resources.withNew(description: String, new: Boolean): String =
    if (new) getString(R.string.a11y_new_app, description) else description
