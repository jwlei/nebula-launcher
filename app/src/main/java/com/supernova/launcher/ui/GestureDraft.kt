package com.supernova.launcher.ui

import com.supernova.launcher.data.GesturePick
import com.supernova.launcher.data.IconGesture

// Nebula: an icon's swipes and double tap as an Edit sheet holds them: as
// they were when it opened, and as picked since. Nothing is stored from here;
// changes() is what a Save has to write, and a sheet dropped drops the picks.
class GestureDraft(opened: (IconGesture) -> GesturePick) {
    private val saved = IconGesture.entries.associateWith(opened)
    private val held = saved.toMutableMap()

    operator fun get(gesture: IconGesture): GesturePick = held[gesture] ?: GesturePick.NONE

    operator fun set(gesture: IconGesture, pick: GesturePick) {
        held[gesture] = pick
    }

    // Every gesture back to doing nothing.
    fun clear() = IconGesture.entries.forEach { held[it] = GesturePick.NONE }

    // The gestures that differ from how the sheet opened; one picked back to
    // what it was is not among them.
    fun changes(): Map<IconGesture, GesturePick> = held.filter { (gesture, pick) -> pick != saved[gesture] }
}
