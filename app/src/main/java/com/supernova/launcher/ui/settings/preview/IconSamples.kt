package com.supernova.launcher.ui.settings.preview

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.lifecycle.viewModelScope
import com.supernova.launcher.data.AppCatalog
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.LauncherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: which apps the Icons and labels page's preview shows, so that each
// of its rows has something to change there: one icon wears the badge and
// one the swipe mark, one name is long enough for two lines (Single line
// labels), one icon is of the old kind (Old-style icons), and one is drawn as
// a themed icon while those are on (Themed icons, Glass background).
internal object IconSamples {

    const val COUNT = 5
    const val BADGED = 1
    const val MARKED = 2

    // The themed one, the first few apps, then a long name and the old-style
    // one; where there is none, or it is not among apps, the next app stands
    // there.
    fun <T : Any> arrange(apps: List<T>, oldStyle: T?, themed: T? = null, name: (T) -> String): List<T> {
        val first = themed?.takeIf { it in apps }
        val old = oldStyle?.takeIf { it in apps && it != first }
        val others = apps.filter { it != old && it != first }
        val long = others.firstOrNull { wraps(name(it)) }
        val last = listOfNotNull(long, old)
        val lead = listOfNotNull(first)
        return lead + others.filter { it != long }.take(COUNT - lead.size - last.size) + last
    }

    // Two words or more, and too long for one line under an icon.
    private fun wraps(name: String): Boolean = name.length >= LONG_NAME && ' ' in name.trim()

    private const val LONG_NAME = 14
}

// Nebula: the apps the preview needs by the kind of their own icon, looked for
// off the main thread, as each app's icon is loaded to tell: one whose icon is
// one picture, not the two layers of a newer one (AdaptiveIconDrawable), and
// one the Themed icons switch changes. Looked for again once the icon pack or
// Theme every app's icon is another.
internal class SampleKinds {

    var oldStyle: LaunchableApp? = null
        private set
    var themed: LaunchableApp? = null
        private set
    private var search: Job? = null
    private var searched: Pair<String, Boolean>? = null

    // onFound: on the main thread, only when either is another than before.
    fun find(viewModel: LauncherViewModel, apps: List<LaunchableApp>, onFound: () -> Unit) {
        val prefs = viewModel.state.value.prefs
        val key = prefs.iconPack to prefs.themedIconsAutogen
        if (key == searched || apps.isEmpty()) return
        searched = key
        search?.cancel()
        val catalog = viewModel.appCatalog()
        val context = viewModel.getApplication<android.app.Application>()
        val own = apps.filter { it.userSerial == catalog.ownSerial }
        search = viewModel.viewModelScope.launch {
            val before = oldStyle to themed
            val found = withContext(Dispatchers.Default) {
                own.firstOrNull { app -> iconOf(context, app).let { it != null && it !is AdaptiveIconDrawable } } to
                    own.firstOrNull { ownLook(catalog, it, prefs.iconPack) && themes(context, it, key.second) }
            }
            oldStyle = found.first
            themed = found.second
            if (found != before) onFound()
        }
    }

    // Drawn from its own icon: neither the pack nor an edit has another for it.
    private fun ownLook(catalog: AppCatalog, app: LaunchableApp, pack: String): Boolean {
        val edit = catalog.overrideFor(app.userSerial, app.packageName, app.className)
        val edited = edit != null &&
            (edit.iconPackPackage != null || edit.iconBase64 != null || edit.iconVariant != null)
        return !edited && (pack.isEmpty() || catalog.packMatches(pack, app.packageName, app.className).isEmpty())
    }

    // As AppCatalog.themedIcon decides it.
    private fun themes(context: Context, app: LaunchableApp, every: Boolean): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && iconOf(context, app).let {
            it != null && (every || (it as? AdaptiveIconDrawable)?.monochrome != null)
        }

    private fun iconOf(context: Context, app: LaunchableApp): Drawable? = runCatching {
        context.packageManager.getActivityIcon(ComponentName(app.packageName, app.className))
    }.getOrNull()
}
