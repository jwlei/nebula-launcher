package com.jwlei.nebula.ui.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import androidx.core.net.toUri
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.AppStores
import com.jwlei.nebula.ui.TestBuild
import com.jwlei.nebula.ui.outlinedDialog
import java.net.URLEncoder

// Nebula: About > Get dev builds: what a dev build is, and the two ways to one.
object DevBuilds {

    // Not in an install from Google Play, whose rules keep an app from
    // sending people elsewhere for its updates.
    fun offered(context: Context): Boolean = !AppStores.fromPlay(context, context.packageName)

    fun summary(context: Context): String = context.getString(
        if (TestBuild.version(context) != null) R.string.dev_builds_on else R.string.dev_builds_summary
    )

    fun show(activity: Activity, makeBackup: () -> Unit) {
        val dialog = outlinedDialog(activity)
            .setTitle(R.string.dev_builds)
            .setMessage(R.string.dev_builds_message)
            .setPositiveButton(R.string.dev_builds_obtainium) { _, _ -> openObtainium(activity) }
            .setNegativeButton(R.string.dev_builds_github) { _, _ -> AboutLinks.open(activity, releasesUrl(activity)) }
            .setNeutralButton(R.string.group_backup_save, null)
            .show()
        // Set here, not in the builder, whose buttons close the dialog: the
        // two ways are still there after the backup.
        dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setOnClickListener { makeBackup() }
    }

    // Every release, newest first: right after a public release the dev
    // build's own page has an older one, which Android won't install over it.
    private fun releasesUrl(context: Context) = context.getString(R.string.about_source_url) + "/releases"

    // Obtainium asks before it adds anything. Without it, its own page.
    private fun openObtainium(context: Context) {
        val link = obtainiumLink(context.getString(R.string.about_source_url))
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            AboutLinks.open(context, OBTAINIUM_PAGE)
        }
    }

    // Adds Nebula with prereleases on. The version is read from the release's
    // title: every dev build has the same tag, so by the tag there would never
    // be a new one. Obtainium takes the settings as JSON text inside the JSON.
    internal fun obtainiumLink(sourceUrl: String): String {
        val settings = """{"includePrereleases":true,"releaseTitleAsVersion":true,""" +
            """"versionExtractionRegEx":"$VERSION_IN_TITLE","matchGroupToUse":"0"}"""
        val app = """{"id":"$APP_ID","url":"$sourceUrl","author":"jwlei","name":"Nebula Launcher",""" +
            """"additionalSettings":"${settings.replace("\"", "\\\"")}"}"""
        return "obtainium://app/" + URLEncoder.encode(app, "UTF-8").replace("+", "%20")
    }

    // "0.5.0-dev.10" in "Nebula Launcher 0.5.0-dev.10", as the installed app
    // names its version. No backslashes, which the JSON would need escaped.
    internal const val VERSION_IN_TITLE = "[0-9]+[.][0-9]+[^ ]*"

    // The published app's, in a debug build too.
    private const val APP_ID = "com.jwlei.nebula"
    private const val OBTAINIUM_PAGE = "https://github.com/ImranR98/Obtainium"
}
