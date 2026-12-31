package com.jwlei.nebula.ui

// The drawer left open behind an app opened from it, with Close after launching
// off. Back always comes back to it; Home does with Home closes the drawer off.
class DrawerBehindLaunch(settleMs: Long = BehindLaunch.SETTLE_MS) {
    private val launch = BehindLaunch(settleMs)

    // Still behind the app: the screen going off leaves it open.
    val isKept: Boolean get() = launch.isBehind

    // closes: the drawer's Close after launching.
    fun launched(closes: Boolean) = if (closes) launch.forget() else launch.launched()

    fun resumed(now: Long) = launch.resumed(now)

    // Whether a Home press leaves the drawer open. homeCloses: the setting.
    // underFolder: a folder kept open in it holds it, whatever the setting.
    fun staysOpen(homeCloses: Boolean, underFolder: Boolean, fromAnotherApp: Boolean, now: Long): Boolean =
        underFolder || (!homeCloses && launch.comesBack(fromAnotherApp, now))
}
