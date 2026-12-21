package com.supernova.launcher.ui

// Nebula: a search bar on and off. A bar is off while it is placed nowhere
// (NONE, HIDDEN), as it always was, so everything that draws one reads only
// its placement; where it stood is kept beside that (lastPlacement), for the
// switch to put it back.

val DesktopSearchBarConfig.isShown: Boolean
    get() = SearchBarPlacement.fromName(placement) != SearchBarPlacement.NONE

// Where the bar is, or would be once on: a new one starts at the bottom,
// under the dock where there is one.
val DesktopSearchBarConfig.place: SearchBarPlacement
    get() = SearchBarPlacement.fromName(if (isShown) placement else lastPlacement)
        .takeUnless { it == SearchBarPlacement.NONE } ?: SearchBarPlacement.PERSISTENT

fun DesktopSearchBarConfig.withShown(on: Boolean): DesktopSearchBarConfig = when {
    on == isShown -> this
    on -> copy(placement = place.name)
    else -> copy(placement = SearchBarPlacement.NONE.name, lastPlacement = placement)
}

// Placing a bar that is off leaves it off. Placed freely (WIDGET), the fixed
// place it had is kept for the way back.
fun DesktopSearchBarConfig.placedAt(place: SearchBarPlacement): DesktopSearchBarConfig {
    val from = this.place
    val moved = if (isShown) copy(placement = place.name) else copy(lastPlacement = place.name)
    val freed = place == SearchBarPlacement.WIDGET && from != SearchBarPlacement.WIDGET
    return if (freed) moved.copy(fixedPlacement = from.name) else moved
}

// Where a freely placed bar goes back to: the fixed place it had, or the
// bottom when it never had one.
val DesktopSearchBarConfig.fixedPlace: SearchBarPlacement
    get() = SearchBarPlacement.fromName(fixedPlacement)
        .takeUnless { it == SearchBarPlacement.NONE || it == SearchBarPlacement.WIDGET }
        ?: SearchBarPlacement.PERSISTENT

val DrawerSearchBarConfig.isShown: Boolean
    get() = DrawerBarPlacement.fromConfig(this) != DrawerBarPlacement.HIDDEN

val DrawerSearchBarConfig.place: DrawerBarPlacement
    get() = when {
        isShown -> DrawerBarPlacement.fromConfig(this)
        lastPlacement == DrawerBarPlacement.BOTTOM.name -> DrawerBarPlacement.BOTTOM
        else -> DrawerBarPlacement.TOP
    }

fun DrawerSearchBarConfig.withShown(on: Boolean): DrawerSearchBarConfig = when {
    on == isShown -> this
    on -> copy(placement = place.name, enabled = true)
    else -> copy(placement = DrawerBarPlacement.HIDDEN.name, enabled = false, lastPlacement = place.name)
}

fun DrawerSearchBarConfig.placedAt(place: DrawerBarPlacement): DrawerSearchBarConfig =
    if (isShown) copy(placement = place.name, enabled = true) else copy(lastPlacement = place.name)
