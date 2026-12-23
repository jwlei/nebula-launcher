package com.supernova.launcher.widget.own

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.view.KeyEvent
import androidx.core.content.edit
import com.supernova.launcher.ui.PrivateApps

// Nebula: the media app last heard by MediaWatch, so the Media player widget
// still offers play once nothing is playing. Kept on disk: the widget is
// drawn again after a reboot with no session to read.
internal object LastPlayer {

    private const val FILE = "nebula_media_widget"
    private const val KEY = "last_player"

    // Written only when the player changes, not with each report.
    fun remember(context: Context, packageName: String) {
        val store = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (store.getString(KEY, null) != packageName) store.edit { putString(KEY, packageName) }
    }

    // The last player and how to open it, while it is still installed. None
    // while it is a private app: the widget would name it.
    fun of(context: Context): Pair<String, Intent>? {
        val pkg = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
            ?.takeUnless { it in PrivateApps.packages(context) }
        val launch = pkg?.let { context.packageManager.getLaunchIntentForPackage(it) }
        return launch?.let { pkg to it }
    }

    fun label(context: Context, packageName: String): String? = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrNull()

    // A play key sent with no session active goes where Android sends a
    // headset's: the app that last played, which starts again (and is
    // allowed to, unlike a broadcast of our own to it).
    fun resume(context: Context) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach {
            audio.dispatchMediaKeyEvent(KeyEvent(it, KeyEvent.KEYCODE_MEDIA_PLAY))
        }
    }
}
