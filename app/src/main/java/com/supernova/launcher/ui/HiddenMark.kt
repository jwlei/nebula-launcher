package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.R

// Nebula: Show hidden apps puts the hidden ones into the drawer's list among
// the rest; each carries Hide's crossed eye on the plate a private app's
// padlock sits on (LockBadge), so it is told from the others.
object HiddenMark {

    // Only while they are shown: otherwise a hidden app is in no list.
    fun marks(shown: Boolean, hiddenApps: Set<String>, key: String): Boolean = shown && key in hiddenApps

    fun of(context: Context, icon: Drawable?): Drawable? = LockBadge.of(context, icon, R.drawable.ic_menu_hide)

    // What a screen reader says for the app: its name, and "hidden" after
    // it when it carries the mark, as the mark is only seen.
    fun spoken(context: Context, label: CharSequence, marked: Boolean): CharSequence =
        if (marked) context.getString(R.string.hidden_app_spoken, label) else label
}
