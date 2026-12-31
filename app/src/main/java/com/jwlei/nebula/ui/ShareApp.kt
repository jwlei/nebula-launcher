package com.jwlei.nebula.ui

import android.content.Context
import android.content.Intent
import com.jwlei.nebula.runLogged

// Nebula: Share app, a row an app's long-press menu can have: its name and a
// link to its page, to any app that takes text.
object ShareApp {

    private const val OWN_PAGE = "https://github.com/jwlei/nebula-launcher"
    private const val F_DROID = "org.fdroid."

    fun share(context: Context, packageName: String, label: CharSequence) {
        val link = link(packageName, AppStores.installerOf(context, packageName), context.packageName)
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, label.toString())
            .putExtra(Intent.EXTRA_TEXT, "$label\n$link")
        runLogged("share app") {
            context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    // F-Droid's page for what F-Droid put on, Nebula's own page for Nebula,
    // which no store has, and the Play Store's for the rest.
    fun link(packageName: String, installer: String?, ownPackage: String): String = when {
        packageName == ownPackage -> OWN_PAGE
        installer?.startsWith(F_DROID) == true -> "https://f-droid.org/packages/$packageName"
        else -> "https://play.google.com/store/apps/details?id=$packageName"
    }
}
