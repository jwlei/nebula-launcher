package com.jwlei.nebula.ui

import com.jwlei.nebula.data.GesturePick
import com.jwlei.nebula.data.IconGesture

// Nebula: an icon's swipes and double tap as an Edit page holds them: as they
// are stored, and as picked since. Nothing is stored from here; take() is what
// there is to write.
class GestureDraft(opened: (IconGesture) -> GesturePick) {
    private val saved = IconGesture.entries.associateWith(opened).toMutableMap()
    private val held = saved.toMutableMap()

    operator fun get(gesture: IconGesture): GesturePick = held[gesture] ?: GesturePick.NONE

    operator fun set(gesture: IconGesture, pick: GesturePick) {
        held[gesture] = pick
    }

    fun clear() = IconGesture.entries.forEach { held[it] = GesturePick.NONE }

    // The gestures that differ from how they are stored.
    fun changes(): Map<IconGesture, GesturePick> = held.filter { (gesture, pick) -> pick != saved[gesture] }

    // The same, which the caller stores: they are no changes after it.
    fun take(): Map<IconGesture, GesturePick> = changes().also { saved += it }

    // All of them as they are now, and back to that: Reset's Undo.
    fun held(): Map<IconGesture, GesturePick> = held.toMap()

    fun restore(picks: Map<IconGesture, GesturePick>) {
        held += picks
    }
}
