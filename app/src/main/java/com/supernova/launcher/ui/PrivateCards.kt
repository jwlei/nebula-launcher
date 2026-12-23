package com.supernova.launcher.ui

import com.supernova.launcher.data.LaunchTarget
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.feed.CardItems
import com.supernova.launcher.feed.FeedCard

// Nebula: the private apps (AppLock) on custom cards, in the feed and in
// search. A card keeps the apps and shortcuts put on it, but one of a
// private app isn't drawn until the unlock: a shortcut's name can be a
// chat's. Only drawing asks here, so nothing is taken off the card itself.
internal object PrivateCards {

    // target: "pkg/cls@serial" or "pkg|shortcutId@serial" (LaunchTarget).
    fun hides(prefs: LauncherPrefs, target: String): Boolean {
        val (body, serial) = LaunchTarget.split(target)
        return PackageLock.hides(prefs, serial, body.substringBefore('|').substringBefore('/'))
    }

    // The cards that still have something on them: one of private apps alone
    // would be an empty plate, or a name that gives them away.
    fun shown(prefs: LauncherPrefs, cards: List<FeedCard>): List<FeedCard> =
        cards.filter { card -> CardItems.shows(card) { hides(prefs, it) } }
}
