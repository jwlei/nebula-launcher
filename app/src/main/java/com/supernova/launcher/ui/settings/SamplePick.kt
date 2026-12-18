package com.supernova.launcher.ui.settings

// Nebula: the sample a carousel's button takes (SampleSheet.showCarousel):
// the one in the middle. Swiping to a sample picks it, as tapping one does:
// the button stayed grey under a card that sat centred and ringed, and
// nothing said a tap was wanted. The sample already in use is only picked
// by a tap (resting on it changes nothing, so the page opens with the
// button waiting), and what the button does asks before it puts a look on.
class SamplePick {
    var index = NONE
        private set

    val made: Boolean get() = index != NONE

    fun tap(sample: Int) {
        index = sample
    }

    // The row came to rest on `centred`. With `takes`, that sample is the
    // pick; without (the one in use, one that acts on a tap), it stays the
    // pick only if it was tapped. True when the pick changed.
    fun settled(centred: Int, takes: Boolean = false): Boolean {
        val now = if (takes || centred == index) centred else NONE
        val changed = now != index
        index = now
        return changed
    }

    // The pick, if it is the sample in the middle; null with none to take.
    fun taken(centred: Int): Int? = index.takeIf { made && it == centred }

    private companion object {
        const val NONE = -1
    }
}
