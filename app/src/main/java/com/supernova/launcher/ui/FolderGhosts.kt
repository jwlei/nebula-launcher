package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.graphics.Canvas
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.withTranslation

// Nebula: the apps of a folder's window on their way between its icon and
// their tiles: each tile, or its icon, is drawn here over the card wherever it
// is, while the tile stays in its place, clear, and takes the touches. No tile
// is moved, so none can be left moved, and the card's edge cuts none on the
// way. At rest: this is gone and every tile is as it was.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class FolderGhosts(private val scene: FolderScene) : View(scene.card.context) {

    // whole: the tile with its label, else its icon alone. dx, dy: from its
    // place, in px. It turns and grows about its icon's middle.
    class Ghost(val tile: FolderScene.Tile, val whole: Boolean) {
        val drawn: View get() = if (whole) tile.view else tile.icon
        var dx = 0f
        var dy = 0f
        var scale = 1f
        var turn = 0f
        var alpha = 1f

        // Its icon's middle at rest, in the card's parent.
        var x = 0f
        var y = 0f
    }

    // Drawn in this order, the last on top.
    private var ghosts = emptyList<Ghost>()
    private val kept = LinkedHashMap<View, Float>()
    private val host = scene.card.parent as ViewGroup
    private val box = Rect()
    private val frame = Rect()

    fun show(ghosts: List<Ghost>) {
        clear()
        this.ghosts = ghosts
        ghosts.forEach { fade(it.drawn, 0f) }
        if (ghosts.isNotEmpty()) host.overlay.add(this)
    }

    // A view on the card faded meanwhile; clear() gives it back its own alpha.
    fun fade(view: View, alpha: Float) {
        val own = kept.getOrPut(view) { view.alpha }
        view.alpha = own * alpha
    }

    // Where each app rests, as the card stands now. False for one whose tile
    // has another app or none: it is let go.
    fun place(restX: Float, restY: Float) {
        val (still, gone) = ghosts.partition { scene.apps.holds(it.tile) }
        ghosts = still
        gone.forEach { ghost -> with(ghost.tile) { listOf(view, icon, label).forEach(::giveBack) } }
        still.forEach { ghost ->
            boxOf(ghost.tile.icon)
            ghost.x = scene.card.left + restX + box.exactCenterX()
            ghost.y = scene.card.top + restY + box.exactCenterY()
        }
        if (width != host.width || height != host.height) layout(0, 0, host.width, host.height)
        invalidate()
    }

    fun has(ghost: Ghost): Boolean = ghost in ghosts

    fun clear() {
        ghosts = emptyList()
        kept.keys.toList().forEach(::giveBack)
        host.overlay.remove(this)
    }

    private fun giveBack(view: View) {
        kept.remove(view)?.let { view.alpha = it }
    }

    // A view's box on the card, whatever the card's own move and scale.
    private fun boxOf(view: View) {
        box.set(0, 0, view.width, view.height)
        scene.card.offsetDescendantRectToMyCoords(view, box)
    }

    override fun onDraw(canvas: Canvas) = ghosts.forEach { draw(canvas, it) }

    private fun draw(canvas: Canvas, ghost: Ghost) {
        if (ghost.alpha <= 0f || !scene.apps.holds(ghost.tile)) return
        val drawn = ghost.drawn
        boxOf(ghost.tile.icon)
        val middleX = box.exactCenterX()
        val middleY = box.exactCenterY()
        boxOf(drawn)
        canvas.withTranslation(ghost.x + ghost.dx, ghost.y + ghost.dy) {
            rotate(ghost.turn)
            scale(ghost.scale, ghost.scale)
            translate(box.left - middleX, box.top - middleY)
            cutToFrame(this)
            if (ghost.alpha < 1f) {
                saveLayerAlpha(
                    0f, 0f, drawn.width.toFloat(), drawn.height.toFloat(), (ghost.alpha * OPAQUE).toInt()
                )
            }
            drawn.draw(this)
        }
    }

    // A tile half scrolled out of view flies as that half: whole, the rest of
    // it would be gone at once as it lands.
    private fun cutToFrame(canvas: Canvas) {
        val by = scene.apps.frame ?: return
        frame.set(0, 0, by.width, by.height)
        scene.card.offsetDescendantRectToMyCoords(by, frame)
        if (frame.contains(box)) return
        frame.offset(-box.left, -box.top)
        canvas.clipRect(frame)
    }

    private companion object {
        const val OPAQUE = 255
    }
}
