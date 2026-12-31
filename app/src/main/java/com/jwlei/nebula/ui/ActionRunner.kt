package com.jwlei.nebula.ui

import android.content.Intent
import android.speech.RecognizerIntent
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.jwlei.nebula.R
import com.jwlei.nebula.RootLock
import com.jwlei.nebula.SettingsActivity
import com.jwlei.nebula.NebulaAccessibilityService
import com.jwlei.nebula.NebulaDeviceAdmin
import com.jwlei.nebula.data.FolderTarget
import com.jwlei.nebula.data.LaunchTarget
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LockMethod
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.gesture.GestureTick
import com.jwlei.nebula.runLogged

// What a bound action does. Home gestures, the home button pressed again,
// an action shortcut on the desktop, an icon's swipe and a feed card's
// target all resolve to a GestureBinding and land in run(); the launcher
// activity supplies the surfaces they act on.
class ActionRunner(
    private val activity: ComponentActivity,
    private val viewModel: LauncherViewModel,
    private val host: Host
) {
    interface Host {
        // Where a gesture's haptic tick is played.
        val root: View
        fun openDrawer()
        fun expandNotificationShade()
        fun showPage(page: Int)
        fun openSearch(query: String?)
        fun showIndexSearch()
        fun launchApp(app: LaunchableApp)
        fun launchShortcut(packageName: String, shortcutId: String, userSerial: Long)
        fun launchIntentUri(uri: String)
        fun toggleDock()
        // Nebula: expands the dock that folds, or folds it (DockFold).
        fun toggleDockFold()
        // The dock's middle page, the one Home brings back.
        fun showMainDockPage()
        fun showDesktopPreviews()
        // Nebula: as a hold on an empty spot does.
        fun longPressHome()
        fun openFeed()
        // The private space card, grown out of anchor (the action's home
        // icon) or, with none, from the middle of the home screen.
        fun openPrivateSpace(anchor: View?)
        // Nebula: out of anchor as above. False when the folder is gone.
        fun openFolder(target: FolderTarget, anchor: View?): Boolean
    }

    fun runGesture(gesture: Gesture): Boolean {
        val prefs = viewModel.state.value.prefs
        val bound = GestureDefaults.decode(
            prefs.gestures.gestureBindings
        )[gesture] ?: GestureBinding(GestureAction.NONE)
        // Nebula: every gesture that does something ticks, not only the one
        // that pulls the shade down (#6).
        if (GestureTick.ticks(gesture, bound, prefs)) {
            Haptics.gesture(host.root)
        }
        return run(bound)
    }

    // The single action dispatcher. True when the action was taken up, so a
    // gesture bound to nothing falls through to whatever else wants it.
    // anchor: the home icon that ran it, for the actions that open over it.
    fun run(bound: GestureBinding, anchor: View? = null): Boolean {
        // Nebula: one still waiting for the accessibility service gives way.
        if (bound.action != GestureAction.NONE) ServiceActions.callOff()
        return when (bound.action) {
            GestureAction.NONE -> false
            GestureAction.OPEN_DRAWER -> {
                host.openDrawer()
                true
            }
            GestureAction.EXPAND_NOTIFICATIONS -> {
                host.expandNotificationShade()
                true
            }
            GestureAction.OPEN_SETTINGS -> {
                activity.startActivity(Intent(activity, SettingsActivity::class.java))
                true
            }
            GestureAction.LOCK_SCREEN -> lockScreen()
            GestureAction.DEFAULT_PAGE -> {
                val model = viewModel.state.value.model
                host.showPage(model.defaultPage.coerceIn(0, model.pageCount - 1))
                host.showMainDockPage()
                true
            }
            GestureAction.OPEN_SEARCH -> {
                host.openSearch(null)
                true
            }
            GestureAction.INDEX_SEARCH -> {
                host.showIndexSearch()
                true
            }
            GestureAction.SEARCH_QUERY -> {
                val query = bound.payload
                if (query.isNullOrBlank()) false else { host.openSearch(query); true }
            }
            GestureAction.RECENTS -> globalAction { NebulaAccessibilityService.showRecents() }
            GestureAction.QUICK_SETTINGS -> globalAction { NebulaAccessibilityService.showQuickSettings() }
            GestureAction.ASSISTANT -> {
                if (!AssistantLaunch.start(activity)) {
                    PillToast.makeText(activity, R.string.assistant_unavailable, Toast.LENGTH_SHORT).show()
                }
                true
            }
            GestureAction.LAUNCH_APP -> {
                launchApp(bound.payload)
                true
            }
            GestureAction.LAUNCH_SHORTCUT -> {
                launchShortcut(bound.payload)
                true
            }
            // Only the icon knows which folder it means; the swipe path
            // (LauncherActivity.runIconGesture) launches the item or opens
            // the folder.
            GestureAction.LAUNCH_FOLDER_ITEM, GestureAction.OPEN_FOLDER -> false
            // An icon's own never gets here: runIconGesture opens its menu.
            GestureAction.LONG_PRESS -> {
                host.longPressHome()
                true
            }
            GestureAction.LAUNCH_INTENT -> {
                bound.payload?.let(host::launchIntentUri)
                bound.payload != null
            }
            GestureAction.TOGGLE_STATUS_BAR -> {
                viewModel.set(Pref.hideStatusBar, !viewModel.state.value.prefs.screen.hideStatusBar)
                true
            }
            GestureAction.TOGGLE_DOCK -> {
                host.toggleDock()
                true
            }
            GestureAction.EXPAND_DOCK -> {
                host.toggleDockFold()
                true
            }
            GestureAction.JUMP_TO_PAGE -> {
                bound.payload?.toIntOrNull()?.let { page ->
                    host.showPage(page.coerceIn(0, viewModel.state.value.model.pageCount - 1))
                }
                true
            }
            GestureAction.DESKTOP_PREVIEWS -> {
                host.showDesktopPreviews()
                true
            }
            GestureAction.OPEN_FEED -> {
                if (viewModel.state.value.prefs.feed.feedEnabled) {
                    host.openFeed()
                } else {
                    PillToast.makeText(activity, R.string.feed_disabled_hint, Toast.LENGTH_SHORT).show()
                }
                true
            }
            GestureAction.VOICE_SEARCH -> {
                startVoiceSearch()
                true
            }
            GestureAction.PRIVATE_SPACE -> {
                host.openPrivateSpace(anchor)
                true
            }
            GestureAction.OPEN_CHOSEN_FOLDER -> {
                openFolder(bound.payload, anchor)
                true
            }
            // Nebula: the phone's own controls.
            GestureAction.FLASHLIGHT,
            GestureAction.SCREENSHOT,
            GestureAction.POWER_MENU,
            GestureAction.OPEN_CAMERA,
            GestureAction.MEDIA_PLAY_PAUSE,
            GestureAction.MEDIA_NEXT,
            GestureAction.MEDIA_PREVIOUS,
            GestureAction.VOLUME_PANEL,
            GestureAction.SHOW_ALARMS,
            GestureAction.LOCKED_APPS -> DeviceActionRunner.run(activity, bound.action)
        }
    }

    // A folder that is gone is said to be; the gesture keeps it, for an Undo
    // or a restored backup to bring it back.
    private fun openFolder(payload: String?, anchor: View?) {
        val opened = FolderTarget.decode(payload)?.let { host.openFolder(it, anchor) } ?: false
        if (!opened) PillToast.makeText(activity, R.string.action_folder_gone, Toast.LENGTH_SHORT).show()
    }

    // Payload is "pkg/cls@userSerial".
    fun launchApp(payload: String?) {
        val (component, serial) = LaunchTarget.split(payload ?: return)
        val pkg = component.substringBefore('/')
        val cls = component.substringAfter('/', "")
        if (pkg.isEmpty() || cls.isEmpty()) return
        host.launchApp(LaunchableApp(pkg, cls, "", serial))
    }

    // Payload is "pkg|shortcutId@userSerial".
    fun launchShortcut(payload: String?) {
        val (body, serial) = LaunchTarget.split(payload ?: return)
        val pkg = body.substringBefore('|')
        val shortcutId = body.substringAfter('|', "")
        if (pkg.isEmpty() || shortcutId.isEmpty()) return
        host.launchShortcut(pkg, shortcutId, serial)
    }

    // Fire-and-forget voice search: web voice search, else the voice command
    // assistant, else a toast. Blind-start each so a missing app can't crash.
    private fun startVoiceSearch() {
        val intents = listOf(
            Intent(RecognizerIntent.ACTION_WEB_SEARCH),
            Intent(Intent.ACTION_VOICE_COMMAND),
            Intent(Intent.ACTION_ASSIST)
        )
        // Nebula: the app that listens may be a private one.
        if (VoiceSearch.guard(activity, intents) { startVoiceSearch() }) return
        for (intent in intents) {
            val ok = runCatching {
                activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            if (ok) return
        }
        PillToast.makeText(activity, R.string.voice_search_unavailable, Toast.LENGTH_SHORT).show()
    }

    // Recents and quick settings both need the accessibility service, same as
    // lock; say why and offer the way there, rather than fail silently or
    // throw the user out of the home screen.
    // Nebula: only when it is off; one still connecting is waited for.
    private fun globalAction(act: () -> Boolean): Boolean {
        ServiceActions.run(activity, act)
        return true
    }

    // Screen lock needs an accessibility service on API 28+; without it we
    // tell the user rather than silently doing nothing.
    private fun lockScreen(): Boolean {
        when (viewModel.state.value.prefs.gestures.lockMethod) {
            // Selected but not yet granted: send the user to enable it.
            LockMethod.DEVICE_ADMIN -> if (!NebulaDeviceAdmin.lock(activity)) NebulaDeviceAdmin.ask(activity)
            // su runs off the main thread and says itself why it failed.
            LockMethod.ROOT -> RootLock.lock(activity)
            LockMethod.ACCESSIBILITY -> globalAction { NebulaAccessibilityService.lockScreen() }
        }
        return true
    }
}
