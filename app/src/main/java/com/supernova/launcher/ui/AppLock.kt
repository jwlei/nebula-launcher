package com.supernova.launcher.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.SystemClock
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// Nebula: locked apps (pref lockedApps), which the user knows as Private
// apps: a section of their own apart from the hidden ones. They stay out of the drawer, search, folders and the
// pickers like hidden apps, and only show in the Private apps card
// (LockedAppsCard) once the phone's own lock (a fingerprint, face, PIN,
// pattern or password) is passed. An unlock holds for a short while, so the
// card's app opens without a second prompt, and ends when the home screen
// goes away (relock).
object AppLock {

    private var unlockedAt = 0L

    // Nebula: Unlock lasts, as the home screen last read it.
    @Volatile
    var lasts: com.supernova.launcher.data.UnlockLasts = com.supernova.launcher.data.UnlockLasts.MINUTE

    // The same keys as hidden apps: "userSerial/package/class". Nebula: any
    // entry of a private app's package for that user (PrivateKeys).
    fun isLocked(prefs: LauncherPrefs, key: String): Boolean =
        com.supernova.launcher.data.PrivateKeys.covers(prefs.lockedApps, key)

    // The apps a list may offer: no private ones, and none in Android's
    // private space, whose own tab is the only place they show.
    fun pickable(
        apps: List<com.supernova.launcher.data.LaunchableApp>,
        prefs: LauncherPrefs,
        key: (com.supernova.launcher.data.LaunchableApp) -> String
    ): List<com.supernova.launcher.data.LaunchableApp> = apps.filterNot { it.privateSpace || isLocked(prefs, key(it)) }

    fun unlocked(): Boolean = unlockedAt != 0L && SystemClock.elapsedRealtime() - unlockedAt < lasts.holdsMs

    fun relock() {
        unlockedAt = 0L
    }

    // What an unlock opened (the card, Search by index's private apps)
    // closed: with Ask every time, the next look asks again.
    fun closed() {
        if (lasts == com.supernova.launcher.data.UnlockLasts.EVERY_TIME) relock()
    }

    // Whether the phone has a lock to keep the private apps behind.
    fun hasScreenLock(context: android.content.Context): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    // Locks or unlocks some apps in one write. Nebula: an unlock takes out
    // every stored entry of the app, whichever of its entries was picked.
    // True when it also turned on Show Private apps in search (write).
    fun setLocked(viewModel: LauncherViewModel, keys: Set<String>, locked: Boolean): Boolean {
        val now = viewModel.state.value.prefs.lockedApps
        val unlocked = keys.flatMap { com.supernova.launcher.data.PrivateKeys.sameApp(now, it) }.toSet()
        return PrivateSet.write(viewModel, now, if (locked) now + keys else now - unlocked)
    }

    // Before a locked app opens from anywhere but the card (an icon left on
    // the home screen, a gesture set before it was locked): true when it
    // took over, asking for the unlock and opening it after.
    fun guard(
        activity: Activity,
        viewModel: LauncherViewModel,
        key: String,
        asked: LockPrompt = LockPrompt(),
        open: () -> Unit
    ): Boolean {
        if (!isLocked(viewModel.state.value.prefs, key) || unlocked()) return false
        // With Ask every time, locked again once it has opened: the unlock
        // was for this launch, not the next one from the home screen.
        authenticate(activity, asked) {
            open()
            closed()
        }
        return true
    }

    // The phone's lock, then onSuccess. A phone with no screen lock has
    // nothing to lock with: it says so and opens nothing. Nebula:
    // `asked.refused` runs when nothing will open (no lock, the prompt closed
    // or failed), for a screen that only waits for the answer and must close
    // either way.
    fun authenticate(activity: Activity, asked: LockPrompt = LockPrompt(), onSuccess: () -> Unit) {
        if (unlocked()) {
            onSuccess()
            return
        }
        val keyguard = activity.getSystemService(KeyguardManager::class.java)
        if (keyguard?.isDeviceSecure != true) {
            Toast.makeText(activity, R.string.locked_apps_no_screen_lock, Toast.LENGTH_LONG).show()
            asked.refused()
            return
        }
        val passed = {
            unlockedAt = SystemClock.elapsedRealtime()
            onSuccess()
        }
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> prompt(activity, asked, passed) {
                setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            }
            Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> prompt(activity, asked, passed) {
                @Suppress("DEPRECATION")
                setDeviceCredentialAllowed(true)
            }
            // Android 9's prompt can't fall back to the PIN: the system's
            // own confirm screen instead, which offers both on most phones.
            else -> ConfirmCredentialActivity.confirm(activity, asked, passed)
        }
    }

    private fun prompt(
        activity: Activity,
        asked: LockPrompt,
        passed: () -> Unit,
        allow: BiometricPrompt.Builder.() -> Unit
    ) {
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(activity.getString(R.string.locked_apps))
            .setSubtitle(asked.text(activity))
            .apply(allow)
            .build()
        // Nebula: a rotation replaces the screen that asked (Settings), and
        // its prompt goes with it: passed, it would open on a dead screen.
        // Only until it is answered: a cancel later could close a newer one.
        val gone = CancellationSignal()
        val stopWatching = whenDestroyed(activity, gone::cancel)
        prompt.authenticate(
            gone, activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    stopWatching()
                    if (!activity.isDestroyed) passed()
                }

                // Closed, cancelled or locked out: the prompt is gone.
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    stopWatching()
                    asked.refused()
                }
            }
        )
    }
}

// Runs `gone` once the activity is destroyed; what it returns stops the watch.
// Never for a bare Activity, which has no lifecycle to watch (WidgetTapActivity).
private fun whenDestroyed(activity: Activity, gone: () -> Unit): () -> Unit {
    val lifecycle = (activity as? LifecycleOwner)?.lifecycle ?: return {}
    val watch = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_DESTROY) gone() }
    lifecycle.addObserver(watch)
    return { lifecycle.removeObserver(watch) }
}

// Nebula: the system's confirm-your-PIN screen, for AppLock on Android 9. No
// window of its own; the waiting callback runs when it is passed.
class ConfirmCredentialActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val keyguard = getSystemService(KeyguardManager::class.java)
        @Suppress("DEPRECATION")
        val ask = keyguard?.createConfirmDeviceCredentialIntent(
            getString(R.string.locked_apps), intent.getStringExtra(EXTRA_TEXT)
        )
        if (ask == null) {
            finishWith(passed = false)
        } else {
            @Suppress("DEPRECATION")
            startActivityForResult(ask, REQUEST)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST) finishWith(resultCode == RESULT_OK)
    }

    private fun finishWith(passed: Boolean) {
        val then = if (passed) waiting else refusedWaiting
        waiting = null
        refusedWaiting = null
        finish()
        then?.invoke()
    }

    companion object {
        private const val REQUEST = 1
        private const val EXTRA_TEXT = "text"
        private var waiting: (() -> Unit)? = null
        private var refusedWaiting: (() -> Unit)? = null

        fun confirm(activity: Activity, asked: LockPrompt, passed: () -> Unit) {
            waiting = passed
            refusedWaiting = asked.refused
            // Nebula: passed holds the activity that asked. Destroyed before
            // an answer came (the screen left open behind Home), it is let
            // go of, and a later pass opens nothing on a dead screen.
            whenDestroyed(activity) {
                if (waiting === passed) {
                    waiting = null
                    refusedWaiting = null
                }
            }
            activity.startActivity(
                Intent(activity, ConfirmCredentialActivity::class.java).putExtra(EXTRA_TEXT, asked.text(activity))
            )
        }
    }
}
