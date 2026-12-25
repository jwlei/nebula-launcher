package com.supernova.launcher.ui

// Nebula: Unfold. The icon opens to a strip as wide as the window, the strip
// up and down to its height; closing takes the height first. Nothing is
// scaled: the apps are in place and only uncovered.
internal class FolderUnfold(scene: FolderScene) :
    FolderStaged(scene, UnfoldTimes.OPEN_MS, UnfoldTimes.CLOSE_MS, pictures = true) {

    private val times = UnfoldTimes(Motion.OUT::getInterpolation)
    private val cut = FolderCardCut(card, scene.icon, scene.cornerPx)
    private var across = 0f
    private var down = 0f
    private var fromAcross = 0f
    private var fromDown = 0f

    override val shaped: Boolean get() = down >= SHAPED_AT

    init {
        cut.clip()
    }

    override fun opening(ms: Float) = show(times.across(ms), times.down(ms))

    override fun unclip() = cut.unclip()

    override fun leave(fromOpen: Boolean) {
        fromAcross = across
        fromDown = down
        cut.clip()
    }

    override fun leaving(done: Float) = show(fromAcross * times.acrossLeft(done), fromDown * times.downLeft(done))

    private fun show(across: Float, down: Float) {
        this.across = across
        this.down = down
        cut.show(across, down, restX, restY)
    }

    companion object {
        // Later than FolderReveal's: the height has most of the window to go.
        const val SHAPED_AT = 0.99f
    }
}

// When each way of it goes: the width, then the height, 40 ms before the
// width is there. The close is the same turned round, in its own time.
internal class UnfoldTimes(private val ease: (Float) -> Float) {

    fun across(ms: Float): Float = first(ms)
    fun down(ms: Float): Float = second(ms)

    // What is left of each with this much of the close done.
    fun downLeft(done: Float): Float = 1f - first(done * OPEN_MS)
    fun acrossLeft(done: Float): Float = 1f - second(done * OPEN_MS)

    private fun first(ms: Float) = partOf(ms, 0f, FIRST_TO, ease)
    private fun second(ms: Float) = partOf(ms, SECOND_FROM, OPEN_MS.toFloat(), ease)

    companion object {
        const val OPEN_MS = 280L
        const val CLOSE_MS = 200L
        private const val FIRST_TO = 160f
        private const val SECOND_FROM = 120f
    }
}
