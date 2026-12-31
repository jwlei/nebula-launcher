package com.jwlei.nebula.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.net.toUri
import com.jwlei.nebula.R
import com.jwlei.nebula.NebulaApp
import com.jwlei.nebula.ui.PillToast

// About's links and its What's new text.
object AboutLinks {

    // A browser for the link, or a short note when the phone has none.
    fun open(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            PillToast.makeText(context, R.string.about_no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    // A new GitHub issue on the bug report form, its version and device
    // fields filled in (the form reads field values from the query by their
    // ids in .github/ISSUE_TEMPLATE/bug_report.yml). The person sees all of
    // it before anything is sent.
    fun newIssueUrl(context: Context): String {
        val version = NebulaApp.versionLabel(context).orEmpty()
        val device = "${Build.MANUFACTURER} ${Build.MODEL}, " +
            "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        return context.getString(R.string.about_source_url) + "/issues/new?template=bug_report.yml" +
            "&version=" + android.net.Uri.encode(version) +
            "&device=" + android.net.Uri.encode(device)
    }

    // Nebula: the newest public release's page (UpdateCheck). GitHub sends
    // this address on to it, and leaves the dev pre-release out.
    fun latestReleaseUrl(context: Context): String =
        context.getString(R.string.about_source_url) + "/releases/latest"

    // Nebula: how to send a translation or a correction to one.
    fun translatingUrl(context: Context): String =
        context.getString(R.string.about_source_url) + "/blob/main/TRANSLATING.md"

    // One line a report needs: Nebula's version, Android's version and
    // the phone's maker and model.
    fun deviceDetails(context: Context): String = context.getString(
        R.string.about_device_details,
        NebulaApp.versionLabel(context).orEmpty(),
        Build.VERSION.RELEASE,
        Build.VERSION.SDK_INT,
        "${Build.MANUFACTURER} ${Build.MODEL}"
    )

    // The version row's tap and long press (#279), for a report started on GitHub
    // rather than from Report an issue. Android 13+ confirms a copy itself.
    fun copyDeviceDetails(context: Context) {
        val clip = android.content.ClipData.newPlainText(context.getString(R.string.app_name), deviceDetails(context))
        context.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(clip)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            PillToast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
        }
    }

    // Nebula: what this release changed (ReleaseNotes), a test build since
    // the last public release, or the newest notes the app carries (a debug
    // build ahead of its notes). Null when it carries none.
    fun releaseNotes(context: Context): ReleaseNotes.Release? {
        val files = runCatching { context.assets.list("") }.getOrNull().orEmpty()
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val code = info?.let(androidx.core.content.pm.PackageInfoCompat::getLongVersionCode) ?: 0L
        val testBuild = files.firstNotNullOfOrNull { name ->
            ReleaseNotes.sinceOf(name)?.let { since ->
                read(context, name)?.let { ReleaseNotes.testBuild(since, it, code, info?.versionName.orEmpty()) }
            }
        }
        if (testBuild != null) return testBuild
        val notes = files
            .mapNotNull { name -> NOTES.matchEntire(name)?.groupValues?.get(1)?.toLongOrNull()?.let { it to name } }
            .mapNotNull { (release, name) -> read(context, name)?.let { release to it } }
        return ReleaseNotes.latest(notes.toMap(), code)
    }

    private fun read(context: Context, asset: String): String? =
        runCatching { context.assets.open(asset).bufferedReader().use { it.readText() } }.getOrNull()

    // Nebula: "What's new in 0.3.6.1", or in a test build since it; a canary
    // is named whole, "0.5.0-canary.1".
    fun whatsNewTitle(context: Context, release: ReleaseNotes.Release?): String {
        release?.since?.let { return context.getString(R.string.whats_new_since_title, it) }
        val version = release?.canary ?: ReleaseNotes.versionOf(
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        )
        return context.getString(R.string.about_whats_new_title, version)
    }

    // Every release's notes, one after another; for a test build, which is
    // not in there, the page that lists all it has. Null where there is none.
    fun changelogUrl(context: Context, release: ReleaseNotes.Release?): String? =
        ReleaseNotes.fullListPath(release)?.let { context.getString(R.string.about_source_url) + it }

    private val NOTES = Regex("""(\d+)\.txt""")
}
