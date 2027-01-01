package com.jwlei.nebula.ui

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import androidx.appcompat.content.res.AppCompatResources
import com.jwlei.nebula.R
import com.jwlei.nebula.data.AddedShortcut
import com.jwlei.nebula.data.LaunchTarget
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction

// Nebula (#74): a shortcut in an app's menu: one the app publishes, or one the
// user added to it on Manage shortcuts.
internal sealed interface MenuShortcut {
    val id: String

    class Own(val info: ShortcutInfo) : MenuShortcut {
        override val id: String get() = info.id
    }

    class Added(val shortcut: AddedShortcut) : MenuShortcut {
        override val id: String get() = shortcut.id
    }
}

// Nebula (#74): the screen that can ask for what a shortcut is to open, as its
// apps' shortcut screens answer to it alone.
internal interface TargetPicker {
    fun pickShortcutTarget(onPicked: (label: String, target: String) -> Unit)
}

internal object AddedShortcuts {

    // One that opens a private app waits for the unlock, as that app's own do:
    // its name can be a chat's.
    fun waits(prefs: LauncherPrefs, shortcut: AddedShortcut, ownSerial: Long): Boolean {
        val (app, serial) = appOf(shortcut.target) ?: return false
        return PackageLock.hides(prefs, serial ?: ownSerial, app)
    }

    // For a list of them all: one that waits has neither its name nor, as it
    // says nothing of what it opens, its picture there.
    fun listed(context: Context, prefs: LauncherPrefs, shortcut: AddedShortcut, ownSerial: Long): AddedShortcut =
        if (!waits(prefs, shortcut, ownSerial)) shortcut
        else shortcut.copy(target = "", label = context.getString(R.string.edit_layout_locked))

    // The app's or the shortcut's icon, a launcher action's tile, or for an
    // app's screen the icon of its app.
    fun icon(context: Context, viewModel: LauncherViewModel, target: String): Drawable? {
        val app = appOf(target)?.first
        return when {
            app == null ->
                tile(context, viewModel, ActionShortcut.decode(target)?.action ?: GestureAction.LAUNCH_INTENT)
            CreatedShortcuts.isIntentUri(target) ->
                TargetIcon.of(viewModel, "$app/@${viewModel.appCatalog().ownSerial}")
            else -> TargetIcon.of(viewModel, target)
        }
    }

    private fun tile(context: Context, viewModel: LauncherViewModel, action: GestureAction): Drawable? =
        AppCompatResources.getDrawable(context, ActionIcons.of(action))
            ?.let { viewModel.appCatalog().renderActionTile(it) }

    // The package a target opens, with the profile it names; null for an action
    // and for an address any app can open.
    private fun appOf(target: String): Pair<String, Long?>? = when {
        ActionShortcut.isOne(target) -> null
        CreatedShortcuts.isIntentUri(target) -> {
            val intent = runCatching { Intent.parseUri(target, Intent.URI_INTENT_SCHEME) }.getOrNull()
            (intent?.component?.packageName ?: intent?.`package`)?.let { it to null }
        }
        else -> {
            val (body, serial) = LaunchTarget.parse(target)
            body.substringBefore('|').substringBefore('/') to serial
        }
    }
}
