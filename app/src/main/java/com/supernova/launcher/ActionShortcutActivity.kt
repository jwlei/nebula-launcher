package com.supernova.launcher

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.supernova.launcher.gesture.ExternalActions
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.ui.ActionIcons
import com.supernova.launcher.ui.ActionPick
import com.supernova.launcher.ui.ActionPickerSheet
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.AccentTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.supernova.launcher.ui.ExternalActions as PageActions

// "Nebula actions", the shortcut screen (ACTION_CREATE_SHORTCUT) other apps
// list: KWGT's and Tasker's shortcut pickers, gesture apps, other launchers'
// (#591). The launcher's actions in a sheet over the app that asked; the one
// picked goes back as a shortcut that runs it on the home screen.
class ActionShortcutActivity : AppCompatActivity() {

    private val viewModel: LauncherViewModel by viewModels { LauncherViewModel.Factory(appGraph) }
    private var sheet: Dialog? = null

    // Nebula: only what any app may start (gesture/ExternalActions), where
    // upstream offers every home icon's action: nothing that locks the
    // screen, changes a setting or works the phone's own controls. Jump to
    // page, which only turns the home screen, comes with its page.
    private val offered = ExternalActions.offered + GestureAction.JUMP_TO_PAGE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.action != Intent.ACTION_CREATE_SHORTCUT) {
            finish()
            return
        }
        // The sheet's colours resolve through the accent overlay (as in
        // PinRequestActivity).
        AccentTheme.apply(this, runBlocking { appGraph.preferences.flow.first() })
        val title = getString(R.string.action_shortcuts_label)
        sheet = ActionPickerSheet.showActions(this, viewModel, title, offered) {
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
    private fun actionResult(action: GestureAction, label: String): Intent {
        // Through the trampoline, as the app shortcuts are: a pinned shortcut
        // starts with FLAG_ACTIVITY_CLEAR_TASK.
        val target = Intent(ExternalActions.intentAction(action)).setClass(this, ActionTrampolineActivity::class.java)
        val shortcut = ShortcutInfoCompat.Builder(this, "action-${action.name}")
            .setShortLabel(label)
            .setIcon(IconCompat.createWithResource(this, ActionIcons.of(action)))
            .setIntent(target)
            .build()
        return ShortcutManagerCompat.createShortcutResultIntent(this, shortcut)
    }

    // Jump to page has a target, which Nebula's intent actions have no room
    // for: it goes as upstream's shortcuts do (ui/ExternalActions).
    private fun pageResult(page: Int, label: String): Intent {
        val bound = GestureBinding(GestureAction.JUMP_TO_PAGE, page.toString())
        val icon = AppCompatResources.getDrawable(this, ActionIcons.of(bound.action))
            ?.let(viewModel.appCatalog()::renderActionTile)
        return PageActions.result(this, bound, label, icon)
    }
}
