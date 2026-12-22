package com.supernova.launcher.ui

import android.app.ActivityOptions
import android.graphics.Rect
import android.os.Bundle
import android.view.View
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens

// Nebula: the "Open from icon" switch under App animation. On, Adaptive icon
// ties the app to the icon tapped: the app grows out of it at once, and the
// icon settles in its place on the way back (AppReturn). Off, Adaptive icon
// plays as it did before that: the icon lifts to the middle of the screen,
// the app grows from where it got to, and nothing plays on the return. Kept
// in HomeScreens, as LauncherPrefs has no room.
internal object OpenFromIcon {

    fun isOn(prefs: LauncherPrefs): Boolean = HomeScreens.of(prefs).openFromIcon

    fun with(prefs: LauncherPrefs, on: Boolean): LauncherPrefs =
        prefs.copy(homeScreens = HomeScreens.of(prefs).copy(openFromIcon = on).encode())

    // Whether the switch does anything: the other styles have no icon of
    // their own to open from or settle.
    fun applies(prefs: LauncherPrefs): Boolean = prefs.launchAnimation == LaunchAnimation.ADAPTIVE_ICON

    // Whether an app opened now, and its return, are tied to its icon.
    fun plays(prefs: LauncherPrefs): Boolean = Animations.enabled(prefs) && applies(prefs) && isOn(prefs)

    // A search result's press ripple would stay behind as a gray tile where
    // the lifted icon was.
    fun endPress(item: View) {
        item.isPressed = false
        item.jumpDrawablesToCurrentState()
    }

    // Off: the app grows from where the lifted icon got to, in the root's
    // coordinates (LaunchPrelude.liftIcon's hand-off).
    fun fromLifted(root: View, lifted: Rect): Bundle =
        ActivityOptions.makeScaleUpAnimation(root, lifted.left, lifted.top, lifted.width(), lifted.height()).toBundle()
}
