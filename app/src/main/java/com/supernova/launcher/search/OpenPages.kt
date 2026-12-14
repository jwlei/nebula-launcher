package com.supernova.launcher.search

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

// Nebula: whether something on the phone opens an intent, and lets Nebula open
// it: some of Android's settings pages are there and closed to other apps.
object OpenPages {

    fun opens(context: Context, intent: Intent): Boolean {
        val page = context.packageManager.resolveActivity(intent, 0)?.activityInfo ?: return false
        val needs = page.permission
        return page.exported &&
            (needs == null || context.checkSelfPermission(needs) == PackageManager.PERMISSION_GRANTED)
    }
}
