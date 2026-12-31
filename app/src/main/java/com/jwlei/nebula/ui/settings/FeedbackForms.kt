package com.jwlei.nebula.ui.settings

import android.content.Context
import android.net.Uri
import android.os.Build
import com.jwlei.nebula.NebulaApp
import com.jwlei.nebula.R

// Nebula: the GitHub forms behind About's Issue or suggestion. The person sees
// all of a form before anything is sent.
object FeedbackForms {

    // The bug report form, its version and device fields filled in (the form
    // reads field values from the query by their ids in
    // .github/ISSUE_TEMPLATE/bug_report.yml).
    fun issueUrl(context: Context): String {
        val version = NebulaApp.versionLabel(context).orEmpty()
        val device = "${Build.MANUFACTURER} ${Build.MODEL}, " +
            "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        return formUrl(context, "bug_report.yml") +
            "&version=" + Uri.encode(version) +
            "&device=" + Uri.encode(device)
    }

    // The feature request form, which asks for no version or device.
    fun suggestionUrl(context: Context): String = formUrl(context, "feature_request.yml")

    private fun formUrl(context: Context, template: String) =
        context.getString(R.string.about_source_url) + "/issues/new?template=" + template
}
