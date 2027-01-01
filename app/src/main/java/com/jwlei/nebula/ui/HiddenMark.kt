package com.jwlei.nebula.ui

import android.content.Context
import android.graphics.drawable.Drawable
import com.jwlei.nebula.R

// Nebula: the apps Show hidden apps brings up: alone in the drawer's All tab,
// among the rest in Search by index. Each carries Hide's crossed eye on the
// plate a private app's padlock sits on (LockBadge), so it is told from others.
object HiddenMark {

    // Only while they are shown: otherwise a hidden app is in no list.
    fun marks(shown: Boolean, hiddenApps: Set<String>, key: String): Boolean = shown && key in hiddenApps

    // The hidden ones alone, in the order given.
    fun <T> only(apps: List<T>, hiddenApps: Set<String>, keyOf: (T) -> String): List<T> =
        if (hiddenApps.isEmpty()) emptyList() else apps.filter { keyOf(it) in hiddenApps }

    fun of(context: Context, icon: Drawable?): Drawable? = LockBadge.of(context, icon, R.drawable.ic_menu_hide)

    // For a screen reader, as the mark is only seen.
    fun spoken(context: Context, label: CharSequence, marked: Boolean): CharSequence =
        if (marked) context.getString(R.string.hidden_app_spoken, label) else label
}
