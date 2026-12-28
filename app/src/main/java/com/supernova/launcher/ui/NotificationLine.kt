package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.R

// A notification line of the long-press menu (SupernovaPopupMenu).
// Nebula: app, whose it is, in a folder's menu, by its icon in place of the
// bell (#39).
class NotificationLine(
    title: String,
    text: String,
    val onSwipeAway: (() -> Unit)?,
    val onClick: () -> Unit,
    private val app: App? = null
) {
    class App(val name: CharSequence, val icon: Drawable)

    val label: CharSequence = notificationLabel(title, text)

    val icon: MenuIcon
        get() = app?.let { MenuIcon.Art(it.icon) } ?: MenuIcon.Glyph(R.drawable.ic_menu_notification, BELL_DP)

    // The icon's app is said too; null leaves the row to be read as it is.
    fun spoken(context: Context): CharSequence? = app?.let { context.getString(R.string.a11y_named, it.name, label) }

    private companion object {
        const val BELL_DP = 18
    }
}
