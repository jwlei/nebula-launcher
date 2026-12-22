package com.supernova.launcher.ui

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.gesture.GestureAction

// Nebula: what each of DeviceActions does, and its label. ActionRunner and
// EnumLabels hand these actions here; their tiles are in ActionIcons.
object DeviceActionRunner {

    // True when the action was taken up (as ActionRunner.run).
    fun run(activity: ComponentActivity, action: GestureAction): Boolean {
        val handled = action in com.supernova.launcher.gesture.DeviceActions.actions
        when (action) {
            GestureAction.FLASHLIGHT ->
                if (!Torch.toggle(activity)) toast(activity, R.string.action_flashlight_unavailable)
            GestureAction.SCREENSHOT -> global(activity, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            GestureAction.POWER_MENU -> global(activity, AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            GestureAction.OPEN_CAMERA -> start(activity, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            GestureAction.SHOW_ALARMS -> start(activity, Intent(AlarmClock.ACTION_SHOW_ALARMS))
            GestureAction.MEDIA_PLAY_PAUSE -> mediaKey(activity, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            GestureAction.MEDIA_NEXT -> mediaKey(activity, KeyEvent.KEYCODE_MEDIA_NEXT)
            GestureAction.MEDIA_PREVIOUS -> mediaKey(activity, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            GestureAction.LOCKED_APPS -> (activity as? com.supernova.launcher.LauncherActivity)?.openLockedApps(null)
            GestureAction.VOLUME_PANEL -> activity.getSystemService(AudioManager::class.java)
                ?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
            else -> Unit
        }
        return handled
    }

    @StringRes
    fun label(action: GestureAction): Int = when (action) {
        GestureAction.FLASHLIGHT -> R.string.action_flashlight
        GestureAction.SCREENSHOT -> R.string.action_screenshot
        GestureAction.POWER_MENU -> R.string.action_power_menu
        GestureAction.OPEN_CAMERA -> R.string.action_open_camera
        GestureAction.SHOW_ALARMS -> R.string.action_show_alarms
        GestureAction.MEDIA_PLAY_PAUSE -> R.string.action_media_play_pause
        GestureAction.MEDIA_NEXT -> R.string.action_media_next
        GestureAction.MEDIA_PREVIOUS -> R.string.action_media_previous
        GestureAction.VOLUME_PANEL -> R.string.action_volume_panel
        GestureAction.LOCKED_APPS -> R.string.action_locked_apps
        else -> R.string.action_none
    }

    // Through the accessibility service; without it, say why and offer the
    // way there, as Recents and Quick settings do.
    private fun global(activity: ComponentActivity, action: Int) = ServiceActions.run(activity) {
        SupernovaAccessibilityService.service()?.performGlobalAction(action) == true
    }

    private fun start(activity: Activity, intent: Intent) {
        // Nebula: the camera or clock app may be private.
        if (PackageLock.guardStart(activity, intent) { start(activity, intent) }) return
        val started = runCatching { activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        if (!started) toast(activity, R.string.action_app_unavailable)
    }

    // A press and release of a media key, to whatever is playing (or last
    // played).
    private fun mediaKey(activity: Activity, code: Int) {
        val audio = activity.getSystemService(AudioManager::class.java) ?: return
        val now = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0))
    }

    private fun toast(activity: Activity, @StringRes text: Int) =
        Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()
}
