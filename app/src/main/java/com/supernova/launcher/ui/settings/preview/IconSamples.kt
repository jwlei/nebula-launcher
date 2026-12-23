package com.supernova.launcher.ui.settings.preview

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.lifecycle.viewModelScope
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.LauncherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: which apps the Icons and labels page's preview shows, so that each
// of its rows has something to change there: one icon wears the badge and
// one the swipe mark, one name is long enough for two lines (Single line
// labels), and one icon is of the old kind (Old-style icons).
internal object IconSamples {

    const val COUNT = 5
    const val BADGED = 1
    const val MARKED = 2

    // The first few apps, then a long name and the old-style one; where
    // there is none, or it is not among apps, the next app stands there.
    fun <T : Any> arrange(apps: List<T>, oldStyle: T?, name: (T) -> String): List<T> {
        val old = oldStyle?.takeIf { it in apps }
        val others = apps.filter { it != old }
        val long = others.firstOrNull { wraps(name(it)) }
        val last = listOfNotNull(long, old)
        return others.filter { it != long }.take(COUNT - last.size) + last
    }

    // Two words or more, and too long for one line under an icon.
    private fun wraps(name: String): Boolean = name.length >= LONG_NAME && ' ' in name.trim()

    private const val LONG_NAME = 14
}

// Nebula: the first app whose own icon is one picture, not the two layers of
// a newer one (AdaptiveIconDrawable). Looked for once, off the main thread,
// as each app's icon is loaded to tell.
internal class OldStyleApp {

    var app: LaunchableApp? = null
        private set
    private var search: Job? = null

    // onFound: on the main thread, only when there is one.
    fun find(viewModel: LauncherViewModel, apps: List<LaunchableApp>, onFound: () -> Unit) {
        if (search != null || apps.isEmpty()) return
        val catalog = viewModel.appCatalog()
        val context = viewModel.getApplication<android.app.Application>()
        search = viewModel.viewModelScope.launch {
            app = withContext(Dispatchers.Default) {
                apps.firstOrNull { it.userSerial == catalog.ownSerial && isOldStyle(context, it) }
            }
            if (app != null) onFound()
        }
    }

    private fun isOldStyle(context: Context, app: LaunchableApp): Boolean {
        val icon = runCatching {
            context.packageManager.getActivityIcon(ComponentName(app.packageName, app.className))
        }.getOrNull()
        return icon != null && icon !is AdaptiveIconDrawable
    }
}
