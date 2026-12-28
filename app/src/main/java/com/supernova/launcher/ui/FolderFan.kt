package com.supernova.launcher.ui

import kotlin.math.PI
import kotlin.math.sin

// Nebula: Fan. The window fades in, growing a little, and its apps swing out
// of the middle of the folder's icon one after another, as cards from a hand.
// Closing takes them all back at once. It needs the icon's place alone, not
// what the icon shows.
internal class FolderFan(scene: FolderScene) :
    FolderStaged(scene, FanTimes.OPEN_MS, FanTimes.CLOSE_MS, pictures = false) {

    private class Swung(val ghost: FolderGhosts.Ghost) {
        var at = 0f
        var from = 0f
    }

    private val times = FanTimes(Motion.OUT::getInterpolation)
    private val ghosts = FolderGhosts(scene)
    private val density = card.resources.displayMetrics.density
    private var swung = emptyList<Swung>()
    private var plate = 0f
    private var fromPlate = 0f

    override val shaped: Boolean get() = plate >= FolderReveal.SHAPED_AT

    override fun start() = take()

    override fun opening(ms: Float) {
        plate = times.plate(ms)
        swung.forEachIndexed { nth, app -> app.at = times.app(ms, nth, swung.size) }
        show()
    }

    override fun putBack() = ghosts.clear()

    override fun leave(fromOpen: Boolean) {
        if (fromOpen) {
            take()
            swung.forEach { it.at = 1f }
        }
        swung.forEach { it.from = it.at }
        fromPlate = plate
    }

    override fun leaving(done: Float) {
        val left = times.left(done)
        plate = fromPlate * left
        swung.forEach { it.at = it.from * left }
        show()
    }

    private fun take() {
        swung = scene.apps.tiles().map { Swung(FolderGhosts.Ghost(it, whole = true)) }
        ghosts.show(swung.map { it.ghost })
    }

    private fun show() {
        val scale = mix(PLATE_FROM, 1f, plate)
        card.pivotX = card.width / 2f
        card.pivotY = card.height / 2f
        card.scaleX = scale
        card.scaleY = scale
        card.alpha = plate
        ghosts.place(restX, restY)
        swung.forEach { swing(it.ghost, FanTimes.pose(it.at)) }
    }

    private fun swing(ghost: FolderGhosts.Ghost, pose: FanTimes.Pose) {
        ghost.dx = (scene.icon.x - ghost.x) * pose.away + pose.arcDp * density
        ghost.dy = (scene.icon.y - ghost.y) * pose.away - pose.arcDp * density
        ghost.scale = pose.scale
        ghost.turn = pose.turn
        ghost.alpha = pose.alpha
    }

    private companion object {
        const val PLATE_FROM = 0.92f
    }
}

// When each app goes, and how it stands on the way.
internal class FanTimes(private val ease: (Float) -> Float) {

    // away: how much of the way to the icon is left. arcDp: off the straight
    // line, to the right and up. turn: degrees clockwise.
    data class Pose(val away: Float, val arcDp: Float, val turn: Float, val scale: Float, val alpha: Float)

    fun plate(ms: Float): Float = partOf(ms, 0f, PLATE_MS, ease)

    // Of count apps: more than leave APART_MS apart by the end leave closer.
    fun app(ms: Float, nth: Int, count: Int): Float {
        val apart = minOf(APART_MS, (OPEN_MS - APP_MS) / (count - 1).coerceAtLeast(1))
        return partOf(ms, apart * nth, apart * nth + APP_MS, ease)
    }

    fun left(done: Float): Float = 1f - ease(done)

    companion object {
        const val OPEN_MS = 320L
        const val CLOSE_MS = 200L
        private const val PLATE_MS = 150f
        private const val APP_MS = 180f
        private const val APART_MS = 17f
        private const val ARC_DP = 34f
        private const val TURN = -25f
        private const val SCALE_FROM = 0.3f
        private const val SEEN_BY = 3f

        fun pose(at: Float): Pose = Pose(
            1f - at, ARC_DP * sin(PI * at).toFloat(), TURN * (1f - at), mix(SCALE_FROM, 1f, at),
            (at * SEEN_BY).coerceAtMost(1f)
        )
    }
}
