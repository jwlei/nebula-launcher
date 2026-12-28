package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: the effect the drawer's swipes play, between its pages (Paged
// grid) and between its tabs: the home screen's (SAME_AS_HOME, the default)
// or one of its own. Every other value is stored by the name of its
// ScrollEffect, so one picked before this enum keeps; None too, which sets
// the drawer apart as much as any effect does.
@kotlinx.serialization.Serializable(with = DrawerPageEffect.Names::class)
enum class DrawerPageEffect {
    SAME_AS_HOME,
    NONE,
    SIMPLE,
    ZOOM,
    ACCORDION,
    FLIP,
    DEPTH,
    CUBE,
    CARD_STACK,
    TABLET,
    REVOLVING_DOOR,
    FLIP_VERTICAL,
    IN_AND_OUT,
    GLASS,
    WIPE,
    ZOOM_FADE,
    THROW,
    WHEEL,
    COLUMNS,
    SWAP;

    // Its own effect; none while it follows the home screen's.
    val own: ScrollEffect? get() = if (this == SAME_AS_HOME) null else ScrollEffect.valueOf(name)

    // Its name in the store and in a backup, read back leniently: an
    // unknown one follows the home screen, as an untouched one does.
    object Names : SettingEnumSerializer<DrawerPageEffect>("DrawerPageEffect", entries, SAME_AS_HOME)

    companion object {
        fun of(effect: ScrollEffect): DrawerPageEffect = valueOf(effect.name)
    }
}

fun drawerEffect(prefs: LauncherPrefs): ScrollEffect = prefs.drawerPageEffect.own ?: prefs.scrollEffect
