package com.supernova.launcher.search

// One search source feeding the global search surface. Implementations must
// be callable off the main thread; in-memory providers (apps, calculator)
// should return synchronously and fast, binder/content-provider sources are
// invoked from a cancellable coroutine by the orchestrator.
interface SearchProvider {
    val id: String
    fun search(query: String): List<SearchResult>
}

// Result variants for the global search surface. Drawables ride along where
// the producing provider already resolved them off the main thread (shortcut
// and contact icons), so binds stay allocation-free.
sealed class SearchResult {
    data class Calculation(val expression: String, val display: String) : SearchResult()
    // highlight: the label ranges the query matched (AppMatcher), which
    // the search window emboldens.
    data class App(
        val app: com.supernova.launcher.data.LaunchableApp,
        val highlight: List<IntRange> = emptyList()
    ) : SearchResult()
    data class Shortcut(
        val packageName: String,
        val shortcutId: String,
        val label: String,
        val userSerial: Long,
        val icon: android.graphics.drawable.Drawable?,
        // The app it opens in, shown under the label in the results list.
        val appName: String? = null
    ) : SearchResult()
    data class Contact(
        val contactId: Long,
        val lookupKey: String,
        val name: String,
        val photo: android.graphics.drawable.Drawable?,
        // First phone number, resolved only when contact cards are on (D4).
        val phoneNumber: String? = null,
        val normalizedNumber: String? = null,
        // Nebula: what other apps offer for them, with the cards on too.
        val inApps: List<InApp> = emptyList()
    ) : SearchResult() {
        // label: in the app's own words ("Message +47 ..."); call: a call or
        // a video call rather than a chat.
        data class InApp(
            val app: com.supernova.launcher.data.LaunchableApp,
            val label: String?,
            val intent: android.content.Intent,
            val call: Boolean
        )

        // Those with a button on the row; the others are in its menu.
        val chats: List<InApp> get() = ContactApps.buttons(inApps, { it.app.packageName }, { it.call })
    }
    // A launcher folder (workspace item or drawer folder-group); exactly one
    // of itemId / groupId is set. The icon is resolved at match time.
    // privateSpace: neither is set, and the row opens the private space's
    // card (PrivateSpaceSearchProvider).
    data class Folder(
        val itemId: String?,
        val groupId: String?,
        val label: String,
        val icon: android.graphics.drawable.Drawable?,
        val privateSpace: Boolean = false,
        // Nebula: the same for the Private apps (LockedAppsSearchProvider).
        val lockedApps: Boolean = false
    ) : SearchResult() {
        // Opens a card behind a lock of its own, rather than a folder.
        val opensCard: Boolean get() = privateSpace || lockedApps
    }

    // Nebula: something to open by its intent: what the query asks to have
    // done (QuickActionProvider), or a page of the phone's settings.
    data class Action(
        val id: String,
        val label: String,
        val icon: Int,
        val intent: android.content.Intent,
        // Under the label.
        val detail: String? = null,
        // Above everything found, rather than among it.
        val quick: Boolean = false,
        val onEnter: Boolean = true,
        // Nebula: Enter does it even over an app found (QuickAction.overApps).
        val overApps: Boolean = true,
        // Nebula: the app the label names, for a private one's prompt (LockPrompt).
        val app: String? = null
    ) : SearchResult()

    // A custom card matched by name; rendered as the full card.
    data class Card(val card: com.supernova.launcher.feed.FeedCard) : SearchResult()

    data class Web(val query: String, val provider: WebEngine) : SearchResult()
    data class ProviderChips(val query: String) : SearchResult()

    companion object {
        // What Enter opens: the first row the results list shows that one tap
        // opens, in the list's own order. A calculation only copies, and a
        // card's actions are its own. A site the query looks like waits for
        // any app it finds.
        fun firstOpenable(results: List<SearchResult>): SearchResult? =
            results.firstOrNull { it is Action && it.quick && it.onEnter && it.overApps }
                ?: results.firstOrNull { it is App }
                ?: results.firstOrNull { it is Action && it.quick && it.onEnter }
                ?: results.firstOrNull { it is Folder }
                ?: results.firstOrNull { it is Action && !it.quick }
                ?: results.firstOrNull { it is Shortcut }
                ?: results.firstOrNull { it is Contact }
    }
}

class MathSearchProvider : SearchProvider {
    override val id: String = ID

    override fun search(query: String): List<SearchResult> {
        val result = Calculator.evaluate(query) ?: return emptyList()
        return listOf(SearchResult.Calculation(query, result.display))
    }

    companion object {
        const val ID = "math"
    }
}
