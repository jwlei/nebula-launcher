package com.jwlei.nebula.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import com.jwlei.nebula.runLogged

// Nebula: the icon of a shortcut published without one, its app's.
typealias StandIn = () -> Drawable?

// Nebula: whether the system hands out a user's shortcuts now: only to the home
// app, and not those of a profile that is off.
fun Context.readsShortcuts(user: UserHandle?): Boolean = runCatching {
    val users = getSystemService(UserManager::class.java)
    user != null && getSystemService(LauncherApps::class.java).hasShortcutHostPermission() &&
        users.isUserUnlocked(user) && !users.isQuietModeEnabled(user)
}.getOrDefault(false)

// App shortcuts as menus, search and cards list them, their icons in their
// app's icon shape and badged for their profile. The icons are never to be
// stored: a home item's picture is shaped when it is drawn
// (AppCatalog.renderShortcutItem).
//
// A menu opening on the main thread gets a LateIcon on a cache miss, before the
// picture is even asked for where it says what stands in for one (icon). Search
// already runs on a worker, so it can publish the row with its icon ready.
internal class ListedShortcuts(
    private val context: Context,
    private val renderer: IconRenderer,
    private val badge: ProfileBadge,
    // Draws ahead of a warm, under the catalog's render lock.
    private val locked: (() -> Drawable) -> Drawable
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val drawn = LruCache<String, Drawable>(MAX_ICONS)

    // Nebula: the shortcuts found to have no picture of their own. Their app's
    // icon stands in at once the next time: asked afresh, the row began empty
    // at every opening of the menu.
    private val bare = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    // What a package publishes, dynamic or manifest; `flags` asks for more.
    // Only the default home app may ask: none, otherwise.
    fun of(packageName: String, user: UserHandle, flags: Int = 0): List<ShortcutInfo> {
        val query = LauncherApps.ShortcutQuery().setPackage(packageName).setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or flags
        )
        return runCatching { launcherApps.getShortcuts(query, user) }.getOrNull().orEmpty()
    }

    // Even a system-shaped shortcut can have padding inside its drawable.
    // Fit the artwork before the profile badge can affect its bounds.
    // Nebula: given a stand-in, a menu waits for nothing: whether there is a
    // picture is known only once the system has handed it over, and a long
    // press asked for up to four in turn.
    fun icon(
        shortcut: ShortcutInfo,
        shape: IconShape,
        customShape: CustomShapeSpec?,
        standIn: StandIn? = null
    ): Drawable? {
        val key = "${shortcut.userHandle}/${shortcut.`package`}/${shortcut.id}|${shortcut.lastChangedTimestamp}|" +
            "$shape|${customShape?.encode()}|${renderer.reshapeLegacy}|${renderer.normalizeSize}|" +
            "${context.resources.displayMetrics.densityDpi}"
        // A copy: a menu and a list can show it at once, at different sizes.
        val copy = drawn.get(key)?.let { it.constantState?.newDrawable(context.resources) ?: it }
        return when {
            copy != null -> copy
            standIn != null && key in bare -> standIn()
            standIn != null && onMain() -> late { icon(shortcut, shape, customShape, standIn) }
            else -> published(shortcut)?.let { own ->
                drawIcon(own) {
                    val shaped = locked { renderer.renderShortcut(own, shape, customShape) }
                    badge.on(shaped, shortcut.userHandle).also { drawn.put(key, it) }
                }
            } ?: run {
                bare += key
                standIn?.invoke()
            }
        }
    }

    // As the app published it.
    fun published(shortcut: ShortcutInfo): Drawable? = runCatching {
        launcherApps.getShortcutIconDrawable(shortcut, context.resources.displayMetrics.densityDpi)
    }.getOrNull()

    fun clear() {
        drawn.evictAll()
        bare.clear()
    }

    private fun drawIcon(fallback: Drawable, draw: () -> Drawable): Drawable {
        if (!onMain()) return runLogged("render shortcut icon", draw).getOrDefault(fallback)
        return late(fallback, draw)
    }

    private fun late(fallback: Drawable? = null, draw: () -> Drawable?): Drawable {
        val late = LateIcon()
        IconThread.render(draw) { late.drawable = it ?: fallback }
        return late
    }

    private fun onMain(): Boolean = Looper.myLooper() == Looper.getMainLooper()

    private companion object {
        // About 100 KB each.
        const val MAX_ICONS = 32
    }
}
