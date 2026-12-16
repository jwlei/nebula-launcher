package com.supernova.launcher.ui

// What Badged apps stores: the apps that badge, or nothing for every app, so
// apps installed later badge too.
object BadgedApps {

    // Nebula: the picker lists no private apps (AppLock.pickable), so what
    // it saves keeps theirs as they were: every key starts in [selected]
    // while nothing was stored.
    fun stored(selected: Set<String>, every: Set<String>): Set<String> =
        if (selected.containsAll(every)) emptySet() else selected
}
