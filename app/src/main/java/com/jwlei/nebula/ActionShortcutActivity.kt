package com.jwlei.nebula

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.ExternalActions
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.ui.ActionIcons
import com.jwlei.nebula.ui.ActionPick
import com.jwlei.nebula.ui.ActionPickerSheet
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.OutsideIntent
import com.jwlei.nebula.ui.theme.AccentTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.jwlei.nebula.ui.ExternalActions as PageActions

// "Nebula actions", the shortcut screen (ACTION_CREATE_SHORTCUT) other apps
// list: KWGT's and Tasker's shortcut pickers, gesture apps, other launchers'
// (#591). The launcher's actions in a sheet over the app that asked; the one
// picked goes back as a shortcut that runs it on the home screen.
class ActionShortcutActivity : AppCompatActivity() {

    private val viewModel: LauncherViewModel by viewModels { LauncherViewModel.Factory(appGraph) }
    private var sheet: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        OutsideIntent.unpack(intent)
        super.onCreate(savedInstanceState)
        if (intent.action != Intent.ACTION_CREATE_SHORTCUT) {
            finish()
            return
        }
        // The sheet's colours resolve through the accent overlay (as in
        // PinRequestActivity).
        AccentTheme.apply(this, runBlocking { appGraph.preferences.flow.first() })
        val title = getString(R.string.action_shortcuts_label)
        sheet = ActionPickerSheet.showActions(this, viewModel, title, ActionShortcut.external) {
            val result = when (it) {
                is ActionPick.Action -> actionResult(it.action, it.label)
                is ActionPick.Page -> pageResult(it.index, it.label)
                else -> return@showActions
            }
            setResult(RESULT_OK, result)
            finish()
        }.apply {
            // Closed with nothing picked: the caller gets RESULT_CANCELED.
            setOnDismissListener { if (!isFinishing) finish() }
        }
    }

    override fun onDestroy() {
        // A rotation shows a new sheet; this one goes without finishing.
        sheet?.setOnDismissListener(null)
        sheet?.dismiss()
        sheet = null
        super.onDestroy()
    }

    // Both forms in one: the pinned-shortcut request a launcher on Android 8+
    // takes, and the legacy name, icon and intent extras gesture apps and
    // Tasker read (ShortcutManagerCompat adds those to the same intent).
    private fun actionResult(action: GestureAction, label: String): Intent =
        ShortcutManagerCompat.createShortcutResultIntent(this, shortcut(this, action, label))

    // Jump to page has a target, which Nebula's intent actions have no room
    // for: it goes as upstream's shortcuts do (ui/ExternalActions).
    private fun pageResult(page: Int, label: String): Intent {
        val bound = GestureBinding(GestureAction.JUMP_TO_PAGE, page.toString())
        val icon = AppCompatResources.getDrawable(this, ActionIcons.of(bound.action))
            ?.let(viewModel.appCatalog()::renderActionTile)
        return PageActions.result(this, bound, label, icon)
    }

    companion object {
        private const val ID = "action-"

        // Through the trampoline, as the app shortcuts are: a pinned shortcut
        // starts with FLAG_ACTIVITY_CLEAR_TASK.
        private fun shortcut(context: Context, action: GestureAction, label: CharSequence): ShortcutInfoCompat =
            ShortcutInfoCompat.Builder(context, "$ID${action.name}")
                .setShortLabel(label)
                .setIcon(IconCompat.createWithResource(context, ActionIcons.of(action)))
                .setIntent(
                    Intent(ExternalActions.intentAction(action)).setClass(context, ActionTrampolineActivity::class.java)
                )
                .build()

        // The ones other launchers have pinned open the trampoline by its
        // class, which was renamed: written anew under today's.
        fun repoint(context: Context) {
            val pinned = ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_PINNED)
                .mapNotNull { pin ->
                    val name = pin.id.removePrefix(ID)
                    GestureAction.entries.firstOrNull { pin.id != name && it.name == name }
                        ?.let { shortcut(context, it, pin.shortLabel) }
                }
            if (pinned.isNotEmpty()) ShortcutManagerCompat.updateShortcuts(context, pinned)
        }
    }
}
