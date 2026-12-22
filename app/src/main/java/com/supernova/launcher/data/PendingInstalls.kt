package com.supernova.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Process
import android.os.UserManager
import com.supernova.launcher.runLogged

// Nebula: the apps with an install under way, as the store has them on a new
// phone. One of these isn't gone, only not here yet: a restored backup and
// the look for missed uninstalls both leave its place alone.
internal class PendingInstalls(private val apps: Set<App>) {

    data class App(val packageName: String, val userSerial: Long)

    fun keeps(
        packageName: String,
        userSerial: Long,
        installed: (packageName: String, userSerial: Long) -> Boolean
    ): Boolean = installed(packageName, userSerial) || App(packageName, userSerial) in apps

    companion object {
        // One call to the system, so off the main thread. Take it before
        // asking what is installed: an install that ends in between is then
        // found in one of the two. It needs no permission beyond seeing the
        // packages (QUERY_ALL_PACKAGES), and not the home role either.
        fun now(context: Context): PendingInstalls {
            val apps = runLogged("list installs under way") {
                val users = context.getSystemService(UserManager::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val launcherApps = context.getSystemService(LauncherApps::class.java)
                    launcherApps.allPackageInstallerSessions.mapNotNull { session ->
                        session.appPackageName?.let { App(it, users.getSerialNumberForUser(session.user)) }
                    }
                } else {
                    val own = users.getSerialNumberForUser(Process.myUserHandle())
                    context.packageManager.packageInstaller.allSessions.mapNotNull { session ->
                        session.appPackageName?.let { App(it, own) }
                    }
                }
            }
            return PendingInstalls(apps.getOrDefault(emptyList()).toSet())
        }
    }
}

// Nebula: AppCatalog.keepsPlace for a whole restore, an app still installing
// too. The installs under way are asked for once, here: off the main thread.
internal fun AppCatalog.placeKeeper(context: Context): (packageName: String, userSerial: Long) -> Boolean {
    val pending = PendingInstalls.now(context)
    return { packageName, userSerial -> pending.keeps(packageName, userSerial, this::keepsPlace) }
}

// Nebula: an install was cancelled or failed (StoppedInstalls).
internal data object InstallStopped : AppChange

// Nebula: hears of an install that was cancelled or failed. The system sends
// no package change for one, and the place kept for the app is given up.
internal class StoppedInstalls(
    private val context: Context,
    private val launcherApps: LauncherApps,
    private val onStopped: () -> Unit
) : PackageInstaller.SessionCallback() {

    fun register() {
        runLogged("watch installs") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                launcherApps.registerPackageInstallerSessionCallback(context.mainExecutor, this)
            } else {
                context.packageManager.packageInstaller.registerSessionCallback(this)
            }
        }
    }

    fun unregister() {
        runLogged("stop watching installs") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                launcherApps.unregisterPackageInstallerSessionCallback(this)
            } else {
                context.packageManager.packageInstaller.unregisterSessionCallback(this)
            }
        }
    }

    override fun onFinished(sessionId: Int, success: Boolean) {
        if (!success) onStopped()
    }

    override fun onCreated(sessionId: Int) = Unit

    override fun onBadgingChanged(sessionId: Int) = Unit

    override fun onActiveChanged(sessionId: Int, active: Boolean) = Unit

    override fun onProgressChanged(sessionId: Int, progress: Float) = Unit
}
