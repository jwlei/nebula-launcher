package com.supernova.launcher.ui.settings.preview

// Nebula: how fast the long-press menu's preview plays Menu animation, and
// its Your speed | Normal speed pill: there from when that row is changed
// until another one is or the page is left, where the two differ. Pure, for
// tests.
internal class PreviewMenuSpeed : SpeedPreview {

    // Has the menu drawn now open again, at that speed.
    var play: (Float) -> Unit = {}

    private var speed = PreviewSpeed(set = 1f, system = 1f)

    override var offersNormal = false
        private set

    // Kept as the preview is built anew.
    override var atNormal = false
        set(value) {
            field = value
            speed.normal = value
            play(factor)
        }

    // For the menu's own animators, which the system's scale stretches.
    val factor: Float get() = speed.forAnimators

    // last: Menu animation is the row changed last. plays: animations are on.
    fun follow(last: Boolean, plays: Boolean, speed: PreviewSpeed) {
        // The menu drawn before is gone.
        play = {}
        this.speed = speed
        offersNormal = last && plays && speed.offersNormal
        atNormal = atNormal && offersNormal
    }
}
