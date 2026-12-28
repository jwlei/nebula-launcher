package com.supernova.launcher.ui

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

// Nebula: whether the home screen comes into view because the phone was just
// unlocked, for Returning home's Only after unlocking. The system's word that
// the user is back (ACTION_USER_PRESENT) can come before or after the launcher
// is resumed, so the screen going off counts until then. Pure, for tests.
internal class JustUnlocked(private val now: () -> Long) {
    private var wentOff = false
    private var presentAt: Long? = null

    fun screenOff() {
        wentOff = true
        presentAt = null
    }

    // Unlocked, or awake with no lock on.
    fun present() {
        if (wentOff) presentAt = now()
        wentOff = false
    }

    // Asked once for each return: what an unlock into another app leaves is
    // over by the time that app is left.
    fun take(): Boolean {
        val unlocked = wentOff || presentAt?.let { now() - it <= AT_ONCE_MS } == true
        wentOff = false
        presentAt = null
        return unlocked
    }

    private companion object {
        const val AT_ONCE_MS = 1000L
    }
}

internal class UnlockWatch(private val activity: ComponentActivity) : DefaultLifecycleObserver {
    private val unlocked = JustUnlocked(SystemClock::elapsedRealtime)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> unlocked.screenOff()
                Intent.ACTION_USER_PRESENT -> unlocked.present()
                // Nothing to unlock: no word of the user follows.
                Intent.ACTION_SCREEN_ON -> if (!isLocked()) unlocked.present()
            }
        }
    }

    init {
        activity.lifecycle.addObserver(this)
    }

    fun take(): Boolean = unlocked.take()

    override fun onCreate(owner: LifecycleOwner) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(activity, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy(owner: LifecycleOwner) = activity.unregisterReceiver(receiver)

    private fun isLocked(): Boolean =
        activity.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
}
