package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.AppOverride
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem

// Nebula: one asking of the phone's lock (AppLock). `refused` runs when
// nothing will open. `app` is the app it opens, asked for as the prompt
// shows, and given only where the screen showed that name and it was tapped
// (its icon, its row). Anything else (a gesture, a shortcut, its widget, an
// icon with labels off, the Private apps as a whole) leaves it out, or the
// prompt would tell what the private app behind it is.
class LockPrompt(val refused: () -> Unit = {}, private val app: () -> String? = { null }) {

    fun text(context: Context): String =
        app()?.let { context.getString(R.string.locked_app_prompt, it) }
            ?: context.getString(R.string.locked_apps_prompt)

    companion object {

        // The app by the name its icon goes by. Null where the screen may
        // not say it: the label is hidden, or a picture was picked for the
        // icon and no name, which with labels off only shows the picture.
        fun nameOf(label: String, edit: AppOverride?): String? = when {
            edit?.hideLabel == true -> null
            edit?.customLabel != null -> edit.customLabel
            edit?.iconDrawableName != null || edit?.iconBase64 != null -> null
            else -> label
        }?.takeIf { it.isNotBlank() }

        // Whether the view tapped has this name on it. Not with labels off,
        // nor on a folder whose tap opens its first app.
        fun reads(view: View?, name: String): Boolean = when {
            view?.isVisible != true -> false
            view is TextView -> view.text.toString().equals(name, ignoreCase = true)
            else -> (view as? ViewGroup)?.children.orEmpty().any { reads(it, name) }
        }

        // A placed icon's, with the edit it is drawn with
        // (LauncherViewModel.overrideFor). A shortcut opens a private app
        // under a name of its own, so only an app has one.
        fun nameOn(item: LauncherItem, edit: AppOverride?): String? =
            if (item.itemType == ItemType.APP) nameOf(item.label, edit) else null
    }
}
