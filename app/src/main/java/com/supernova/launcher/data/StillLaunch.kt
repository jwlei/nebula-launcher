package com.supernova.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle

// Nebula: opens an app with no transition of the system's, for animations
// off and for an app that comes in over a card (ui/LaunchCard). An empty
// custom animation in the options no longer does it: recent Android heeds
// those only between the screens of one app, and gives a task that opens its
// own animation. The intent's flag for none it does heed, and LauncherApps
// takes no flags, so the launcher starts the app itself.
internal object StillLaunch {

    // False leaves the app to LauncherApps: one of another profile (work,
    // private space), which only that can start, or one that didn't start.
    fun started(context: Context, app: LaunchableApp, ownSerial: Long, bounds: Rect?, options: Bundle?): Boolean {
        if (app.userSerial != ownSerial) return false
        val settings = OwnSettings.isIt(app.packageName, app.className, context.packageName)
        val intent = if (settings) OwnSettings.intent(context) else mainIntent(app)
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        intent.sourceBounds = bounds
        return runCatching { context.startActivity(intent, options) }.isSuccess
    }

    // The very intent LauncherApps starts an app with: another action or a
    // package named beside the component would open a second copy of its first
    // screen over an app already running.
    private fun mainIntent(app: LaunchableApp): Intent =
        Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.className))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
}
