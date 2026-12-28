package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.runLogged
import com.supernova.launcher.search.SearchResult

// Nebula: a found contact in another app (search/ContactApps): which app
// search may name there, and opening it.
internal object ContactInApp {

    // Null for an app search doesn't show: hidden, or private.
    fun app(viewModel: LauncherViewModel, packageName: String): LaunchableApp? {
        val own = viewModel.appCatalog().ownSerial
        return viewModel.searchableApps().firstOrNull {
            it.packageName == packageName && it.userSerial == own &&
                !com.supernova.launcher.data.DrawerShortcuts.isOne(it)
        }
    }

    fun open(context: Context, entry: SearchResult.Contact.InApp) {
        val asked = LockPrompt { entry.app.label }
        if (PackageLock.guardStart(context, entry.intent, asked) { open(context, entry) }) return
        runLogged("open a contact in ${entry.app.packageName}") { context.startActivity(entry.intent) }
    }
}
