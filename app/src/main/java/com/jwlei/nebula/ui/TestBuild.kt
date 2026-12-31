package com.jwlei.nebula.ui

import android.content.Context
import android.view.View
import android.widget.TextView

// Nebula: a test build's version ("0.3.5-dev.19", or a canary's,
// "0.5.0-canary.1": -PnebulaDev and -PnebulaCanary in app/build.gradle.kts),
// for the places that show which build is running (edit mode's chips). Null
// for a public release.
object TestBuild {
    private val MARKS = listOf("-dev.", "-canary.")

    fun version(context: Context): String? = of(
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    )

    fun of(versionName: String?): String? = versionName?.takeIf { MARKS.any(it::contains) }

    // The view shows the version in a test build; a release leaves it gone.
    fun label(view: TextView) {
        val version = version(view.context) ?: return
        view.text = version
        view.visibility = View.VISIBLE
    }
}
