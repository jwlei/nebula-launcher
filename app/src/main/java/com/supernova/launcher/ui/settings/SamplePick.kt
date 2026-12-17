package com.supernova.launcher.ui.settings

// Nebula: the sample a carousel's button takes (SampleSheet.showCarousel):
// the one tapped, for as long as it stays the one in the middle. Swiping
// only looks, so a swipe to another lets go of it and the button waits for
// a tap again: nothing is put on that wasn't picked.
class SamplePick {
    var index = NONE
        private set

    val made: Boolean get() = index != NONE

    fun tap(sample: Int) {
        index = sample
    }

    // The row came to rest on `centred`. True when that let go of the pick.
    fun settled(centred: Int): Boolean {
        val gone = made && centred != index
        if (gone) index = NONE
        return gone
    }

    // The pick, if it is the sample in the middle; null with none to take.
    fun taken(centred: Int): Int? = index.takeIf { made && it == centred }

    private companion object {
        const val NONE = -1
    }
}
